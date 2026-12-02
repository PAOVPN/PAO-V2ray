package com.pao.v2raynet.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.pao.v2raynet.MainActivity
import com.pao.v2raynet.R
import com.pao.v2raynet.core.ConfigGenerator
import com.pao.v2raynet.core.SlowDnsTunnel
import com.pao.v2raynet.core.SshWebSocketTunnel
import com.pao.v2raynet.core.TunnelState
import com.pao.v2raynet.core.VpnRuntimeState
import com.pao.v2raynet.data.ServerNode
import com.pao.v2raynet.data.VpnProtocol
import hev.htproxy.TProxyService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Production Android VpnService implementing all tunneling engines:
 * 1. VLESS, VMess, Shadowsocks, Trojan, WebSocket, ZIVPN UDP -> AndroidLibXrayLite (libv2ray.aar) on SOCKS5 127.0.0.1:10808
 * 2. SSH WebSocket (ssh_ws) -> JSch + HTTP/HTTPS WebSocket Upgrade + SOCKS5 127.0.0.1:10808 (TCP + UDP DNS)
 * 3. SlowDNS (slowdns) -> Protected UDP Relay + libdnstt.so (127.0.0.1:7000) -> JSch SOCKS5 :10808
 * 4. TUN Routing -> VpnService.Builder (10.0.0.2/24, DNS 1.1.1.1 / 8.8.8.8) + detached FD -> hev-socks5-tunnel
 * 5. Loop Prevention -> addDisallowedApplication(packageName) for Xray-core & dnstt + explicit VpnService.protect() for SSH/UDP
 */
class PaoVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = Gson()

    private var vpnInterface: ParcelFileDescriptor? = null
    private var coreController: CoreController? = null
    private var sshTunnel: SshWebSocketTunnel? = null
    private var slowDnsTunnel: SlowDnsTunnel? = null

    private var connectJob: Job? = null
    private var statsJob: Job? = null
    private var tproxyRunning = false

    override fun onCreate() {
        super.onCreate()
        Libv2ray.initCoreEnv(filesDir.absolutePath, "")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                connectJob?.cancel()
                connectJob = null
                stopAllTunnels(userInitiated = true)
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val nodeJson = intent.getStringExtra(EXTRA_SERVER_JSON)
                val bypassLan = intent.getBooleanExtra(EXTRA_BYPASS_LAN, true)
                val muxEnabled = intent.getBooleanExtra(EXTRA_MUX_ENABLED, false)

                val node = try {
                    gson.fromJson(nodeJson, ServerNode::class.java)
                } catch (_: Exception) {
                    null
                }

                if (node == null) {
                    VpnRuntimeState.appendLog("WARN", "Cannot start VPN: invalid server payload")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(node.name, node.protocol.displayName, "Connecting...")
                )
                launchTunnelPipeline(node, bypassLan, muxEnabled)
            }
        }
        return START_STICKY
    }

    private fun launchTunnelPipeline(
        node: ServerNode,
        bypassLan: Boolean,
        muxEnabled: Boolean
    ) {
        connectJob?.cancel()
        stopAllTunnels(userInitiated = false)
        VpnRuntimeState.resetTraffic()
        VpnRuntimeState.setState(TunnelState.CONNECTING)

        connectJob = serviceScope.launch {
            try {
                VpnRuntimeState.appendLog(
                    "CORE",
                    "[1/4] Establishing TUN interface (10.0.0.2/24, DNS 1.1.1.1 / 8.8.8.8)..."
                )

                // Step 1: Establish TUN interface with addDisallowedApplication(packageName)
                // so all Xray-core / dnstt / JSch outbound sockets bypass the VPN interface cleanly.
                val tunPfd = establishVpnTun(node)
                    ?: throw IllegalStateException("VpnService.Builder.establish() returned null")
                vpnInterface = tunPfd

                // Step 2: Start protocol-specific engine listening on SOCKS5 127.0.0.1:10808
                VpnRuntimeState.appendLog(
                    "CORE",
                    "[2/4] Starting ${node.protocol.displayName} engine -> ${node.host}:${node.port}"
                )
                when (node.protocol) {
                    VpnProtocol.VLESS,
                    VpnProtocol.VMESS,
                    VpnProtocol.SHADOWSOCKS,
                    VpnProtocol.WEBSOCKET,
                    VpnProtocol.TROJAN,
                    VpnProtocol.ZIVPN_UDP -> {
                        startXrayCore(node, bypassLan, muxEnabled)
                    }

                    VpnProtocol.SSH_WS -> {
                        val tunnel = SshWebSocketTunnel { socket -> protect(socket) }
                        sshTunnel = tunnel
                        tunnel.start(node, useLocalSlowDnsForwarder = false, scope = serviceScope)
                    }

                    VpnProtocol.SLOWDNS -> {
                        val dnsTunnel = SlowDnsTunnel(
                            nativeLibDir = applicationInfo.nativeLibraryDir,
                            protectUdpSocket = { udpSocket -> protect(udpSocket) }
                        )
                        slowDnsTunnel = dnsTunnel
                        dnsTunnel.start(node, scope = serviceScope)

                        // Give dnstt-client time to bind 127.0.0.1:7000
                        delay(800L)

                        val tunnel = SshWebSocketTunnel { socket -> protect(socket) }
                        sshTunnel = tunnel
                        tunnel.start(node, useLocalSlowDnsForwarder = true, scope = serviceScope)
                    }
                }

                // Step 3: Verify SOCKS5 proxy port 127.0.0.1:10808 is accepting connections
                waitForLocalSocksPort(
                    ConfigGenerator.LOCAL_SOCKS_HOST,
                    ConfigGenerator.LOCAL_SOCKS_PORT
                )
                VpnRuntimeState.appendLog(
                    "INFO",
                    "[3/4] Verified SOCKS5 listener ready on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}"
                )

                // Step 4: Detach TUN FD ownership to hev-socks5-tunnel (JNI)
                startHevSocks5Tunnel(tunPfd)

                VpnRuntimeState.setState(TunnelState.CONNECTED)
                VpnRuntimeState.appendLog(
                    "OK",
                    "Connected • TUN 10.0.0.2/24 -> 127.0.0.1:${ConfigGenerator.LOCAL_SOCKS_PORT} (${node.protocol.displayName})"
                )
                updateNotification(node.name, node.protocol.displayName, "Connected")

                // Step 5: Poll real tunnel/device TrafficStats and verify RX/TX flow
                startTrafficStatsMonitor(node.protocol.displayName)
            } catch (e: Exception) {
                val fullError = buildString {
                    append(e.message ?: e.localizedMessage ?: e.toString())
                    var cause = e.cause
                    while (cause != null) {
                        append(" -> ")
                        append(cause.message ?: cause.toString())
                        cause = cause.cause
                    }
                }
                VpnRuntimeState.appendLog("WARN", "Tunnel start failed: $fullError")
                stopAllTunnels(userInitiated = false)
            }
        }
    }

    private fun startXrayCore(node: ServerNode, bypassLan: Boolean, muxEnabled: Boolean) {
        val configJson = ConfigGenerator.generateXrayConfig(node, bypassLan, muxEnabled)
        VpnRuntimeState.appendLog(
            "INFO",
            "ConfigGenerator built ${node.protocol.displayName} JSON (DNS dns-out -> tcp://1.1.1.1, SOCKS5 127.0.0.1:10808)"
        )

        val controller = Libv2ray.newCoreController(object : CoreCallbackHandler {
            override fun startup(): Long {
                VpnRuntimeState.appendLog("CORE", "AndroidLibXrayLite core startup complete")
                return 0L
            }

            override fun shutdown(): Long {
                VpnRuntimeState.appendLog("WARN", "AndroidLibXrayLite core shut down")
                return 0L
            }

            override fun onEmitStatus(code: Long, message: String?): Long {
                if (!message.isNullOrBlank()) {
                    VpnRuntimeState.appendLog("INFO", "[XRAY:$code] $message")
                }
                return 0L
            }
        })
        coreController = controller

        // Passing tunFd = 0 keeps Xray as a local SOCKS5 proxy on 127.0.0.1:10808
        // while hev-socks5-tunnel drives the detached TUN file descriptor.
        try {
            controller.startLoop(configJson, 0)
        } catch (e: Exception) {
            val detail = e.message ?: e.localizedMessage ?: e.toString()
            VpnRuntimeState.appendLog("WARN", "Xray startLoop error: $detail")
            throw e
        }
    }

    private suspend fun waitForLocalSocksPort(host: String, port: Int) {
        repeat(20) {
            val ready = runCatching {
                Socket().use { probe ->
                    protect(probe)
                    probe.connect(InetSocketAddress(host, port), 250)
                }
                true
            }.getOrDefault(false)
            if (ready) return
            delay(150L)
        }
        throw IllegalStateException("Local SOCKS5 proxy $host:$port did not start listening")
    }

    private fun establishVpnTun(node: ServerNode): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("PAO V2Ray NET - ${node.name}")
            .setMtu(1500)
            .addAddress("10.0.0.2", 24)
            .addDnsServer("1.1.1.1")
            .addDnsServer("8.8.8.8")
            .addRoute("0.0.0.0", 0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        // Crucial: Exclude this app's UID from the VPN TUN so Xray-core (Go sockets),
        // dnstt, and JSch outbound sockets never loop back into tun0.
        try {
            builder.addDisallowedApplication(packageName)
            VpnRuntimeState.appendLog(
                "INFO",
                "Loop prevention: excluded $packageName from TUN routing"
            )
        } catch (e: Exception) {
            VpnRuntimeState.appendLog(
                "WARN",
                "addDisallowedApplication failed: ${e.message ?: e.toString()}"
            )
        }

        return builder.establish()
    }

    private fun startHevSocks5Tunnel(tunPfd: ParcelFileDescriptor) {
        val configFile = File(filesDir, "hev-socks5-tunnel.yml")
        configFile.writeText(
            """
            tunnel:
              name: tun0
              mtu: 1500
              multi-queue: false
              ipv4: 10.0.0.2
            socks5:
              port: ${ConfigGenerator.LOCAL_SOCKS_PORT}
              address: ${ConfigGenerator.LOCAL_SOCKS_HOST}
              udp: 'udp'
            misc:
              task-stack-size: 81920
              log-level: warn
            """.trimIndent()
        )

        // Transfer native TUN fd ownership via detachFd() to hev-socks5-tunnel
        val detachedFd = tunPfd.detachFd()
        vpnInterface = null
        if (detachedFd <= 0) {
            throw IllegalStateException("Invalid detached TUN fd: $detachedFd")
        }

        VpnRuntimeState.appendLog(
            "INFO",
            "[4/4] Starting hev-socks5-tunnel (detachedFd=$detachedFd, ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}, udp='udp')"
        )
        TProxyService.TProxyStartService(configFile.absolutePath, detachedFd)
        tproxyRunning = true
    }

    private fun startTrafficStatsMonitor(protocolName: String) {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            var prevDown = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            var prevUp = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            var sessionDown = 0L
            var sessionUp = 0L
            var loggedActiveRx = false
            var txWithoutRxSeconds = 0

            while (isActive && VpnRuntimeState.tunnelState.value == TunnelState.CONNECTED) {
                delay(1000L)

                val tproxyStats = runCatching { TProxyService.TProxyGetStats() }.getOrNull()
                if (tproxyStats != null && tproxyStats.size >= 4) {
                    // hev-socks5-tunnel stats array: [txPackets, txBytes, rxPackets, rxBytes]
                    val currUp = tproxyStats[1].coerceAtLeast(0L)
                    val currDown = tproxyStats[3].coerceAtLeast(0L)
                    val downBps = (currDown - sessionDown).coerceAtLeast(0L)
                    val upBps = (currUp - sessionUp).coerceAtLeast(0L)
                    sessionDown = currDown
                    sessionUp = currUp
                    VpnRuntimeState.updateTraffic(sessionDown, sessionUp, downBps, upBps)

                    if (!loggedActiveRx && sessionDown > 0L) {
                        loggedActiveRx = true
                        VpnRuntimeState.appendLog(
                            "OK",
                            "Packet flow confirmed via $protocolName (TX=${tproxyStats[0]} pkts, RX=${tproxyStats[2]} pkts)"
                        )
                    } else if (sessionUp > 0L && sessionDown == 0L) {
                        txWithoutRxSeconds++
                        if (txWithoutRxSeconds == 6) {
                            VpnRuntimeState.appendLog(
                                "WARN",
                                "TUN TX active (${tproxyStats[0]} pkts) with 0 RX yet — verify remote server credentials, host/SNI, or port reachability"
                            )
                        }
                    }
                } else {
                    val currRx = TrafficStats.getTotalRxBytes()
                    val currTx = TrafficStats.getTotalTxBytes()
                    if (currRx != TrafficStats.UNSUPPORTED.toLong() && currTx != TrafficStats.UNSUPPORTED.toLong()) {
                        val downBps = (currRx - prevDown).coerceAtLeast(0L)
                        val upBps = (currTx - prevUp).coerceAtLeast(0L)
                        prevDown = currRx
                        prevUp = currTx
                        sessionDown += downBps
                        sessionUp += upBps
                        VpnRuntimeState.updateTraffic(sessionDown, sessionUp, downBps, upBps)
                    }
                }
            }
        }
    }

    private fun stopAllTunnels(userInitiated: Boolean) {
        statsJob?.cancel()
        statsJob = null

        if (tproxyRunning) {
            runCatching { TProxyService.TProxyStopService() }
            tproxyRunning = false
        }

        runCatching { coreController?.stopLoop() }
        coreController = null

        sshTunnel?.stop()
        sshTunnel = null

        slowDnsTunnel?.stop()
        slowDnsTunnel = null

        // Only close vpnInterface if detachFd() was not yet handed to hev-socks5-tunnel
        runCatching { vpnInterface?.close() }
        vpnInterface = null

        VpnRuntimeState.setState(TunnelState.DISCONNECTED)
        if (userInitiated) {
            VpnRuntimeState.appendLog("WARN", "VPN tunnel stopped by user")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onRevoke() {
        VpnRuntimeState.appendLog("WARN", "VPN permission revoked by system")
        connectJob?.cancel()
        connectJob = null
        stopAllTunnels(userInitiated = true)
        super.onRevoke()
    }

    override fun onDestroy() {
        connectJob?.cancel()
        connectJob = null
        stopAllTunnels(userInitiated = true)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun updateNotification(serverName: String, protocol: String, status: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(serverName, protocol, status))
    }

    private fun buildNotification(serverName: String, protocol: String, status: String): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PAO V2Ray NET Tunnel",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PAO V2Ray NET • $status")
            .setContentText("$serverName ($protocol)")
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentIntent(launchIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.pao.v2raynet.START_VPN"
        const val ACTION_STOP = "com.pao.v2raynet.STOP_VPN"
        const val EXTRA_SERVER_JSON = "extra_server_json"
        const val EXTRA_BYPASS_LAN = "extra_bypass_lan"
        const val EXTRA_MUX_ENABLED = "extra_mux_enabled"
        private const val CHANNEL_ID = "pao_vpn_tunnel_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
