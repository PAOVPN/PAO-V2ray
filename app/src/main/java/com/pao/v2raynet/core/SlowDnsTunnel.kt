package com.pao.v2raynet.core

import com.pao.v2raynet.data.ServerNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

/**
 * SlowDNS (dnstt-client) Tunnel Engine:
 * 1. Opens a local UDP relay on 127.0.0.1:5353 backed by DatagramSockets explicitly
 *    protected with VpnService.protect(udpSocket) so DNS tunnel packets bypass the TUN interface.
 * 2. Launches native libdnstt.so pointing at -udp 127.0.0.1:5353 -> 127.0.0.1:7000.
 * 3. Chains SshWebSocketTunnel to 127.0.0.1:7000 to expose SOCKS5 on 127.0.0.1:10808.
 */
class SlowDnsTunnel(
    private val nativeLibDir: String,
    private val protectUdpSocket: (DatagramSocket) -> Boolean
) {
    private var dnsttProcess: Process? = null
    private var localRelaySocket: DatagramSocket? = null
    private var relayJob: Job? = null

    fun start(node: ServerNode, scope: CoroutineScope) {
        stop()

        val dnsttBinary = File(nativeLibDir, "libdnstt.so")
        if (!dnsttBinary.exists()) {
            throw IllegalStateException("Missing libdnstt.so in $nativeLibDir")
        }

        val remoteDnsIp = (node.dnsServer ?: "1.1.1.1").substringBefore(":").ifBlank { "1.1.1.1" }
        val remoteDnsPort = (node.dnsServer?.substringAfter(":", "53")?.toIntOrNull()) ?: 53
        val pubKey = node.publicKey?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("SlowDNS requires server publicKey")
        val nameserver = node.nameserver?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("SlowDNS requires server nameserver (NS)")

        // 1. Start protected UDP relay on 127.0.0.1:5353 -> remoteDnsIp:remoteDnsPort
        startProtectedUdpRelay(remoteDnsIp, remoteDnsPort, scope)

        // 2. Execute libdnstt.so pointing to the protected local UDP relay
        val localUdpEndpoint = "127.0.0.1:${ConfigGenerator.LOCAL_UDP_RELAY_PORT}"
        val localTcpForward = "127.0.0.1:${ConfigGenerator.LOCAL_SLOWDNS_PORT}"

        VpnRuntimeState.appendLog(
            "CORE",
            "Starting libdnstt.so (-udp $localUdpEndpoint -> $remoteDnsIp:$remoteDnsPort, NS=$nameserver)"
        )

        val proc = ProcessBuilder(
            dnsttBinary.absolutePath,
            "-udp",
            localUdpEndpoint,
            "-pubkey",
            pubKey,
            nameserver,
            localTcpForward
        ).redirectErrorStream(true).start()
        dnsttProcess = proc

        scope.launch(Dispatchers.IO) {
            try {
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        if (line.isNotBlank()) {
                            VpnRuntimeState.appendLog("INFO", "[DNSTT] ${line.take(140)}")
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun startProtectedUdpRelay(
        remoteDnsIp: String,
        remoteDnsPort: Int,
        scope: CoroutineScope
    ) {
        val localSocket = DatagramSocket(
            ConfigGenerator.LOCAL_UDP_RELAY_PORT,
            InetAddress.getByName("127.0.0.1")
        )
        localRelaySocket = localSocket
        val targetAddr = InetAddress.getByName(remoteDnsIp)
        val upstreamSockets = ConcurrentHashMap<Int, DatagramSocket>()

        relayJob = scope.launch(Dispatchers.IO) {
            val rxBuf = ByteArray(4096)
            while (isActive && !localSocket.isClosed) {
                try {
                    val packet = DatagramPacket(rxBuf, rxBuf.size)
                    localSocket.receive(packet)
                    val clientPort = packet.port
                    val clientAddr = packet.address
                    val payload = packet.data.copyOf(packet.length)

                    val upstream = upstreamSockets.getOrPut(clientPort) {
                        val outSock = DatagramSocket()
                        val protected = protectUdpSocket(outSock)
                        if (!protected) {
                            VpnRuntimeState.appendLog("WARN", "SlowDNS UDP protect() returned false")
                        }
                        outSock.soTimeout = 10_000

                        // Listener returning DNS responses back to dnstt-client
                        launch(Dispatchers.IO) {
                            val respBuf = ByteArray(4096)
                            while (isActive && !outSock.isClosed && !localSocket.isClosed) {
                                try {
                                    val respPacket = DatagramPacket(respBuf, respBuf.size)
                                    outSock.receive(respPacket)
                                    val reply = DatagramPacket(
                                        respPacket.data,
                                        respPacket.length,
                                        clientAddr,
                                        clientPort
                                    )
                                    localSocket.send(reply)
                                } catch (_: Exception) {
                                    break
                                }
                            }
                            upstreamSockets.remove(clientPort)
                            outSock.close()
                        }
                        outSock
                    }

                    upstream.send(DatagramPacket(payload, payload.size, targetAddr, remoteDnsPort))
                } catch (_: Exception) {
                    break
                }
            }
            upstreamSockets.values.forEach { runCatching { it.close() } }
            upstreamSockets.clear()
        }
    }

    fun stop() {
        relayJob?.cancel()
        relayJob = null
        runCatching { localRelaySocket?.close() }
        localRelaySocket = null
        runCatching { dnsttProcess?.destroy() }
        dnsttProcess = null
    }
}
