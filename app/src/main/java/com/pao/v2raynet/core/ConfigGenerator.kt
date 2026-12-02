package com.pao.v2raynet.core

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.pao.v2raynet.data.ServerNode
import com.pao.v2raynet.data.VpnProtocol

/**
 * Dynamically builds valid Xray-core v26 JSON configs consumed by libv2ray.aar (AndroidLibXrayLite).
 * Listens on local SOCKS5 127.0.0.1:10808, intercepts DNS (port 53) via dns-out -> tcp://1.1.1.1
 * over the proxy tunnel (preventing UDP DNS drops & bootstrap loops), and routes all TCP/UDP
 * traffic through VLESS, VMess, Shadowsocks, Trojan, WebSocket, or ZIVPN UDP (Hysteria2).
 */
object ConfigGenerator {

    const val LOCAL_SOCKS_HOST = "127.0.0.1"
    const val LOCAL_SOCKS_PORT = 10808
    const val LOCAL_SLOWDNS_PORT = 7000
    const val LOCAL_UDP_RELAY_PORT = 5353

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun generateXrayConfig(
        node: ServerNode,
        bypassLan: Boolean = true,
        muxEnabled: Boolean = false
    ): String {
        val root = JsonObject()

        root.add("log", JsonObject().apply {
            addProperty("loglevel", "warning")
        })

        // Internal Xray DNS client used by dns-out (device port 53 queries).
        // Prioritizing tcp://1.1.1.1 & tcp://8.8.8.8 ensures DNS resolves reliably
        // even on WebSocket/CDN nodes that do not forward raw UDP datagrams.
        root.add("dns", JsonObject().apply {
            addProperty("tag", "dns-module")
            addProperty("queryStrategy", "UseIPv4")
            add("servers", JsonArray().apply {
                add("tcp://1.1.1.1")
                add("tcp://8.8.8.8")
                add("1.1.1.1")
                add("localhost")
            })
        })

        // Local SOCKS5 inbound on 127.0.0.1:10808 fed by hev-socks5-tunnel.
        // Setting settings.ip = "127.0.0.1" guarantees valid SOCKS5 UDP ASSOCIATE replies.
        root.add("inbounds", JsonArray().apply {
            add(JsonObject().apply {
                addProperty("tag", "socks-in")
                addProperty("port", LOCAL_SOCKS_PORT)
                addProperty("listen", LOCAL_SOCKS_HOST)
                addProperty("protocol", "socks")
                add("sniffing", JsonObject().apply {
                    addProperty("enabled", true)
                    add("destOverride", JsonArray().apply {
                        add("http")
                        add("tls")
                        add("quic")
                    })
                    addProperty("routeOnly", false)
                })
                add("settings", JsonObject().apply {
                    addProperty("auth", "noauth")
                    addProperty("udp", true)
                    addProperty("ip", LOCAL_SOCKS_HOST)
                    addProperty("userLevel", 0)
                })
            })
        })

        root.add("outbounds", JsonArray().apply {
            add(buildProxyOutbound(node, muxEnabled))
            add(JsonObject().apply {
                addProperty("tag", "direct")
                addProperty("protocol", "freedom")
                add("settings", JsonObject().apply {
                    addProperty("domainStrategy", "UseIPv4")
                })
            })
            add(JsonObject().apply {
                addProperty("tag", "dns-out")
                addProperty("protocol", "dns")
            })
            add(JsonObject().apply {
                addProperty("tag", "block")
                addProperty("protocol", "blackhole")
            })
        })

        root.add("routing", JsonObject().apply {
            addProperty("domainStrategy", "AsIs")
            add("rules", JsonArray().apply {
                // 1. Intercept device DNS queries (port 53) entering socks-in -> dns-out
                add(JsonObject().apply {
                    addProperty("type", "field")
                    add("inboundTag", JsonArray().apply { add("socks-in") })
                    addProperty("port", "53")
                    addProperty("outboundTag", "dns-out")
                })

                // 2. Prevent DNS bootstrap deadlock if dns-module resolves the proxy host domain
                val cleanHost = node.host.trim()
                if (cleanHost.isNotBlank() && !isIpAddressLiteral(cleanHost)) {
                    add(JsonObject().apply {
                        addProperty("type", "field")
                        add("inboundTag", JsonArray().apply { add("dns-module") })
                        add("domain", JsonArray().apply { add("full:$cleanHost") })
                        addProperty("outboundTag", "direct")
                    })
                }

                // 3. Bypass local & private LAN subnets if enabled
                if (bypassLan) {
                    add(JsonObject().apply {
                        addProperty("type", "field")
                        add("ip", JsonArray().apply {
                            add("10.0.0.0/8")
                            add("172.16.0.0/12")
                            add("192.168.0.0/16")
                            add("127.0.0.0/8")
                            add("169.254.0.0/16")
                            add("224.0.0.0/4")
                            add("255.255.255.255/32")
                        })
                        addProperty("outboundTag", "direct")
                    })
                }

                // 4. Route all remaining socks-in TCP & UDP traffic explicitly through proxy outbound
                add(JsonObject().apply {
                    addProperty("type", "field")
                    add("inboundTag", JsonArray().apply { add("socks-in") })
                    addProperty("network", "tcp,udp")
                    addProperty("outboundTag", "proxy")
                })
            })
        })

        return gson.toJson(root)
    }

