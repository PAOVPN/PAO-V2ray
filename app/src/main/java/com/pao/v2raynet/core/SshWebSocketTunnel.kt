package com.pao.v2raynet.core

import android.util.Base64
import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SocketFactory
import com.pao.v2raynet.data.ServerNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Properties
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Real JSch SSH client supporting:
 * 1. Direct SSH (port 22 or SlowDNS local 127.0.0.1:7000 forwarder)
 * 2. SSH over HTTP Proxy (IP:Port) with optional custom HTTP Payload injection
 * 3. SSH over HTTP/HTTPS WebSocket Upgrade (GET /path HTTP/1.1 + Upgrade: websocket + SNI)
 *
 * Exposes a full SOCKS5 proxy on 127.0.0.1:10808 supporting both TCP CONNECT (0x01)
 * and UDP ASSOCIATE (0x03) DNS-over-TCP forwarding so hev-socks5-tunnel DNS works natively.
 * All outbound sockets are explicitly passed to VpnService.protect(socket).
 */
class SshWebSocketTunnel(
    private val protectSocket: (Socket) -> Boolean
) {
    private var session: Session? = null
    private var socksServerSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    fun start(
        node: ServerNode,
        useLocalSlowDnsForwarder: Boolean,
        scope: CoroutineScope
    ) {
        stop()

        val rawCredentials = node.password ?: "pao:pao"
        val (username, password) = if (rawCredentials.contains(":")) {
            val parts = rawCredentials.split(":", limit = 2)
            parts[0].ifBlank { "root" } to parts[1]
        } else {
            "root" to rawCredentials
        }

        val targetHost = if (useLocalSlowDnsForwarder) "127.0.0.1" else node.host
        val targetPort = if (useLocalSlowDnsForwarder) ConfigGenerator.LOCAL_SLOWDNS_PORT else node.port

        val jsch = JSch()
        val jschSession = jsch.getSession(username, targetHost, targetPort)
        jschSession.setPassword(password)

        val config = Properties().apply {
            put("StrictHostKeyChecking", "no")
            put("PreferredAuthentications", "password,keyboard-interactive")
            put("Compression", "no")
        }
        jschSession.setConfig(config)
        jschSession.timeout = 18_000

        val hasHttpProxy = !node.httpProxy.isNullOrBlank()
        val hasPayload = !node.customPayload.isNullOrBlank()
        val isPlainDirectSsh = useLocalSlowDnsForwarder ||
            (!hasHttpProxy && !hasPayload && node.port == 22)

        if (isPlainDirectSsh) {
            jschSession.setSocketFactory(ProtectedDirectSocketFactory(protectSocket))
        } else {
            val sniHost = node.sni?.takeIf { it.isNotBlank() } ?: node.host
            val wsPath = node.path?.takeIf { it.isNotBlank() } ?: "/"
            val tlsPorts = setOf(443, 8443, 2053, 2083, 2087, 2096)
            val useTls = !hasHttpProxy &&
                (node.port in tlsPorts) &&
                !node.security.equals("none", ignoreCase = true)

            jschSession.setSocketFactory(
                PayloadAndWsSocketFactory(
                    remoteHost = node.host,
                    remotePort = node.port,
                    httpProxy = node.httpProxy?.trim()?.takeIf { it.isNotBlank() },
                    sniHost = sniHost,
                    wsPath = wsPath,
                    customPayload = node.customPayload,
                    useTls = useTls,
                    protectSocket = protectSocket
                )
            )
        }

        VpnRuntimeState.appendLog("CORE", "Connecting JSch SSH session -> $targetHost:$targetPort")
        jschSession.connect(18_000)
        jschSession.sendKeepAliveMsg()
        session = jschSession
        VpnRuntimeState.appendLog("OK", "SSH session authenticated as $username")

        startLocalSocks5Bridge(jschSession, scope)
    }

    private fun startLocalSocks5Bridge(activeSession: Session, scope: CoroutineScope) {
        val server = ServerSocket(
            ConfigGenerator.LOCAL_SOCKS_PORT,
            128,
            InetAddress.getByName(ConfigGenerator.LOCAL_SOCKS_HOST)
        )
        socksServerSocket = server
        VpnRuntimeState.appendLog(
            "INFO",
            "SOCKS5 dynamic tunnel listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT} (TCP + UDP DNS)"
        )

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !server.isClosed) {
                try {
                    val client = server.accept()
                    launch { handleSocks5Client(client, activeSession, scope) }
                } catch (_: Exception) {
                    break
                }
            }
        }
    }

    private fun handleSocks5Client(
        client: Socket,
        activeSession: Session,
        scope: CoroutineScope
    ) {
        client.use { socket ->
            socket.soTimeout = 30_000
            val input = socket.getInputStream()
            val output = socket.getOutputStream()

            // 1. SOCKS5 Method Selection
            val ver = input.read()
            val nMethods = input.read()
            if (ver != 0x05 || nMethods <= 0) return
            val methods = ByteArray(nMethods)
            if (readFully(input, methods) < nMethods) return
            output.write(byteArrayOf(0x05, 0x00))
            output.flush()

            // 2. SOCKS5 Request Header
            val reqHead = ByteArray(4)
            if (readFully(input, reqHead) < 4) return
            val cmd = reqHead[1].toInt() and 0xFF
            val atyp = reqHead[3].toInt() and 0xFF

            val destHost = when (atyp) {
                0x01 -> {
                    val ip = ByteArray(4)
                    if (readFully(input, ip) < 4) return
                    InetAddress.getByAddress(ip).hostAddress ?: return
                }
                0x03 -> {
                    val len = input.read()
                    if (len <= 0) return
                    val domain = ByteArray(len)
                    if (readFully(input, domain) < len) return
                    String(domain, Charsets.UTF_8)
                }
                0x04 -> {
                    val ip6 = ByteArray(16)
                    if (readFully(input, ip6) < 16) return
                    InetAddress.getByAddress(ip6).hostAddress ?: return
                }
                else -> return
            }

            val portHi = input.read()
            val portLo = input.read()
            if (portHi < 0 || portLo < 0) return
            val destPort = (portHi shl 8) or portLo

            when (cmd) {
                0x01 -> handleTcpConnect(input, output, activeSession, destHost, destPort)
                0x03 -> handleUdpAssociate(socket, input, output, activeSession, scope)
                else -> {
                    output.write(byteArrayOf(0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
                    output.flush()
                }
            }
        }
    }

    private fun handleTcpConnect(
        input: InputStream,
        output: OutputStream,
        activeSession: Session,
        destHost: String,
        destPort: Int
    ) {
        val channel = activeSession.openChannel("direct-tcpip") as ChannelDirectTCPIP
        channel.setHost(destHost)
        channel.setPort(destPort)
        channel.connect(12_000)

        output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        output.flush()

        val chanIn = channel.inputStream
        val chanOut = channel.outputStream

        val pumpUp = Thread {
            try {
                val buf = ByteArray(16_384)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    chanOut.write(buf, 0, n)
                    chanOut.flush()
                }
            } catch (_: Exception) {
            }
        }
        pumpUp.start()

        try {
            val buf = ByteArray(16_384)
            while (true) {
                val n = chanIn.read(buf)
                if (n < 0) break
                output.write(buf, 0, n)
                output.flush()
            }
        } catch (_: Exception) {
        } finally {
            channel.disconnect()
        }
    }

    /**
     * Handles SOCKS5 UDP ASSOCIATE (0x03) from hev-socks5-tunnel by relaying DNS queries
     * (port 53) over SSH direct-tcpip TCP DNS (RFC 1035 2-byte length prefix).
     */
    private fun handleUdpAssociate(
        controlSocket: Socket,
        input: InputStream,
        output: OutputStream,
        activeSession: Session,
        scope: CoroutineScope
    ) {
        val udpSocket = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
        val localPort = udpSocket.localPort
        controlSocket.soTimeout = 0

        output.write(
            byteArrayOf(
                0x05,
                0x00,
                0x00,
                0x01,
                127,
                0,
                0,
                1,
                ((localPort ushr 8) and 0xFF).toByte(),
                (localPort and 0xFF).toByte()
            )
        )
        output.flush()

        val relayJob = scope.launch(Dispatchers.IO) {
            val buf = ByteArray(4096)
            while (isActive && !udpSocket.isClosed && !controlSocket.isClosed) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    udpSocket.receive(packet)
                    val len = packet.length
                    if (len < 10) continue

                    val data = packet.data
                    val frag = data[2].toInt() and 0xFF
                    if (frag != 0) continue

                    val atyp = data[3].toInt() and 0xFF
                    var offset = 4
                    val dstHost: String = when (atyp) {
                        0x01 -> {
                            if (len < offset + 6) continue
                            val ip = InetAddress.getByAddress(data.copyOfRange(offset, offset + 4)).hostAddress
                            offset += 4
                            ip ?: continue
                        }
                        0x03 -> {
                            val dLen = data[offset].toInt() and 0xFF
                            offset += 1
                            if (len < offset + dLen + 2) continue
                            val host = String(data, offset, dLen, Charsets.UTF_8)
                            offset += dLen
                            host
                        }
                        0x04 -> {
                            if (len < offset + 18) continue
                            val ip6 = InetAddress.getByAddress(data.copyOfRange(offset, offset + 16)).hostAddress
                            offset += 16
                            ip6 ?: continue
                        }
                        else -> continue
                    }

                    val dstPort = ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
                    offset += 2
                    val payload = data.copyOfRange(offset, len)
                    val headerPrefix = data.copyOfRange(0, offset)
                    val clientSockAddr = packet.socketAddress

                    if (dstPort == 53 && payload.isNotEmpty()) {
                        launch(Dispatchers.IO) {
                            runCatching {
                                val dnsReply = queryDnsOverSshTcp(activeSession, dstHost, 53, payload)
                                if (dnsReply != null && dnsReply.isNotEmpty() && !udpSocket.isClosed) {
                                    val respBytes = ByteArray(headerPrefix.size + dnsReply.size)
                                    System.arraycopy(headerPrefix, 0, respBytes, 0, headerPrefix.size)
                                    System.arraycopy(dnsReply, 0, respBytes, headerPrefix.size, dnsReply.size)
                                    udpSocket.send(DatagramPacket(respBytes, respBytes.size, clientSockAddr))
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    break
                }
            }
        }

        try {
            // Per RFC 1928, UDP association stays open until the TCP control connection closes
            val sink = ByteArray(64)
            while (input.read(sink) >= 0) {
                // Keepalive loop
            }
        } catch (_: Exception) {
        } finally {
            relayJob.cancel()
            runCatching { udpSocket.close() }
        }
    }

    private fun queryDnsOverSshTcp(
        activeSession: Session,
        dnsHost: String,
        dnsPort: Int,
        query: ByteArray
    ): ByteArray? {
        val channel = activeSession.openChannel("direct-tcpip") as ChannelDirectTCPIP
        return try {
            channel.setHost(dnsHost)
            channel.setPort(dnsPort)
            channel.connect(8_000)

            val out = channel.outputStream
            val input = channel.inputStream
            val framed = ByteArray(2 + query.size)
            framed[0] = ((query.size ushr 8) and 0xFF).toByte()
            framed[1] = (query.size and 0xFF).toByte()
            System.arraycopy(query, 0, framed, 2, query.size)
            out.write(framed)
            out.flush()

            val lenBytes = ByteArray(2)
            if (readFully(input, lenBytes) < 2) return null
            val respLen = ((lenBytes[0].toInt() and 0xFF) shl 8) or (lenBytes[1].toInt() and 0xFF)
            if (respLen <= 0 || respLen > 4096) return null

            val resp = ByteArray(respLen)
            if (readFully(input, resp) < respLen) return null
            resp
        } finally {
            runCatching { channel.disconnect() }
        }
    }

    private fun readFully(input: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        return total
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        try {
            socksServerSocket?.close()
        } catch (_: Exception) {
        }
        socksServerSocket = null
        try {
            session?.disconnect()
        } catch (_: Exception) {
        }
        session = null
    }

    private class ProtectedDirectSocketFactory(
        private val protectSocket: (Socket) -> Boolean
    ) : SocketFactory {
        override fun createSocket(host: String, port: Int): Socket {
            val socket = Socket()
            val protected = protectSocket(socket)
            VpnRuntimeState.appendLog("INFO", "SSH direct socket protect()=$protected -> $host:$port")
            socket.connect(InetSocketAddress(host, port), 15_000)
            return socket
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }

    private class PayloadAndWsSocketFactory(
        private val remoteHost: String,
        private val remotePort: Int,
        private val httpProxy: String?,
        private val sniHost: String,
        private val wsPath: String,
        private val customPayload: String?,
        private val useTls: Boolean,
        private val protectSocket: (Socket) -> Boolean
    ) : SocketFactory {
        override fun createSocket(host: String, port: Int): Socket {
            val (connectHost, connectPort) = if (!httpProxy.isNullOrBlank()) {
                val colon = httpProxy.lastIndexOf(':')
                if (colon > 0) {
                    val h = httpProxy.substring(0, colon).trim('[', ']')
                    val p = httpProxy.substring(colon + 1).trim().toIntOrNull() ?: 8080
                    h to p
                } else {
                    httpProxy.trim() to 8080
                }
            } else {
                remoteHost to remotePort
            }

            // 1. Open raw TCP socket and immediately protect with VpnService.protect()
            val rawSocket = Socket()
            val protected = protectSocket(rawSocket)
            VpnRuntimeState.appendLog(
                "INFO",
                if (!httpProxy.isNullOrBlank()) {
                    "SSH HTTP Proxy socket protect()=$protected -> $connectHost:$connectPort (Target: $remoteHost:$remotePort)"
                } else {
                    "SSH-WS socket protect()=$protected -> $connectHost:$connectPort (SNI: $sniHost)"
                }
            )
            rawSocket.connect(InetSocketAddress(connectHost, connectPort), 15_000)

            // 2. Wrap with TLS + SNI if HTTPS WebSocket port
            val transportSocket: Socket = if (useTls) {
                val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
                val sslSocket = sslFactory.createSocket(
                    rawSocket,
                    sniHost,
                    connectPort,
                    true
                ) as SSLSocket
                val params = sslSocket.sslParameters
                params.serverNames = listOf(SNIHostName(sniHost))
                sslSocket.sslParameters = params
                sslSocket.startHandshake()
                sslSocket
            } else {
                rawSocket
            }

            // 3. Build payload / WebSocket Upgrade / HTTP CONNECT handshake
            val keyBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val wsKey = Base64.encodeToString(keyBytes, Base64.NO_WRAP)

            val handshake = if (!customPayload.isNullOrBlank()) {
                val expanded = customPayload
                    .replace("[host_port]", "$remoteHost:$remotePort")
                    .replace("[host]", remoteHost)
                    .replace("[port]", remotePort.toString())
                    .replace("[sni]", sniHost)
                    .replace("[path]", wsPath)
                    .replace("[ws_key]", wsKey)
                    .replace("[protocol]", "SSH-2.0")
                    .replace("[ua]", "PAO-V2Ray-NET/1.0")
                    .replace("[crlf]", "\r\n")
                    .replace("[lf]", "\n")
                    .replace("[cr]", "\r")
                    .replace("\\r\\n", "\r\n")
                if (expanded.endsWith("\r\n\r\n")) expanded else "$expanded\r\n\r\n"
            } else if (!httpProxy.isNullOrBlank()) {
                buildString {
                    append("CONNECT $remoteHost:$remotePort HTTP/1.1\r\n")
                    append("Host: $remoteHost:$remotePort\r\n")
                    append("Proxy-Connection: Keep-Alive\r\n")
                    append("User-Agent: PAO-V2Ray-NET/1.0\r\n")
                    append("\r\n")
                }
            } else {
                buildString {
                    append("GET $wsPath HTTP/1.1\r\n")
                    append("Host: $sniHost\r\n")
                    append("Upgrade: websocket\r\n")
                    append("Connection: Upgrade\r\n")
                    append("Sec-WebSocket-Key: $wsKey\r\n")
                    append("Sec-WebSocket-Version: 13\r\n")
                    append("User-Agent: PAO-V2Ray-NET/1.0\r\n")
                    append("\r\n")
                }
            }

            val out = transportSocket.getOutputStream()
            val chunks = handshake.split("[split]", "[delay_split]")
            chunks.forEachIndexed { idx, chunk ->
                if (idx > 0) Thread.sleep(150L)
                out.write(chunk.toByteArray(Charsets.UTF_8))
                out.flush()
            }

            // 4. Read until end of HTTP response headers (\r\n\r\n)
            val input = transportSocket.getInputStream()
            val headerBytes = ByteArrayOutputStream()
            var state = 0
            while (headerBytes.size() < 4096) {
                val b = input.read()
                if (b == -1) break
                headerBytes.write(b)
                state = when {
                    state == 0 && b == '\r'.code -> 1
                    state == 1 && b == '\n'.code -> 2
                    state == 2 && b == '\r'.code -> 3
                    state == 3 && b == '\n'.code -> 4
                    b == '\r'.code -> 1
                    else -> 0
                }
                if (state == 4) break
            }

            val responseText = headerBytes.toString(Charsets.UTF_8.name())
            val statusLine = responseText.lineSequence().firstOrNull().orEmpty()
            VpnRuntimeState.appendLog("CORE", "HTTP/WS handshake response: $statusLine")

            if (!statusLine.contains("101") && !statusLine.contains("200")) {
                transportSocket.close()
                throw IllegalStateException("Handshake rejected by server/proxy: $statusLine")
            }

            return transportSocket
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }
}
