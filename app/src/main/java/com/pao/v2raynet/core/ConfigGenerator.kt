package com.pao.v2raynet.core

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.pao.v2raynet.data.ServerNode
import com.pao.v2raynet.data.VpnProtocol

/**
 * Dynamically builds valid Xray-core JSON configs consumed by libv2ray.aar (AndroidLibXrayLite).
 * Listens on local SOCKS5 127.0.0.1:10808 and routes outbound through VLESS, VMess, Shadowsocks, or WS.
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

        root.add("dns", JsonObject().apply {
            add("servers", JsonArray().apply {
                add("1.1.1.1")
                add("8.8.8.8")
            })
        })

        // Local SOCKS5 inbound on 127.0.0.1:10808 fed by hev-socks5-tunnel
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
                })
                add("settings", JsonObject().apply {
                    addProperty("auth", "noauth")
                    addProperty("udp", true)
                })
            })
        })

        root.add("outbounds", JsonArray().apply {
            add(buildProxyOutbound(node, muxEnabled))
            add(JsonObject().apply {
                addProperty("tag", "direct")
                addProperty("protocol", "freedom")
            })
            add(JsonObject().apply {
                addProperty("tag", "block")
                addProperty("protocol", "blackhole")
            })
        })

        root.add("routing", JsonObject().apply {
            addProperty("domainStrategy", "AsIs")
            add("rules", JsonArray().apply {
                if (bypassLan) {
                    add(JsonObject().apply {
                        addProperty("type", "field")
                        add("ip", JsonArray().apply {
                            add("10.0.0.0/8")
                            add("172.16.0.0/12")
                            add("192.168.0.0/16")
                            add("127.0.0.0/8")
                        })
                        addProperty("outboundTag", "direct")
                    })
                }
            })
        })

        return gson.toJson(root)
    }

    private fun buildProxyOutbound(node: ServerNode, muxEnabled: Boolean): JsonObject {
        val outbound = JsonObject()
        outbound.addProperty("tag", "proxy")

        when (node.protocol) {
            VpnProtocol.VLESS, VpnProtocol.WEBSOCKET -> {
                outbound.addProperty("protocol", "vless")
                outbound.add("settings", JsonObject().apply {
                    add("vnext", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", node.host)
                            addProperty("port", node.port)
                            add("users", JsonArray().apply {
                                add(JsonObject().apply {
                                    addProperty("id", node.uuid ?: "00000000-0000-0000-0000-000000000000")
                                    addProperty("encryption", "none")
                                    if (node.port == 443 && !node.publicKey.isNullOrBlank() && node.path.isNullOrBlank()) {
                                        addProperty("flow", "xtls-rprx-vision")
                                    }
                                })
                            })
                        })
                    })
                })
                outbound.add("streamSettings", buildStreamSettings(node))
            }

            VpnProtocol.VMESS -> {
                outbound.addProperty("protocol", "vmess")
                outbound.add("settings", JsonObject().apply {
                    add("vnext", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", node.host)
                            addProperty("port", node.port)
                            add("users", JsonArray().apply {
                                add(JsonObject().apply {
                                    addProperty("id", node.uuid ?: "00000000-0000-0000-0000-000000000000")
                                    addProperty("alterId", 0)
                                    addProperty("security", "auto")
                                })
                            })
                        })
                    })
                })
                outbound.add("streamSettings", buildStreamSettings(node))
            }

            VpnProtocol.SHADOWSOCKS -> {
                outbound.addProperty("protocol", "shadowsocks")
                val rawPass = node.password.orEmpty()
                val (method, secret) = if (rawPass.contains(":")) {
                    val parts = rawPass.split(":", limit = 2)
                    parts[0] to parts[1]
                } else {
                    "aes-256-gcm" to rawPass
                }
                outbound.add("settings", JsonObject().apply {
                    add("servers", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", node.host)
                            addProperty("port", node.port)
                            addProperty("method", method)
                            addProperty("password", secret)
                        })
                    })
                })
                outbound.add("streamSettings", JsonObject().apply {
                    addProperty("network", "tcp")
                })
            }

            VpnProtocol.TROJAN -> {
                outbound.addProperty("protocol", "trojan")
                outbound.add("settings", JsonObject().apply {
                    add("servers", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("address", node.host)
                            addProperty("port", node.port)
                            addProperty("password", node.password ?: node.uuid.orEmpty())
                        })
                    })
                })
                outbound.add("streamSettings", buildStreamSettings(node))
            }

            VpnProtocol.SSH_WS, VpnProtocol.SLOWDNS -> {
                outbound.addProperty("protocol", "freedom")
            }
        }

        if (muxEnabled && node.protocol != VpnProtocol.VLESS) {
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
        val isReality = node.security.equals("reality", ignoreCase = true) ||
            (!node.publicKey.isNullOrBlank() && node.port == 443 && !hasPath && node.security.isNullOrBlank())
        val useTls = when (node.security?.lowercase()) {
            "tls" -> true
            "none" -> false
            else -> node.port == 443 || node.port == 8443 || node.protocol == VpnProtocol.TROJAN
        }

        if (isReality) {
            stream.addProperty("network", "tcp")
            stream.addProperty("security", "reality")
            stream.add("realitySettings", JsonObject().apply {
                addProperty("show", false)
                addProperty("fingerprint", "chrome")
                addProperty("serverName", node.sni ?: node.host)
                addProperty("publicKey", node.publicKey)
                addProperty("shortId", "")
            })
        } else {
            val network = node.transport?.lowercase()?.takeIf { it in listOf("tcp", "ws", "grpc") }
                ?: if (hasPath || node.protocol == VpnProtocol.WEBSOCKET) "ws" else "tcp"
            stream.addProperty("network", network)

            if (useTls) {
                stream.addProperty("security", "tls")
                stream.add("tlsSettings", JsonObject().apply {
                    addProperty("serverName", node.sni ?: node.host)
                    addProperty("allowInsecure", false)
                    add("alpn", JsonArray().apply {
                        add("h2")
                        add("http/1.1")
                    })
                })
            } else {
                stream.addProperty("security", "none")
            }

            if (network == "ws") {
                stream.add("wsSettings", JsonObject().apply {
                    addProperty("path", node.path ?: "/")
                    add("headers", JsonObject().apply {
                        addProperty("Host", node.sni ?: node.host)
                    })
                })
            } else if (network == "grpc") {
                stream.add("grpcSettings", JsonObject().apply {
                    addProperty("serviceName", node.path?.trimStart('/') ?: "grpc")
                })
            }
        }

        return stream
    }
}
