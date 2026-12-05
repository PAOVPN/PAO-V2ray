package com.pao.v2raynet.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SocketFactory
import com.pao.v2raynet.data.ServerNode
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Properties
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages DNSTT SlowDNS tunnels using the native `libdnstt.so` binary extracted into
 * `applicationInfo.nativeLibraryDir`:
 * 1. Accepts ANY user-supplied Custom DNS IP/Port, DoH URL, or DoT Host:Port (no hardcoded whitelist).
 * 2. Supports UDP (`-udp`), DNS-over-HTTPS (`-doh`), and DNS-over-TLS (`-dot`).
 * 3. Runs `libdnstt.so` listening on `127.0.0.1:7000` and streams logs to [VpnRuntimeState].
 * 4. Bridges `127.0.0.1:7000` -> `127.0.0.1:10808` either via JSch SSH dynamic SOCKS5 (when
 *    SSH credentials are provided) or direct SOCKS5 TCP relay (when SSH credentials are empty).
 */
class SlowDnsTunnelManager(private val vpnService: VpnService) {

    @Volatile
    private var dnsttProcess: Process? = null

    @Volatile
    private var logThread: Thread? = null

    @Volatile
    private var sshSession: Session? = null

    @Volatile
    private var socksServerSocket: ServerSocket? = null

    @Volatile
    private var acceptThread: Thread? = null

    private var workerPool: ExecutorService? = null
    private val running = AtomicBoolean(false)

    private val totalDownBytes = AtomicLong(0L)
    private val totalUpBytes = AtomicLong(0L)

    fun getTotalDownBytes(): Long = totalDownBytes.get()
    fun getTotalUpBytes(): Long = totalUpBytes.get()
    fun isAlive(): Boolean = running.get() && (dnsttProcess?.isAlive == true)

