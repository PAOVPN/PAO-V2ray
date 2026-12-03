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
import android.system.Os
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
 * Production Android VpnService bridging Android TUN -> local SOCKS5 (127.0.0.1:10808) via hev-socks5-tunnel:
 * 1. VLESS, VMess, Shadowsocks, Trojan, WebSocket, ZIVPN UDP -> AndroidLibXrayLite (libv2ray.aar)
 *    listening on SOCKS5 127.0.0.1:10808 (UDP enabled), started with startLoop(configJson, 0).
 * 2. SSH WebSocket (ssh_ws) -> JSch + HTTP/WS Upgrade + Dynamic SOCKS5 on 127.0.0.1:10808.
 * 3. SlowDNS (slowdns) -> Protected UDP Relay + libdnstt.so (:7000) -> JSch SOCKS5 on 127.0.0.1:10808.
 * 4. TProxyService (libhev-socks5-tunnel.so) routes TUN packets (vpnInterface.fd) into 127.0.0.1:10808.
 * 5. Loop Prevention -> addDisallowedApplication(packageName) + VpnService.protect() for SSH/UDP sockets.
 */
class PaoVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = Gson()

    private var vpnInterface: ParcelFileDescriptor? = null
    private var coreController: CoreController? = null
    private var sshTunnel: SshWebSocketTunnel? = null
    private var slowDnsTunnel: SlowDnsTunnel? = null
    @Volatile
    private var tproxyStarted = false

    private var connectJob: Job? = null
    private var statsJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        configureXrayAllowInsecureEnv()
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

                if (node == null || node.host.isBlank()) {
                    VpnRuntimeState.appendLog("WARN", "Cannot start VPN: no valid server selected")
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
                configureXrayAllowInsecureEnv()
                Libv2ray.initCoreEnv(filesDir.absolutePath, "")

                val isTcpOnlyLocalBridge =
                    node.protocol == VpnProtocol.SSH_WS || node.protocol == VpnProtocol.SLOWDNS

                // Step 1: Start local SOCKS5 upstream on 127.0.0.1:10808
                if (node.protocol == VpnProtocol.SSH_WS) {
                    VpnRuntimeState.appendLog(
                        "CORE",
                        "[1/3] Starting SSH WebSocket -> ${node.host}:${node.port}"
                    )
                    val tunnel = SshWebSocketTunnel { socket -> protect(socket) }
                    sshTunnel = tunnel
                    tunnel.start(node, useLocalSlowDnsForwarder = false, scope = serviceScope)
                    waitForLocalSocksPort(ConfigGenerator.LOCAL_SOCKS_HOST, ConfigGenerator.LOCAL_SOCKS_PORT)
                } else if (node.protocol == VpnProtocol.SLOWDNS) {
                    VpnRuntimeState.appendLog(
                        "CORE",
                        "[1/3] Starting SlowDNS (libdnstt.so) -> ${node.nameserver ?: node.host}"
                    )
                    val dnsTunnel = SlowDnsTunnel(
                        nativeLibDir = applicationInfo.nativeLibraryDir,
                        protectUdpSocket = { udpSocket -> protect(udpSocket) }
                    )
                    slowDnsTunnel = dnsTunnel
                    dnsTunnel.start(node, scope = serviceScope)
                    delay(800L)

                    val tunnel = SshWebSocketTunnel { socket -> protect(socket) }
                    sshTunnel = tunnel
                    tunnel.start(node, useLocalSlowDnsForwarder = true, scope = serviceScope)
                    waitForLocalSocksPort(ConfigGenerator.LOCAL_SOCKS_HOST, ConfigGenerator.LOCAL_SOCKS_PORT)
                } else {
                    VpnRuntimeState.appendLog(
                        "CORE",
                        "[1/3] Starting Xray-core SOCKS5 (127.0.0.1:10808) -> ${node.protocol.displayName} ${node.host}:${node.port}"
                    )
                    startXrayCoreSocks(node, bypassLan, muxEnabled)
                    waitForLocalSocksPort(ConfigGenerator.LOCAL_SOCKS_HOST, ConfigGenerator.LOCAL_SOCKS_PORT)
                    VpnRuntimeState.appendLog(
                        "OK",
                        "Xray-core listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}"
                    )
                }

                // Step 2: Establish Android VPN TUN interface with self-exclusion loop prevention
                VpnRuntimeState.appendLog(
                    "CORE",
                    "[2/3] Establishing VPN TUN (10.0.0.2/24, DNS 1.1.1.1 / 8.8.8.8)..."
                )
                val tunPfd = establishVpnTun(node)
                    ?: throw IllegalStateException("VpnService.Builder.establish() returned null")
                vpnInterface = tunPfd

                val tunFd = tunPfd.fd
                if (tunFd <= 0) {
                    throw IllegalStateException("Invalid TUN fd: $tunFd")
                }

                // Step 3: Bridge TUN packets -> 127.0.0.1:10808 via hev-socks5-tunnel (TProxyService)
                val yamlFile = writeHevSocks5Yaml(useUdpOverTcp = isTcpOnlyLocalBridge)
                VpnRuntimeState.appendLog(
                    "CORE",
                    "[3/3] Starting hev-socks5-tunnel (tunFd=$tunFd -> 127.0.0.1:10808, udp=${if (isTcpOnlyLocalBridge) "tcp" else "udp"})"
                )
                TProxyService.TProxyStartService(yamlFile.absolutePath, tunFd)
                tproxyStarted = true

                VpnRuntimeState.setState(TunnelState.CONNECTED)
                VpnRuntimeState.appendLog(
                    "OK",
                    "Connected • ${node.name} (${node.protocol.displayName} :${node.port}) via hev-socks5-tunnel"
                )
                updateNotification(node.name, node.protocol.displayName, "Connected")

                // Poll real outbound + TUN traffic counters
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

    private fun startXrayCoreSocks(
        node: ServerNode,
        bypassLan: Boolean,
        muxEnabled: Boolean
    ) {
        configureXrayAllowInsecureEnv()
        val configJson = ConfigGenerator.generateXrayConfig(node, bypassLan, muxEnabled)
        VpnRuntimeState.appendLog(
            "INFO",
            "Xray config ready: ${node.protocol.displayName} • net=${node.transport ?: "tcp"} • sec=${node.security ?: "none"} • port=${node.port}"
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
                val raw = message?.trim().orEmpty()
                if (raw.isNotEmpty()) {
                    raw.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { line ->
                            val level = when {
                                line.contains("error", ignoreCase = true) ||
                                    line.contains("failed", ignoreCase = true) ||
                                    line.contains("warn", ignoreCase = true) -> "WARN"
                                else -> "INFO"
                            }
                            VpnRuntimeState.appendLog(level, "[XRAY] $line")
                        }
                }
                return 0L
            }
        })
        coreController = controller

        try {
            // Pass tunFd = 0 because hev-socks5-tunnel owns TUN packet I/O and forwards into 127.0.0.1:10808
            controller.startLoop(configJson, 0)
        } catch (e: Exception) {
            val detail = e.message ?: e.localizedMessage ?: e.toString()
            VpnRuntimeState.appendLog("WARN", "Xray startLoop error: $detail")
            throw e
        }
    }

    private fun configureXrayAllowInsecureEnv() {
        runCatching {
            Os.setenv("XRAY_VLESS_ALLOW_INSECURE", "true", true)
            Os.setenv("XRAY_VLESS_ALLOWINSECURE", "true", true)
            Os.setenv("xray.vless.allowInsecure", "true", true)
            Os.setenv("xray.vless.allow_insecure", "1", true)
        }.onFailure { err ->
            VpnRuntimeState.appendLog("WARN", "Os.setenv warning: ${err.message}")
        }

        runCatching {
            System.setProperty("xray.vless.allowInsecure", "true")
            System.setProperty("XRAY_VLESS_ALLOW_INSECURE", "true")
        }.onFailure { err ->
            VpnRuntimeState.appendLog("WARN", "System.setProperty warning: ${err.message}")
        }

        // Standard 2dust/AndroidLibXrayLite exports initCoreEnv(envPath, key) only;
        // invoke setEnv/setEnvVariable reflectively if a custom AAR exposes it.
        runCatching {
            val envSetter = Libv2ray::class.java.methods.firstOrNull { method ->
                (method.name == "setEnv" || method.name == "setEnvVariable") &&
                    method.parameterTypes.size == 2 &&
                    method.parameterTypes[0] == String::class.java &&
                    method.parameterTypes[1] == String::class.java
            }
            envSetter?.invoke(null, "XRAY_VLESS_ALLOW_INSECURE", "true")
            envSetter?.invoke(null, "xray.vless.allowInsecure", "true")
        }
    }

    private fun writeHevSocks5Yaml(useUdpOverTcp: Boolean): File {
        val udpMode = if (useUdpOverTcp) "tcp" else "udp"
        val yaml = """
            tunnel:
              name: tun0
              mtu: 1500
              ipv4: 10.0.0.2
            socks5:
              port: ${ConfigGenerator.LOCAL_SOCKS_PORT}
              address: ${ConfigGenerator.LOCAL_SOCKS_HOST}
              udp: '$udpMode'
            misc:
              task-stack-size: 81920
              tcp-read-write-timeout: 300000
              udp-read-write-timeout: 60000
              log-file: stderr
              log-level: warn
        """.trimIndent() + "\n"

        val configFile = File(cacheDir, "hev-socks5-tunnel.yaml")
        configFile.writeText(yaml, Charsets.UTF_8)
        return configFile
    }

    private suspend fun waitForLocalSocksPort(host: String, port: Int) {
        repeat(30) {
            val ready = runCatching {
                Socket().use { probe ->
                    protect(probe)
                    probe.connect(InetSocketAddress(host, port), 200)
                }
                true
            }.getOrDefault(false)
            if (ready) return
            delay(120L)
        }
        throw IllegalStateException("Local SOCKS5 $host:$port did not start listening")
    }

    private fun establishVpnTun(node: ServerNode): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("PAO V2Ray NET")
            .setMtu(1500)
            .addAddress("10.0.0.2", 24)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .addDnsServer("8.8.8.8")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        // Exclude this app's UID from the VPN TUN so Xray-core, dnstt, and JSch
        // outbound sockets never loop back into tun0.
        try {
            builder.addDisallowedApplication(packageName)
            VpnRuntimeState.appendLog(
                "INFO",
                "Loop prevention: addDisallowedApplication($packageName) active (${node.name})"
            )
        } catch (e: Exception) {
            VpnRuntimeState.appendLog(
                "WARN",
                "addDisallowedApplication failed: ${e.message ?: e.toString()}"
            )
        }

        return builder.establish()
    }

    private fun startTrafficStatsMonitor(protocolName: String) {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            var sessionDown = 0L
            var sessionUp = 0L
            var prevTproxyRx = 0L
            var prevTproxyTx = 0L
            var prevRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            var prevTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            var loggedActiveFlow = false

            while (isActive && VpnRuntimeState.tunnelState.value == TunnelState.CONNECTED) {
                delay(1000L)

                val statsRaw = runCatching {
                    coreController?.queryAllOutboundTrafficStats().orEmpty()
                }.getOrDefault("")

                if (statsRaw.isNotBlank()) {
                    var deltaDown = 0L
                    var deltaUp = 0L
                    statsRaw.split(";").forEach { entry ->
                        val parts = entry.split(",")
                        if (parts.size == 3 && parts[0] != "block") {
                            val bytes = parts[2].toLongOrNull() ?: 0L
                            when (parts[1]) {
                                "downlink" -> deltaDown += bytes
                                "uplink" -> deltaUp += bytes
                            }
                        }
                    }
                    sessionDown += deltaDown
                    sessionUp += deltaUp
                    VpnRuntimeState.updateTraffic(sessionDown, sessionUp, deltaDown, deltaUp)
                } else {
                    val tproxyStats = runCatching { TProxyService.TProxyGetStats() }.getOrNull()
                    if (tproxyStats != null && tproxyStats.size >= 4) {
                        val totalTx = tproxyStats[1].coerceAtLeast(0L)
                        val totalRx = tproxyStats[3].coerceAtLeast(0L)
                        val deltaDown = (totalRx - prevTproxyRx).coerceAtLeast(0L)
                        val deltaUp = (totalTx - prevTproxyTx).coerceAtLeast(0L)
                        prevTproxyRx = totalRx
                        prevTproxyTx = totalTx
                        sessionDown = totalRx
                        sessionUp = totalTx
                        VpnRuntimeState.updateTraffic(sessionDown, sessionUp, deltaDown, deltaUp)
                    } else {
                        val currRx = TrafficStats.getTotalRxBytes()
                        val currTx = TrafficStats.getTotalTxBytes()
                        if (currRx != TrafficStats.UNSUPPORTED.toLong() && currTx != TrafficStats.UNSUPPORTED.toLong()) {
                            val downBps = (currRx - prevRx).coerceAtLeast(0L)
                            val upBps = (currTx - prevTx).coerceAtLeast(0L)
                            prevRx = currRx
                            prevTx = currTx
                            sessionDown += downBps
                            sessionUp += upBps
                            VpnRuntimeState.updateTraffic(sessionDown, sessionUp, downBps, upBps)
                        }
                    }
                }

                if (!loggedActiveFlow && sessionDown > 0L) {
                    loggedActiveFlow = true
                    VpnRuntimeState.appendLog(
                        "OK",
                        "Live internet traffic verified via $protocolName (DL=${sessionDown}B / UL=${sessionUp}B)"
                    )
                }
            }
        }
    }

    private fun stopAllTunnels(userInitiated: Boolean) {
        statsJob?.cancel()
        statsJob = null

        if (tproxyStarted) {
            runCatching { TProxyService.TProxyStopService() }
            tproxyStarted = false
        }

        runCatching { coreController?.stopLoop() }
        coreController = null

        sshTunnel?.stop()
        sshTunnel = null

        slowDnsTunnel?.stop()
        slowDnsTunnel = null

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