    private fun isIpAddressLiteral(host: String): Boolean {
        val ipv4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        return ipv4.matches(host) || host.contains(":")
    }

    private fun buildProxyOutbound(node: ServerNode, muxEnabled: Boolean): JsonObject {
        val outbound = JsonObject()
        outbound.addProperty("tag", "proxy")

        val safeUuid = node.uuid?.trim()?.takeIf { it.isNotBlank() }
            ?: "00000000-0000-0000-0000-000000000000"

        when (node.protocol) {
            VpnProtocol.VLESS, VpnProtocol.WEBSOCKET -> {
                val streamSettings = buildStreamSettings(node)
                val security = streamSettings.get("security")?.asString.orEmpty()
                val network = streamSettings.get("network")?.asString.orEmpty()

                outbound.addProperty("protocol", "vless")
                outbound.add("settings", JsonObject().apply {
                    addProperty("address", node.host.trim())
                    addProperty("port", node.port)
                    addProperty("id", safeUuid)
                    addProperty("encryption", "none")

                    val explicitFlow = node.flow?.trim()?.takeIf { it.isNotBlank() }
                    val resolvedFlow = explicitFlow ?: if (
                        security.equals("reality", ignoreCase = true) &&
                        network.equals("tcp", ignoreCase = true)
                    ) {
                        "xtls-rprx-vision"
                    } else {
                        null
                    }
                    if (!resolvedFlow.isNullOrBlank()) {
                        addProperty("flow", resolvedFlow)
                    }
                })
                outbound.add("streamSettings", streamSettings)
            }

            VpnProtocol.VMESS -> {
                outbound.addProperty("protocol", "vmess")
                outbound.add("settings", JsonObject().apply {
                    addProperty("address", node.host.trim())
                    addProperty("port", node.port)
                    addProperty("id", safeUuid)
                    addProperty("security", "auto")
                })
                outbound.add("streamSettings", buildStreamSettings(node))
            }

            VpnProtocol.SHADOWSOCKS -> {
                outbound.addProperty("protocol", "shadowsocks")
                val rawPass = node.password.orEmpty()
                val (method, secret) = if (rawPass.contains(":")) {
                    val parts = rawPass.split(":", limit = 2)
                    parts[0].trim().ifBlank { "aes-256-gcm" } to parts[1]
                } else {
                    "aes-256-gcm" to rawPass
                }
                outbound.add("settings", JsonObject().apply {
                    addProperty("address", node.host.trim())
                    addProperty("port", node.port)
                    addProperty("method", method)
                    addProperty("password", secret)
                })
                outbound.add("streamSettings", JsonObject().apply {
                    addProperty("network", "tcp")
                    addProperty("security", "none")
                })
            }

            VpnProtocol.TROJAN -> {
                outbound.addProperty("protocol", "trojan")
                outbound.add("settings", JsonObject().apply {
                    addProperty("address", node.host.trim())
                    addProperty("port", node.port)
                    addProperty("password", node.password?.takeIf { it.isNotBlank() } ?: safeUuid)
                })
                outbound.add("streamSettings", buildStreamSettings(node))
            }

            VpnProtocol.ZIVPN_UDP -> {
                outbound.addProperty("protocol", "hysteria")
                outbound.add("settings", JsonObject().apply {
                    addProperty("version", 2)
                    addProperty("address", node.host.trim())
                    addProperty("port", node.port)
                })
                outbound.add("streamSettings", JsonObject().apply {
                    addProperty("network", "hysteria")
                    add("hysteriaSettings", JsonObject().apply {
                        addProperty("version", 2)
                        val auth = node.password?.trim()?.takeIf { it.isNotBlank() }
                            ?: node.obfs?.trim().orEmpty()
                        if (auth.isNotBlank()) {
                            addProperty("auth", auth)
                        }
                    })
                    addProperty("security", "tls")
                    add("tlsSettings", JsonObject().apply {
                        addProperty(
                            "serverName",
                            node.sni?.trim()?.takeIf { it.isNotBlank() } ?: node.host.trim()
                        )
                        addProperty("allowInsecure", true)
                    })
                })
            }

            VpnProtocol.SSH_WS, VpnProtocol.SLOWDNS -> {
                outbound.addProperty("protocol", "freedom")
            }
        }

        if (muxEnabled && node.protocol != VpnProtocol.VLESS && node.protocol != VpnProtocol.ZIVPN_UDP) {
            outbound.add("mux", JsonObject().apply {
                addProperty("enabled", true)
                addProperty("concurrency", 8)
            })
        }

        return outbound
    }