    fun start(node: ServerNode) {
        stop()
        totalDownBytes.set(0L)
        totalUpBytes.set(0L)

        val rawDns = node.dnsResolver?.trim()?.takeIf { it.isNotBlank() }
            ?: node.proxyHost?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Custom DNS IP / Resolver is required for SlowDNS")

        val nsDomain = node.nameserver?.trim()?.takeIf { it.isNotBlank() }
            ?: node.host.trim().takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Nameserver (NS Domain) is required for SlowDNS")

        val pubKey = node.publicKey?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("DNSTT Public Key is required for SlowDNS")

        val mode = normalizeDnsMode(node.dnsMode, rawDns)
        val (flag, targetArg) = buildDnsFlagAndTarget(mode, rawDns)

        val binaryFile = File(vpnService.applicationInfo.nativeLibraryDir, DNSTT_BINARY_NAME)
        if (!binaryFile.exists()) {
            throw IllegalStateException(
                "$DNSTT_BINARY_NAME not found in ${vpnService.applicationInfo.nativeLibraryDir}. " +
                    "Build APK with Go DNSTT step enabled."
            )
        }
        if (!binaryFile.canExecute()) {
            binaryFile.setExecutable(true, false)
        }

        val cmd = listOf(
            binaryFile.absolutePath,
            flag,
            targetArg,
            "-pubkey",
            pubKey,
            nsDomain,
            "$DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT"
        )

        VpnRuntimeState.appendLog(
            "SLOWDNS",
            "Starting $DNSTT_BINARY_NAME ($flag $targetArg, ns=$nsDomain -> $DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT)"
        )

        val process = ProcessBuilder(cmd)
            .redirectErrorStream(true)
            .start()
        dnsttProcess = process
        running.set(true)

        val recentOutput = StringBuilder()
        logThread = Thread({
            try {
                process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            synchronized(recentOutput) {
                                if (recentOutput.length < 1024) {
                                    if (recentOutput.isNotEmpty()) recentOutput.append(" | ")
                                    recentOutput.append(trimmed)
                                }
                            }
                            VpnRuntimeState.appendLog("SLOWDNS", trimmed)
                        }
                        line = reader.readLine()
                    }
                }
            } catch (_: Throwable) {
            }
        }, "dnstt-log-reader").apply {
            isDaemon = true
            start()
        }

        waitForDnsttListener(process, recentOutput)

        val sshUser = node.username?.trim().orEmpty()
        val sshPass = node.password.orEmpty()

        if (sshUser.isNotBlank()) {
            startSshBridgeOverDnstt(sshUser, sshPass)
        } else {
            startDirectSocksRelayOverDnstt()
        }
    }

    private fun waitForDnsttListener(process: Process, recentOutput: StringBuilder) {
        repeat(65) {
            if (!process.isAlive) {
                val exitCode = try {
                    process.exitValue()
                } catch (_: Throwable) {
                    -1
                }
                val errText = synchronized(recentOutput) { recentOutput.toString() }
                throw IllegalStateException(
                    "libdnstt.so exited early (code=$exitCode)${if (errText.isNotBlank()) ": $errText" else ""}"
                )
            }
            val ready = try {
                Socket().use { probe ->
                    vpnService.protect(probe)
                    probe.connect(InetSocketAddress(DNSTT_LISTEN_HOST, DNSTT_LISTEN_PORT), 120)
                }
                true
            } catch (_: Throwable) {
                false
            }
            if (ready) {
                VpnRuntimeState.appendLog(
                    "OK",
                    "DNSTT tunnel ready on $DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT"
                )
                return
            }
            Thread.sleep(120L)
        }
        throw IllegalStateException(
            "Timed out waiting for libdnstt.so on $DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT"
        )
    }

    private fun startSshBridgeOverDnstt(username: String, password: String) {
        val localSocketFactory = object : SocketFactory {
            override fun createSocket(host: String, port: Int): Socket {
                val sock = Socket()
                vpnService.protect(sock)
                sock.tcpNoDelay = true
                sock.keepAlive = true
                sock.connect(InetSocketAddress(DNSTT_LISTEN_HOST, DNSTT_LISTEN_PORT), 20_000)
                return sock
            }

            override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
            override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
        }

        val jsch = JSch()
        val session = jsch.getSession(username, DNSTT_LISTEN_HOST, DNSTT_LISTEN_PORT).apply {
            setPassword(password)
            setSocketFactory(localSocketFactory)
            setConfig(Properties().apply {
                put("StrictHostKeyChecking", "no")
                put("PreferredAuthentications", "password,keyboard-interactive")
                put("Compression", "no")
            })
            serverAliveInterval = 15_000
            serverAliveCountMax = 3
        }

        VpnRuntimeState.appendLog(
            "SLOWDNS",
            "Authenticating SSH over SlowDNS ($username@$DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT)..."
        )
        session.connect(25_000)
        sshSession = session
        VpnRuntimeState.appendLog("OK", "SSH over SlowDNS authenticated (${session.serverVersion})")

        val server = bindLocalSocksServer()
        acceptThread = Thread({
            while (running.get() && !server.isClosed) {
                val client = try {
                    server.accept()
                } catch (_: Throwable) {
                    break
                }
                workerPool?.execute {
                    handleSocks5ClientOverSsh(client, session)
                } ?: closeQuietly(client)
            }
        }, "slowdns-ssh-socks5").apply {
            isDaemon = true
            start()
        }

        VpnRuntimeState.appendLog(
            "OK",
            "SlowDNS + SSH SOCKS5 listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}"
        )
    }

    private fun startDirectSocksRelayOverDnstt() {
        val server = bindLocalSocksServer()
        acceptThread = Thread({
            while (running.get() && !server.isClosed) {
                val client = try {
                    server.accept()
                } catch (_: Throwable) {
                    break
                }
                workerPool?.execute {
                    relayClientDirectlyToDnstt(client)
                } ?: closeQuietly(client)
            }
        }, "slowdns-direct-relay").apply {
            isDaemon = true
            start()
        }

        VpnRuntimeState.appendLog(
            "OK",
            "SlowDNS direct SOCKS5 relay listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT} -> $DNSTT_LISTEN_HOST:$DNSTT_LISTEN_PORT"
        )
    }

    private fun bindLocalSocksServer(): ServerSocket {
        val server = ServerSocket().apply {
            reuseAddress = true
            bind(
                InetSocketAddress(
                    InetAddress.getByName(ConfigGenerator.LOCAL_SOCKS_HOST),
                    ConfigGenerator.LOCAL_SOCKS_PORT
                ),
                128
            )
        }
        socksServerSocket = server
        workerPool = Executors.newCachedThreadPool()
        return server
    }

    private fun relayClientDirectlyToDnstt(client: Socket) {
        var upstream: Socket? = null
        try {
            client.tcpNoDelay = true
            upstream = Socket().apply {
                vpnService.protect(this)
                tcpNoDelay = true
                keepAlive = true
                connect(InetSocketAddress(DNSTT_LISTEN_HOST, DNSTT_LISTEN_PORT), 12_000)
            }

            val clientIn = client.getInputStream()
            val clientOut = client.getOutputStream()
            val upIn = upstream.getInputStream()
            val upOut = upstream.getOutputStream()

            val upPump = Thread({
                pumpStream(clientIn, upOut, totalUpBytes)
                try {
                    upstream.shutdownOutput()
                } catch (_: Throwable) {
                }
            }, "dnstt-up").apply {
                isDaemon = true
                start()
            }

            pumpStream(upIn, clientOut, totalDownBytes)
            try {
                client.shutdownOutput()
            } catch (_: Throwable) {
            }
            try {
                upPump.join(300L)
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        } finally {
            closeQuietly(upstream)
            closeQuietly(client)
        }
    }

    fun stop() {
        running.set(false)

        try {
            socksServerSocket?.close()
        } catch (_: Throwable) {
        }
        socksServerSocket = null

        try {
            acceptThread?.interrupt()
        } catch (_: Throwable) {
        }
        acceptThread = null

        try {
            workerPool?.shutdownNow()
        } catch (_: Throwable) {
        }
        workerPool = null

        try {
            sshSession?.disconnect()
        } catch (_: Throwable) {
        }
        sshSession = null

        val proc = dnsttProcess
        dnsttProcess = null
        if (proc != null) {
            try {
                proc.destroy()
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    if (proc.isAlive) {
                        proc.destroyForcibly()
                    }
                }
            } catch (_: Throwable) {
            }
        }

        try {
            logThread?.interrupt()
        } catch (_: Throwable) {
        }
        logThread = null
    }

    private fun handleSocks5ClientOverSsh(client: Socket, session: Session) {
        try {
            client.tcpNoDelay = true
            val input = client.getInputStream()
            val output = client.getOutputStream()

            val ver = input.read()
            if (ver != 0x05) {
                client.close()
                return
            }
            val nMethods = input.read()
            if (nMethods <= 0) {
                client.close()
                return
            }
            val methods = ByteArray(nMethods)
            readFully(input, methods)
            output.write(byteArrayOf(0x05, 0x00))
            output.flush()

            val reqVer = input.read()
            val cmd = input.read()
            input.read() // RSV
            val atyp = input.read()
            if (reqVer != 0x05 || cmd < 0 || atyp < 0) {
                client.close()
                return
            }

            val destHost = when (atyp) {
                0x01 -> {
                    val addr = ByteArray(4)
                    readFully(input, addr)
                    InetAddress.getByAddress(addr).hostAddress ?: "0.0.0.0"
                }
                0x03 -> {
                    val len = input.read()
                    if (len <= 0) {
                        client.close()
                        return
                    }
                    val domain = ByteArray(len)
                    readFully(input, domain)
                    String(domain, Charsets.UTF_8)
                }
                0x04 -> {
                    val addr = ByteArray(16)
                    readFully(input, addr)
                    InetAddress.getByAddress(addr).hostAddress ?: "::"
                }
                else -> {
                    sendSocksReply(output, 0x08)
                    client.close()
                    return
                }
            }

            val portHi = input.read()
            val portLo = input.read()
            if (portHi < 0 || portLo < 0) {
                client.close()
                return
            }
            val destPort = (portHi shl 8) or portLo

            when (cmd) {
                0x01 -> handleTcpConnect(client, input, output, session, destHost, destPort)
                0x03 -> handleUdpAssociate(client, input, output, session)
                else -> {
                    sendSocksReply(output, 0x07)
                    client.close()
                }
            }
        } catch (_: Throwable) {
            closeQuietly(client)
        }
    }

    private fun handleTcpConnect(
        client: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        session: Session,
        destHost: String,
        destPort: Int
    ) {
        if (!session.isConnected) {
            sendSocksReply(clientOut, 0x01)
            closeQuietly(client)
            return
        }

        var channel: ChannelDirectTCPIP? = null
        try {
            channel = (session.openChannel("direct-tcpip") as ChannelDirectTCPIP).apply {
                setHost(destHost)
                setPort(destPort)
                setOrgIPAddress("127.0.0.1")
                setOrgPort(0)
            }
            val sshIn = channel.inputStream
            val sshOut = channel.outputStream
            channel.connect(15_000)

            sendSocksReply(clientOut, 0x00)

            val upPump = Thread({
                pumpStream(clientIn, sshOut, totalUpBytes)
                try {
                    channel.disconnect()
                } catch (_: Throwable) {
                }
            }, "slowdns-ssh-up").apply {
                isDaemon = true
                start()
            }

            pumpStream(sshIn, clientOut, totalDownBytes)
            try {
                client.shutdownOutput()
            } catch (_: Throwable) {
            }
            try {
                upPump.join(300L)
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
            try {
                sendSocksReply(clientOut, 0x05)
            } catch (_: Throwable) {
            }
        } finally {
            try {
                channel?.disconnect()
            } catch (_: Throwable) {
            }
            closeQuietly(client)
        }
    }

    private fun handleUdpAssociate(
        controlSocket: Socket,
        controlIn: InputStream,
        controlOut: OutputStream,
        session: Session
    ) {
        val udpSocket = DatagramSocket(0, InetAddress.getByName(ConfigGenerator.LOCAL_SOCKS_HOST))
        try {
            val localPort = udpSocket.localPort
            controlOut.write(
                byteArrayOf(
                    0x05, 0x00, 0x00, 0x01,
                    127, 0, 0, 1,
                    ((localPort ushr 8) and 0xFF).toByte(),
                    (localPort and 0xFF).toByte()
                )
            )
            controlOut.flush()

            val controlWatcher = Thread({
                try {
                    val buf = ByteArray(64)
                    while (running.get() && !controlSocket.isClosed) {
                        if (controlIn.read(buf) == -1) break
                    }
                } catch (_: Throwable) {
                } finally {
                    try {
                        udpSocket.close()
                    } catch (_: Throwable) {
                    }
                }
            }, "slowdns-udp-ctrl").apply {
                isDaemon = true
                start()
            }

            val recvBuf = ByteArray(4096)
            while (running.get() && !udpSocket.isClosed && session.isConnected) {
                val packet = DatagramPacket(recvBuf, recvBuf.size)
                try {
                    udpSocket.receive(packet)
                } catch (_: Throwable) {
                    break
                }

                val data = packet.data
                val len = packet.length
                if (len < 10) continue
                val frag = data[2].toInt() and 0xFF
                if (frag != 0) continue

                val atyp = data[3].toInt() and 0xFF
                var offset = 4
                val dstHost: String = when (atyp) {
                    0x01 -> {
                        if (len < offset + 6) continue
                        val addr = data.copyOfRange(offset, offset + 4)
                        offset += 4
                        InetAddress.getByAddress(addr).hostAddress ?: continue
                    }
                    0x03 -> {
                        val dLen = data[offset].toInt() and 0xFF
                        offset += 1
                        if (len < offset + dLen + 2) continue
                        val hostStr = String(data, offset, dLen, Charsets.UTF_8)
                        offset += dLen
                        hostStr
                    }
                    0x04 -> {
                        if (len < offset + 18) continue
                        val addr = data.copyOfRange(offset, offset + 16)
                        offset += 16
                        InetAddress.getByAddress(addr).hostAddress ?: continue
                    }
                    else -> continue
                }

                val dstPort = ((data[offset].toInt() and 0xFF) shl 8) or
                    (data[offset + 1].toInt() and 0xFF)
                offset += 2

                val headerEnd = offset
                val payload = data.copyOfRange(headerEnd, len)
                totalUpBytes.addAndGet(payload.size.toLong())

                if (dstPort == 53) {
                    val clientAddr = packet.address
                    val clientPort = packet.port
                    val headerPrefix = data.copyOfRange(0, headerEnd)
                    workerPool?.execute {
                        val dnsReply = resolveDnsOverSshTcp(session, dstHost, dstPort, payload)
                        if (dnsReply != null && !udpSocket.isClosed) {
                            totalDownBytes.addAndGet(dnsReply.size.toLong())
                            val outPacketBytes = ByteArray(headerPrefix.size + dnsReply.size)
                            System.arraycopy(headerPrefix, 0, outPacketBytes, 0, headerPrefix.size)
                            System.arraycopy(dnsReply, 0, outPacketBytes, headerPrefix.size, dnsReply.size)
                            try {
                                udpSocket.send(
                                    DatagramPacket(outPacketBytes, outPacketBytes.size, clientAddr, clientPort)
                                )
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }
            }
            controlWatcher.interrupt()
        } finally {
            try {
                udpSocket.close()
            } catch (_: Throwable) {
            }
            closeQuietly(controlSocket)
        }
    }

    private fun resolveDnsOverSshTcp(
        session: Session,
        dnsHost: String,
        dnsPort: Int,
        queryPayload: ByteArray
    ): ByteArray? {
        if (!session.isConnected) return null
        var channel: ChannelDirectTCPIP? = null
        return try {
            channel = (session.openChannel("direct-tcpip") as ChannelDirectTCPIP).apply {
                setHost(dnsHost)
                setPort(dnsPort)
                setOrgIPAddress("127.0.0.1")
                setOrgPort(0)
            }
            val sshIn = channel.inputStream
            val sshOut = channel.outputStream
            channel.connect(8_000)

            val framed = ByteArray(2 + queryPayload.size)
            framed[0] = ((queryPayload.size ushr 8) and 0xFF).toByte()
            framed[1] = (queryPayload.size and 0xFF).toByte()
            System.arraycopy(queryPayload, 0, framed, 2, queryPayload.size)
            sshOut.write(framed)
            sshOut.flush()

            val dis = DataInputStream(sshIn)
            val respLen = dis.readUnsignedShort()
            if (respLen <= 0 || respLen > 4096) return null
            val resp = ByteArray(respLen)
            dis.readFully(resp)
            resp
        } catch (_: Throwable) {
            null
        } finally {
            try {
                channel?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun pumpStream(src: InputStream, dst: OutputStream, counter: AtomicLong) {
        val buf = ByteArray(16_384)
        try {
            while (running.get()) {
                val read = src.read(buf)
                if (read == -1) break
                if (read > 0) {
                    dst.write(buf, 0, read)
                    dst.flush()
                    counter.addAndGet(read.toLong())
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun sendSocksReply(out: OutputStream, rep: Int) {
        val reply = ByteArrayOutputStream(10)
        reply.write(0x05)
        reply.write(rep)
        reply.write(0x00)
        reply.write(0x01)
        reply.write(byteArrayOf(0, 0, 0, 0, 0, 0))
        out.write(reply.toByteArray())
        out.flush()
    }

    private fun readFully(input: InputStream, target: ByteArray) {
        var offset = 0
        while (offset < target.size) {
            val n = input.read(target, offset, target.size - offset)
            if (n < 0) throw EOFException("Unexpected EOF on SOCKS5 stream")
            offset += n
        }
    }

    private fun closeQuietly(socket: Socket?) {
        try {
            socket?.close()
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val DNSTT_BINARY_NAME = "libdnstt.so"
        const val DNSTT_LISTEN_HOST = "127.0.0.1"
        const val DNSTT_LISTEN_PORT = 7000

        fun normalizeDnsMode(rawMode: String?, rawResolver: String): String {
            val lower = rawMode?.trim()?.lowercase().orEmpty()
            return when {
                lower == "doh" || lower == "https" -> "doh"
                lower == "dot" || lower == "tls" -> "dot"
                lower == "udp" -> "udp"
                rawResolver.trim().startsWith("https://", ignoreCase = true) ||
                    rawResolver.trim().startsWith("http://", ignoreCase = true) -> "doh"
                rawResolver.trim().endsWith(":853") -> "dot"
                else -> "udp"
            }
        }

        fun buildDnsFlagAndTarget(mode: String, rawResolver: String): Pair<String, String> {
            val clean = rawResolver.trim()
            return when (mode.lowercase()) {
                "doh" -> {
                    val url = if (clean.startsWith("https://", ignoreCase = true) ||
                        clean.startsWith("http://", ignoreCase = true)
                    ) {
                        clean
                    } else {
                        "https://$clean/dns-query"
                    }
                    "-doh" to url
                }
                "dot" -> "-dot" to ensureHostPort(clean, 853)
                else -> "-udp" to ensureHostPort(clean, 53)
            }
        }

        fun ensureHostPort(rawHostPort: String, defaultPort: Int): String {
            val trimmed = rawHostPort.trim()
            if (trimmed.isBlank()) return "1.1.1.1:$defaultPort"

            // Bracketed IPv6 e.g. [2606:4700:4700::1111] or [2606:4700:4700::1111]:5353
            if (trimmed.startsWith("[")) {
                val closeIdx = trimmed.indexOf(']')
                return if (closeIdx > 0 && closeIdx + 1 < trimmed.length && trimmed[closeIdx + 1] == ':') {
                    trimmed
                } else if (closeIdx > 0) {
                    "${trimmed.substring(0, closeIdx + 1)}:$defaultPort"
                } else {
                    trimmed
                }
            }

            // Unbracketed IPv6 literal (contains multiple colons)
            val firstColon = trimmed.indexOf(':')
            val lastColon = trimmed.lastIndexOf(':')
            if (firstColon != lastColon) {
                return "[$trimmed]:$defaultPort"
            }

            // IPv4 or hostname with optional :port
            return if (lastColon > 0) {
                val portPart = trimmed.substring(lastColon + 1).toIntOrNull()
                if (portPart != null && portPart in 1..65535) {
                    trimmed
                } else {
                    "${trimmed.substring(0, lastColon)}:$defaultPort"
                }
            } else {
                "$trimmed:$defaultPort"
            }
        }

        /**
         * Reads the active non-VPN physical network's DNS servers (mobile SIM / Wi-Fi) from Android
         * [ConnectivityManager] so carrier internal DNS IPs (e.g. Dtac/True/AIS) can be auto-filled.
         */
        fun detectActiveNetworkDns(context: Context): List<String> {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return emptyList()

            val candidateNetworks = mutableListOf<android.net.Network>()
            val active = cm.activeNetwork
            val all = try {
                @Suppress("DEPRECATION")
                cm.allNetworks.toList()
            } catch (_: Throwable) {
                emptyList()
            }

            // Prefer non-VPN cellular networks first, then non-VPN Wi-Fi, then other non-VPN, then active
            val nonVpnNetworks = all.filter { net ->
                val caps = cm.getNetworkCapabilities(net)
                caps != null &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            }.sortedByDescending { net ->
                val caps = cm.getNetworkCapabilities(net)
                when {
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> 2
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> 1
                    else -> 0
                }
            }

            candidateNetworks.addAll(nonVpnNetworks)
            if (active != null && !candidateNetworks.contains(active)) {
                candidateNetworks.add(active)
            }

            for (net in candidateNetworks) {
                val linkProps = try {
                    cm.getLinkProperties(net)
                } catch (_: Throwable) {
                    null
                } ?: continue

                val servers = linkProps.dnsServers
                if (servers.isNotEmpty()) {
                    val ipv4 = servers.filterIsInstance<Inet4Address>()
                        .mapNotNull { it.hostAddress?.substringBefore('%')?.trim() }
                        .filter { it.isNotBlank() }
                    val ipv6 = servers.filterIsInstance<Inet6Address>()
                        .mapNotNull { it.hostAddress?.substringBefore('%')?.trim() }
                        .filter { it.isNotBlank() }
                    val combined = (ipv4 + ipv6).distinct()
                    if (combined.isNotEmpty()) return combined
                }
            }
            return emptyList()
        }

        fun detectPrimaryNetworkDns(context: Context): String? =
            detectActiveNetworkDns(context).firstOrNull()
    }
}
