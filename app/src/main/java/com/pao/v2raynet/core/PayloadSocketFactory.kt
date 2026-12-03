package com.pao.v2raynet.core

import android.net.VpnService
import com.jcraft.jsch.SocketFactory
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Custom JSch [SocketFactory] supporting:
 * 1. VpnService.protect(socket) loop prevention on raw TCP sockets.
 * 2. Optional HTTP Proxy host:port routing (defaulting to SSH host:port).
 * 3. Optional TLS/SSL + SNI handshake (for port 443 / SSL+Payload / WS-TLS).
 * 4. HTTP Injector / SocksHttp custom payload expansion:
 *    - `[crlf]`, `\r\n`, `[lfcr]`, `[cr]`, `[lf]`
 *    - `[host]`, `[port]`, `[host_port]`, `[ssh]`, `[sni]`, `[protocol]`, `[ua]`, `[raw]`, `[netData]`
 *    - `[split]` and `[delay_split]` chunked flush with 150ms pause
 * 5. Exact byte-by-byte HTTP response header reader (preserves subsequent SSH-2.0 banner bytes).
 */
class PayloadSocketFactory(
    private val vpnService: VpnService,
    private val sshHost: String,
    private val sshPort: Int,
    private val proxyHost: String?,
    private val proxyPort: Int?,
    private val rawPayload: String?,
    private val sniHost: String?,
    private val useTls: Boolean
) : SocketFactory {

    override fun createSocket(host: String, port: Int): Socket {
        val targetSshHost = sshHost.ifBlank { host }.trim()
        val targetSshPort = if (sshPort in 1..65535) sshPort else port.coerceIn(1, 65535)

        val cleanProxyHost = proxyHost?.trim()?.takeIf { it.isNotBlank() }
        val connectHost = cleanProxyHost ?: targetSshHost
        val connectPort = if (cleanProxyHost != null) {
            proxyPort?.takeIf { it in 1..65535 } ?: targetSshPort
        } else {
            targetSshPort
        }

        VpnRuntimeState.appendLog(
            "CORE",
            "Connecting SSH socket -> $connectHost:$connectPort (target=$targetSshHost:$targetSshPort, tls=$useTls)"
        )

        val tcpSocket = Socket()
        vpnService.protect(tcpSocket)
        tcpSocket.tcpNoDelay = true
        tcpSocket.keepAlive = true
        tcpSocket.soTimeout = HANDSHAKE_TIMEOUT_MS
        tcpSocket.connect(InetSocketAddress(connectHost, connectPort), HANDSHAKE_TIMEOUT_MS)

        val effectiveSocket: Socket = if (useTls) {
            val sniName = sniHost?.trim()?.takeIf { it.isNotBlank() } ?: connectHost
            val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val sslSocket = sslFactory.createSocket(
                tcpSocket,
                connectHost,
                connectPort,
                true
            ) as SSLSocket
            try {
                val params = sslSocket.sslParameters
                if (!isIpLiteral(sniName)) {
                    params.serverNames = listOf(SNIHostName(sniName))
                    sslSocket.sslParameters = params
                }
            } catch (_: Throwable) {
                // Fallback if platform rejects SNIHostName
            }
            sslSocket.soTimeout = HANDSHAKE_TIMEOUT_MS
            sslSocket.startHandshake()
            VpnRuntimeState.appendLog("INFO", "TLS/SNI handshake complete (SNI=$sniName)")
            sslSocket
        } else {
            tcpSocket
        }

        val payloadTemplate = rawPayload?.takeIf { it.isNotBlank() }
            ?: if (cleanProxyHost != null && !useTls) {
                "CONNECT [host_port] [protocol][crlf]Host: [host_port][crlf][crlf]"
            } else {
                null
            }

        if (!payloadTemplate.isNullOrBlank()) {
            executeHttpPayloadHandshake(
                socket = effectiveSocket,
                template = payloadTemplate,
                sshHost = targetSshHost,
                sshPort = targetSshPort,
                sniHost = sniHost?.trim()?.takeIf { it.isNotBlank() } ?: targetSshHost
            )
        } else {
            VpnRuntimeState.appendLog("INFO", "Direct SSH socket ready (no HTTP payload)")
        }

        // Clear handshake read timeout before passing stream to JSch session
        effectiveSocket.soTimeout = 0
        return effectiveSocket
    }

    override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()

    override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()

    private fun executeHttpPayloadHandshake(
        socket: Socket,
        template: String,
        sshHost: String,
        sshPort: Int,
        sniHost: String
    ) {
        val out = socket.getOutputStream()
        val input = socket.getInputStream()

        val expanded = expandPayloadPlaceholders(template, sshHost, sshPort, sniHost)
        val chunks = SPLIT_TAG_REGEX.split(expanded)

        VpnRuntimeState.appendLog(
            "INFO",
            "Sending HTTP payload (${chunks.size} chunk${if (chunks.size > 1) "s" else ""})..."
        )

        chunks.forEachIndexed { index, chunk ->
            if (chunk.isNotEmpty()) {
                out.write(chunk.toByteArray(Charsets.ISO_8859_1))
                out.flush()
            }
            if (index < chunks.lastIndex) {
                Thread.sleep(SPLIT_DELAY_MS)
            }
        }

        // Read HTTP status + headers byte-by-byte so we never consume subsequent SSH-2.0 banner bytes
        val headerBlock = readHttpHeaderBlock(input)
        val lines = headerBlock.split("\r\n", "\n").filter { it.isNotBlank() }
        val statusLine = lines.firstOrNull()?.trim().orEmpty()

        if (statusLine.isEmpty()) {
            throw IllegalStateException("Empty HTTP response from proxy/WebSocket server")
        }

        VpnRuntimeState.appendLog("CORE", "HTTP Response: $statusLine")

        val statusCode = parseHttpStatusCode(statusLine)
        if (statusCode !in 100..299) {
            throw IllegalStateException("Proxy/WebSocket rejected handshake: $statusLine")
        }
    }

    private fun readHttpHeaderBlock(input: InputStream): String {
        val buffer = ByteArrayOutputStream(512)
        var state = 0 // Tracks \r\n\r\n (or \n\n)

        while (buffer.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) break
            buffer.write(b)

            when (b) {
                '\r'.code -> {
                    state = when (state) {
                        0, 2 -> state + 1
                        else -> 1
                    }
                }
                '\n'.code -> {
                    state = when (state) {
                        1 -> 2
                        3 -> 4
                        2 -> 4 // Tolerate bare \n\n
                        else -> 0
                    }
                }
                else -> state = 0
            }

            if (state == 4) break
        }

        return buffer.toString(Charsets.ISO_8859_1.name())
    }

    private fun parseHttpStatusCode(statusLine: String): Int {
        val parts = statusLine.split(Regex("\\s+"))
        return parts.getOrNull(1)?.toIntOrNull() ?: -1
    }

    private fun isIpLiteral(host: String): Boolean {
        val ipv4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        return ipv4.matches(host) || host.contains(":")
    }

    companion object {
        private const val HANDSHAKE_TIMEOUT_MS = 15_000
        private const val SPLIT_DELAY_MS = 150L
        private const val MAX_HEADER_BYTES = 16_384
        private val SPLIT_TAG_REGEX = Regex("\\[(?:delay_)?split\\]", RegexOption.IGNORE_CASE)
        private const val DEFAULT_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        fun expandPayloadPlaceholders(
            template: String,
            sshHost: String,
            sshPort: Int,
            sniHost: String = sshHost
        ): String {
            val hostPort = "$sshHost:$sshPort"
            var result = template
                // Support both literal escaped \r\n and HTTP Injector [crlf] tags
                .replace("\\r\\n", "\r\n")
                .replace("\\r", "\r")
                .replace("\\n", "\n")
                .replace("[crlf]", "\r\n", ignoreCase = true)
                .replace("[lfcr]", "\n\r", ignoreCase = true)
                .replace("[cr]", "\r", ignoreCase = true)
                .replace("[lf]", "\n", ignoreCase = true)
                .replace("[host_port]", hostPort, ignoreCase = true)
                .replace("[ssh]", hostPort, ignoreCase = true)
                .replace("[host]", sshHost, ignoreCase = true)
                .replace("[sni]", sniHost, ignoreCase = true)
                .replace("[port]", sshPort.toString(), ignoreCase = true)
                .replace("[protocol]", "HTTP/1.1", ignoreCase = true)
                .replace("[ua]", DEFAULT_MOBILE_UA, ignoreCase = true)
                .replace("[raw]", "CONNECT $hostPort HTTP/1.1", ignoreCase = true)
                .replace("[netData]", "CONNECT $hostPort HTTP/1.1", ignoreCase = true)
                .replace("[method]", "CONNECT", ignoreCase = true)

            // Normalize bare \n to \r\n (excluding already paired \r\n)
            result = result.replace(Regex("(?<!\r)\n"), "\r\n")

            if (!result.endsWith("\r\n\r\n")) {
                result = if (result.endsWith("\r\n")) "$result\r\n" else "$result\r\n\r\n"
            }

            return result
        }
    }
}
