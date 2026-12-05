package com.pao.v2raynet.core

import android.net.VpnService
import com.jcraft.jsch.ChannelDirectTCPIP
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.pao.v2raynet.data.ServerNode
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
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
 * Manages an authenticated JSch SSH session over [PayloadSocketFactory] (WebSocket + HTTP Proxy +
 * HTTP Injector Custom Payload + optional TLS/SNI) and exposes an RFC 1928 local SOCKS5 server on
 * `127.0.0.1:10808` so `hev-socks5-tunnel` ([hev.htproxy.TProxyService]) forwards all device
 * TCP & DNS traffic seamlessly through the SSH tunnel.
 */
class SshWsTunnelManager(private val vpnService: VpnService) {

    @Volatile
    private var session: Session? = null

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
    fun isAlive(): Boolean = running.get() && (session?.isConnected == true)

    fun start(node: ServerNode) {
        stop()
        totalDownBytes.set(0L)
        totalUpBytes.set(0L)

        val sshHost = node.host.trim()
        val sshPort = node.port.coerceIn(1, 65535)
        val user = node.username?.trim().orEmpty()
        val pass = node.password.orEmpty()

        if (sshHost.isBlank()) {
            throw IllegalArgumentException("SSH Host is empty")
        }
        if (user.isBlank()) {
            throw IllegalArgumentException("SSH Username is required")
        }

        val useTls = node.security.equals("tls", ignoreCase = true) ||
            node.transport.equals("ssl", ignoreCase = true)

        val socketFactory = PayloadSocketFactory(
            vpnService = vpnService,
            sshHost = sshHost,
            sshPort = sshPort,
            proxyHost = node.proxyHost,
            proxyPort = node.proxyPort,
            rawPayload = node.payload,
            sniHost = node.sni,
            useTls = useTls
        )

        val jsch = JSch()
        val jschSession = jsch.getSession(user, sshHost, sshPort).apply {
            setPassword(pass)
            setSocketFactory(socketFactory)
            setConfig(Properties().apply {
                put("StrictHostKeyChecking", "no")
                put("PreferredAuthentications", "password,keyboard-interactive")
                put("Compression", "no")
            })
            serverAliveInterval = 15_000
            serverAliveCountMax = 3
        }

        VpnRuntimeState.appendLog("CORE", "Authenticating SSH session ($user@$sshHost:$sshPort)...")
        jschSession.connect(20_000)
        session = jschSession
        VpnRuntimeState.appendLog("OK", "SSH session authenticated (${jschSession.serverVersion})")

        // Bind local RFC 1928 SOCKS5 dynamic listener on 127.0.0.1:10808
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
        running.set(true)

        acceptThread = Thread({
            while (running.get() && !server.isClosed) {
                val client = try {
                    server.accept()
                } catch (_: Throwable) {
                    break
                }
                workerPool?.execute {
                    handleSocks5Client(client, jschSession)
                } ?: run {
                    try {
                        client.close()
                    } catch (_: Throwable) {
                    }
                }
            }
        }, "ssh-socks5-accept").apply {
            isDaemon = true
            start()
        }

        VpnRuntimeState.appendLog(
            "OK",
            "SSH dynamic SOCKS5 proxy listening on ${ConfigGenerator.LOCAL_SOCKS_HOST}:${ConfigGenerator.LOCAL_SOCKS_PORT}"
        )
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
            session?.disconnect()
        } catch (_: Throwable) {
        }
        session = null
    }

    private fun handleSocks5Client(client: Socket, sshSession: Session) {
        try {
            client.tcpNoDelay = true
            val input = client.getInputStream()
            val output = client.getOutputStream()

            // 1. SOCKS5 Greeting: [VER, NMETHODS, METHODS...]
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
            // Accept NO AUTHENTICATION REQUIRED (0x00)
            output.write(byteArrayOf(0x05, 0x00))
            output.flush()

            // 2. SOCKS5 Request: [VER, CMD, RSV, ATYP, DST.ADDR, DST.PORT]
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
                    sendSocksReply(output, 0x08) // Address type not supported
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
                0x01 -> handleTcpConnect(client, input, output, sshSession, destHost, destPort)
                0x03 -> handleUdpAssociate(client, input, output, sshSession)
                else -> {
                    sendSocksReply(output, 0x07) // Command not supported
                    client.close()
                }
            }
        } catch (_: Throwable) {
            try {
                client.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun handleTcpConnect(
        client: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        sshSession: Session,
        destHost: String,
        destPort: Int
    ) {
        if (!sshSession.isConnected) {
            sendSocksReply(clientOut, 0x01)
            client.close()
            return
        }

        var channel: ChannelDirectTCPIP? = null
        try {
            channel = (sshSession.openChannel("direct-tcpip") as ChannelDirectTCPIP).apply {
                setHost(destHost)
                setPort(destPort)
                setOrgIPAddress("127.0.0.1")
                setOrgPort(0)
            }
            val sshIn = channel.inputStream
            val sshOut = channel.outputStream
            channel.connect(12_000)

            sendSocksReply(clientOut, 0x00)

            val upPump = Thread({
                pumpStream(clientIn, sshOut, totalUpBytes)
                try {
                    channel.disconnect()
                } catch (_: Throwable) {
                }
            }, "ssh-up").apply {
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
            try {
                client.close()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Handles SOCKS5 UDP ASSOCIATE from hev-socks5-tunnel:
     * Translates DNS queries (port 53) into DNS-over-TCP over SSH `direct-tcpip`
     * so DNS resolution works cleanly inside the encrypted SSH tunnel with zero leaks.
     */
    private fun handleUdpAssociate(
        controlSocket: Socket,
        controlIn: InputStream,
        controlOut: OutputStream,
        sshSession: Session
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

            // Monitor TCP control connection; closing it terminates the UDP association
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
            }, "socks5-udp-ctrl").apply {
                isDaemon = true
                start()
            }

            val recvBuf = ByteArray(4096)
            while (running.get() && !udpSocket.isClosed && sshSession.isConnected) {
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

                // Forward DNS (port 53) via DNS-over-TCP inside SSH tunnel (or protected UDP fallback)
                if (dstPort == 53) {
                    val clientAddr = packet.address
                    val clientPort = packet.port
                    val headerPrefix = data.copyOfRange(0, headerEnd)
                    workerPool?.execute {
                        val dnsReply = resolveDnsOverSshTcp(sshSession, dstHost, dstPort, payload)
                            ?: resolveDnsProtectedUdp(dstHost, dstPort, payload)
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
            try {
                controlSocket.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun resolveDnsOverSshTcp(
        sshSession: Session,
        dnsHost: String,
        dnsPort: Int,
        queryPayload: ByteArray
    ): ByteArray? {
        if (!sshSession.isConnected) return null
        var channel: ChannelDirectTCPIP? = null
        return try {
            channel = (sshSession.openChannel("direct-tcpip") as ChannelDirectTCPIP).apply {
                setHost(dnsHost)
                setPort(dnsPort)
                setOrgIPAddress("127.0.0.1")
                setOrgPort(0)
            }
            val sshIn = channel.inputStream
            val sshOut = channel.outputStream
            channel.connect(6_000)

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

    private fun resolveDnsProtectedUdp(
        dnsHost: String,
        dnsPort: Int,
        queryPayload: ByteArray
    ): ByteArray? {
        return try {
            DatagramSocket().use { sock ->
                vpnService.protect(sock)
                sock.soTimeout = 4_000
                val addr = InetAddress.getByName(dnsHost)
                sock.send(DatagramPacket(queryPayload, queryPayload.size, addr, dnsPort))
                val buf = ByteArray(2048)
                val respPacket = DatagramPacket(buf, buf.size)
                sock.receive(respPacket)
                respPacket.data.copyOfRange(0, respPacket.length)
            }
        } catch (_: Throwable) {
            null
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
}
