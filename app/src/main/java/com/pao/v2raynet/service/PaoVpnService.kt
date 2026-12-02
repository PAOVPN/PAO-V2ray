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
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Production Android VpnService using 2dust/AndroidLibXrayLite (libv2ray.aar) direct TUN loop:
 * 1. VLESS, VMess, Shadowsocks, Trojan, WebSocket, ZIVPN UDP -> Xray-core native "tun" inbound via startLoop(configJson, tunFd)
 * 2. SSH WebSocket (ssh_ws) -> JSch + HTTP/WS Upgrade on 127.0.0.1:10808 bridged by Xray-core "tun" -> "socks" outbound
 * 3. SlowDNS (slowdns) -> Protected UDP Relay + libdnstt.so (:7000) -> JSch (:10808) bridged by Xray-core "tun" -> "socks"
 * 4. Loop Prevention -> addDisallowedApplication(packageName) for Xray/dnstt + VpnService.protect() for SSH/UDP sockets
 * 5. Real Telemetry -> CoreController.queryAllOutboundTrafficStats() parsed every second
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
                // Ensure Xray environment variables & allow-insecure flags are set before starting core
                Libv2ray.initCoreEnv(filesDir.absolutePath, "")
                runCatching {
                    Os.setenv("xray.vless.allow_insecure", "1", true)
                    Os.setenv("XRAY_VLESS_ALLOWINSECURE", "true", true)
                }.onFailure { err ->
                    VpnRuntimeState.appendLog("WARN", "Os.setenv warning: ${err.message}")
                }

                VpnRuntimeState.appendLog(
                    "CORE",
                    "[1/3] Establishing TUN interface (10.0.0.2/24, DNS 1.1.1.1 / 8.8.8.8)..."
                )

                val tunPfd = establishVpnTun(node)
                    ?: throw IllegalStateException("VpnService.Builder.establish() returned null")
                vpnInterface = tunPfd

                // If SSH-WS or SlowDNS, start local SOCKS5 forwarder on 127.0.0.1:10808 first
                // so Xray's "tun-in" -> "socks" outbound has a live upstream bridge immediately.
                if (node.protocol == VpnProtocol.SSH_WS) {
                    VpnRuntimeState.appendLog(
                        "CORE",
                        "[2/3] Starting SSH WebSocket tunnel -> ${node.host}:${node.port}"
                    )
                    val tunnel = SshWebSocketTunnel { socket -> protect(socket) }
                    sshTunnel = tunnel
                    tunnel.start(node, useLocalSlowDnsForwarder = false, scope = serviceScope)
                    waitForLocalSocksPort(ConfigGenerator.LOCAL_SOCKS_HOST, ConfigGenerator.LOCAL_SOCKS_PORT)
                } else if (node.protocol == VpnProtocol.SLOWDNS) {
                    VpnRuntimeState.appendLog(
                        "CORE",
                        "[2/3] Starting SlowDNS (libdnstt.so) + SSH tunnel -> ${node.nameserver ?: node.host}"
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
                }

                // Detach TUN FD and pass directly into Libv2ray CoreController.startLoop(configJson, tunFd)
                val tunFd = tunPfd.detachFd()
                vpnInterface = null
                if (tunFd <= 0) {
                    throw IllegalStateException("Invalid detached TUN fd: $tunFd")
                }

                VpnRuntimeState.appendLog(
                    "CORE",
                    "[3/3] Starting Libv2ray direct TUN loop (tunFd=$tunFd) -> ${node.protocol.displayName}"
                )
                startXrayDirectTun(node, bypassLan, muxEnabled, tunFd)

                VpnRuntimeState.setState(TunnelState.CONNECTED)
                VpnRuntimeState.appendLog(
                    "OK",
                    "Connected • Libv2ray direct TUN active (tunFd=$tunFd, ${node.protocol.displayName})"
                )
                updateNotification(node.name, node.protocol.displayName, "Connected")

                // Poll real outbound upload/download speeds from Libv2ray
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

    private fun startXrayDirectTun(
        node: ServerNode,
        bypassLan: Boolean,
        muxEnabled: Boolean,
        tunFd: Int
    ) {
        val configJson = ConfigGenerator.generateXrayConfig(node, bypassLan, muxEnabled)
        VpnRuntimeState.appendLog(
            "INFO",
            "ConfigGenerator built ${node.protocol.displayName} TUN JSON (DNS 1.1.1.1 / 8.8.8.8, stats enabled)"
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

        try {
            controller.startLoop(configJson, tunFd)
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
        throw IllegalStateException("Local SOCKS5 bridge $host:$port did not start listening")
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

        // Exclude this app's UID from the VPN TUN so Xray-core, dnstt, and JSch
        // outbound sockets never loop back into tun0.
        try {
            builder.addDisallowedApplication(packageName)
            VpnRuntimeState.appendLog(
                "INFO",
                "Socket protection: addDisallowedApplication($packageName) active"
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

                    if (!loggedActiveFlow && sessionDown > 0L) {
                        loggedActiveFlow = true
                        VpnRuntimeState.appendLog(
                            "OK",
                            "Live traffic verified via $protocolName (DL=${sessionDown}B / UL=${sessionUp}B)"
                        )
                    }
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
        }
    }

    private fun stopAllTunnels(userInitiated: Boolean) {
        statsJob?.cancel()
        statsJob = null

        runCatching { coreController?.stopLoop() }
        coreController = null

        sshTunnel?.stop()
        sshTunnel = null

        slowDnsTunnel?.stop()
        slowDnsTunnel = null

        // Only close vpnInterface if detachFd() had not yet transferred ownership to Xray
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
