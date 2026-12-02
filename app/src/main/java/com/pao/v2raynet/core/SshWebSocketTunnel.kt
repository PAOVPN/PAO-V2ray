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
 * Real JSch SSH client that performs an HTTP/HTTPS WebSocket Upgrade handshake
 * (GET /path HTTP/1.1 + Upgrade: websocket + SNI) for ssh_ws or connects over
 * a local SlowDNS tunnel (127.0.0.1:7000), exposing a full SOCKS5 proxy on 127.0.0.1:10808.
 *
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
            parts[0] to parts[1]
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

        if (!useLocalSlowDnsForwarder) {
            val sniHost = node.sni?.takeIf { it.isNotBlank() } ?: node.host
            val wsPath = node.path?.takeIf { it.isNotBlank() } ?: "/"
            val useTls = node.port == 443 || node.port == 8443
            jschSession.setSocketFactory(
                WebSocketUpgradeSocketFactory(
                    remoteHost = node.host,
                    remotePort = node.port,
                    sniHost = sniHost,
                    wsPath = wsPath,
                    customPayload = node.customPayload,
                    useTls = useTls,
                    protectSocket = protectSocket
                )
            )
        } else {
            jschSession.setSocketFactory(ProtectedDirectSocketFactory(protectSocket))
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
            "SOCKS5 dynamic tunnel listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}"
        )

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !server.isClosed) {
                try {
                    val client = server.accept()
                    launch { handleSocks5Client(client, activeSession) }
                } catch (_: Exception) {
                    break
                }
            }
        }
    }

    private fun handleSocks5Client(client: Socket, activeSession: Session) {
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

            // 2. SOCKS5 Request Header (CONNECT only)
            val reqHead = ByteArray(4)
            if (readFully(input, reqHead) < 4) return
            val cmd = reqHead[1].toInt() and 0xFF
            val atyp = reqHead[3].toInt() and 0xFF
            if (cmd != 0x01) {
                output.write(byteArrayOf(0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
                return
            }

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

            // 3. Forward over JSch direct-tcpip channel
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
            VpnRuntimeState.appendLog("INFO", "SSH socket protect()=$protected -> $host:$port")
            socket.connect(InetSocketAddress(host, port), 15_000)
            return socket
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }

    private class WebSocketUpgradeSocketFactory(
        private val remoteHost: String,
        private val remotePort: Int,
        private val sniHost: String,
        private val wsPath: String,
        private val customPayload: String?,
        private val useTls: Boolean,
        private val protectSocket: (Socket) -> Boolean
    ) : SocketFactory {
        override fun createSocket(host: String, port: Int): Socket {
            // 1. Open raw TCP socket and immediately protect with VpnService.protect()
            val rawSocket = Socket()
            val protected = protectSocket(rawSocket)
            VpnRuntimeState.appendLog(
                "INFO",
                "SSH-WS socket protect()=$protected -> $remoteHost:$remotePort (SNI: $sniHost)"
            )
            rawSocket.connect(InetSocketAddress(remoteHost, remotePort), 15_000)

            // 2. Wrap with TLS + SNI if HTTPS WebSocket port (443 / 8443)
            val transportSocket: Socket = if (useTls) {
                val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
                val sslSocket = sslFactory.createSocket(
                    rawSocket,
                    sniHost,
                    remotePort,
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

            // 3. Perform HTTP WebSocket Upgrade handshake (or expand Custom Payload)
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
                    .replace("[crlf]", "\r\n")
                    .replace("[lf]", "\n")
                    .replace("[cr]", "\r")
                    .replace("\\r\\n", "\r\n")
                if (expanded.endsWith("\r\n\r\n")) expanded else "$expanded\r\n\r\n"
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
            out.write(handshake.toByteArray(Charsets.UTF_8))
            out.flush()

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
            VpnRuntimeState.appendLog("CORE", "WS Upgrade response: $statusLine")

            if (!statusLine.contains("101") && !statusLine.contains("200")) {
                transportSocket.close()
                throw IllegalStateException("WebSocket upgrade failed: $statusLine")
            }

            return transportSocket
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }
}