    private fun buildStreamSettings(node: ServerNode): JsonObject {
        val stream = JsonObject()
        val hasPath = !node.path.isNullOrBlank()

        val rawNetwork = when (node.transport?.trim()?.lowercase()) {
            "raw", "tcp" -> "tcp"
            "ws", "websocket" -> "ws"
            "grpc" -> "grpc"
            "httpupgrade" -> "httpupgrade"
            "xhttp", "splithttp" -> "xhttp"
            else -> if (hasPath || node.protocol == VpnProtocol.WEBSOCKET) "ws" else "tcp"
        }

        val normalizedSecurity = when (node.security?.trim()?.lowercase()) {
            "reality" -> if (!node.publicKey.isNullOrBlank()) "reality" else "none"
            "tls" -> "tls"
            "none" -> "none"
            else -> when {
                !node.publicKey.isNullOrBlank() && node.port == 443 && !hasPath -> "reality"
                node.protocol == VpnProtocol.TROJAN -> "tls"
                node.port == 443 || node.port == 8443 -> "tls"
                else -> "none"
            }
        }

        if (normalizedSecurity == "reality") {
            val realityNetwork = if (rawNetwork in listOf("tcp", "grpc", "xhttp")) rawNetwork else "tcp"
            stream.addProperty("network", realityNetwork)
            stream.addProperty("security", "reality")
            stream.add("realitySettings", JsonObject().apply {
                addProperty("show", false)
                addProperty("fingerprint", node.fingerprint?.trim()?.ifBlank { "chrome" } ?: "chrome")
                addProperty(
                    "serverName",
                    node.sni?.trim()?.takeIf { it.isNotBlank() } ?: node.host.trim()
                )
                addProperty("publicKey", node.publicKey.orEmpty().trim())
                addProperty("shortId", node.shortId.orEmpty().trim())
            })
            if (realityNetwork == "grpc") {
                stream.add("grpcSettings", JsonObject().apply {
                    addProperty("serviceName", node.path?.trim()?.trimStart('/')?.ifBlank { "grpc" } ?: "grpc")
                })
            }
            return stream
        }

        stream.addProperty("network", rawNetwork)

        if (normalizedSecurity == "tls") {
            stream.addProperty("security", "tls")
            stream.add("tlsSettings", JsonObject().apply {
                val sniHost = node.sni?.trim()?.takeIf { it.isNotBlank() }
                    ?: node.wsHost?.trim()?.takeIf { it.isNotBlank() }
                    ?: node.host.trim()
                addProperty("serverName", sniHost)
                addProperty("allowInsecure", node.allowInsecure)
                val fp = node.fingerprint?.trim()?.takeIf { it.isNotBlank() }
                if (fp != null) {
                    addProperty("fingerprint", fp)
                }
                add("alpn", JsonArray().apply {
                    when (rawNetwork) {
                        "ws", "httpupgrade" -> add("http/1.1")
                        "grpc" -> add("h2")
                        else -> {
                            add("h2")
                            add("http/1.1")
                        }
                    }
                })
            })
        } else {
            stream.addProperty("security", "none")
        }

        val headerHost = node.wsHost?.trim()?.takeIf { it.isNotBlank() }
            ?: node.sni?.trim()?.takeIf { it.isNotBlank() }

        when (rawNetwork) {
            "ws" -> {
                stream.add("wsSettings", JsonObject().apply {
                    addProperty("path", node.path?.trim()?.ifBlank { "/" } ?: "/")
                    if (!headerHost.isNullOrBlank()) {
                        add("headers", JsonObject().apply {
                            addProperty("Host", headerHost)
                        })
                    }
                })
            }

            "grpc" -> {
                stream.add("grpcSettings", JsonObject().apply {
                    addProperty("serviceName", node.path?.trim()?.trimStart('/')?.ifBlank { "grpc" } ?: "grpc")
                    if (!headerHost.isNullOrBlank()) {
                        addProperty("authority", headerHost)
                    }
                })
            }

            "httpupgrade" -> {
                stream.add("httpupgradeSettings", JsonObject().apply {
                    addProperty("path", node.path?.trim()?.ifBlank { "/" } ?: "/")
                    if (!headerHost.isNullOrBlank()) {
                        addProperty("host", headerHost)
                    }
                })
            }

            "xhttp" -> {
                stream.add("xhttpSettings", JsonObject().apply {
                    addProperty("path", node.path?.trim()?.ifBlank { "/" } ?: "/")
                    if (!headerHost.isNullOrBlank()) {
                        addProperty("host", headerHost)
                    }
                })
            }
        }

        return stream
    }
}
