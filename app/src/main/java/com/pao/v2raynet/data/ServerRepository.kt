package com.pao.v2raynet.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

enum class VpnProtocol(
    val jsonKey: String,
    val displayName: String,
    val shortBadge: String
) {
    VLESS("vless", "VLESS", "VLESS"),
    VMESS("vmess", "VMess", "VMess"),
    SHADOWSOCKS("shadowsocks", "Shadowsocks", "SS-AEAD"),
    WEBSOCKET("ws", "WebSocket (WS)", "WS-CDN"),
    SSH_WS("ssh_ws", "SSH WebSocket", "SSH-WS"),
    SLOWDNS("slowdns", "SlowDNS", "SlowDNS");

    companion object {
        fun fromJsonKey(key: String?): VpnProtocol {
            return entries.firstOrNull {
                it.jsonKey.equals(key?.trim(), ignoreCase = true)
            } ?: VLESS
        }
    }
}

data class RemoteServerItem(
    val id: String? = null,
    val name: String = "Unnamed Server",
    val countryCode: String = "th",
    val countryName: String? = null,
    val protocol: String = "vless",
    val host: String = "",
    val port: Int = 443,
    val uuid: String? = null,
    val password: String? = null,
    val sni: String? = null,
    val path: String? = null,
    val publicKey: String? = null,
    val dnsServer: String? = null,
    val nameserver: String? = null,
    val info: String = "Protected Config",
    val pingMs: Int = 45,
    val isProtected: Boolean = true
)

data class RemoteServerResponse(
    val version: String = "v1",
    val announcement: String = "V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ",
    @SerializedName("updatedAt")
    val updatedAt: String = "",
    val servers: List<RemoteServerItem> = emptyList()
)

data class ServerNode(
    val id: String,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val protocol: VpnProtocol,
    val host: String,
    val port: Int,
    val uuid: String? = null,
    val password: String? = null,
    val sni: String? = null,
    val path: String? = null,
    val publicKey: String? = null,
    val dnsServer: String? = null,
    val nameserver: String? = null,
    val subtitle: String,
    val pingMs: Int = 45,
    val isProtected: Boolean = true
)

data class CachedServerBundle(
    val version: String,
    val announcement: String,
    val servers: List<ServerNode>,
    val updatedAt: String
)

class ServerRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getServerUpdateUrl(): String {
        return prefs.getString(KEY_UPDATE_URL, DEFAULT_GITHUB_RAW_URL) ?: DEFAULT_GITHUB_RAW_URL
    }

    fun setServerUpdateUrl(url: String) {
        prefs.edit().putString(KEY_UPDATE_URL, url.trim()).apply()
    }

    fun loadCachedBundle(): CachedServerBundle {
        val rawJson = prefs.getString(KEY_CACHED_JSON, null)
        if (!rawJson.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawJson, RemoteServerResponse::class.java)
                if (parsed != null && parsed.servers.isNotEmpty()) {
                    return parsed.toBundle()
                }
            } catch (_: Exception) {
            }
        }
        return CachedServerBundle(
            version = "v1",
            announcement = DEFAULT_ANNOUNCEMENT,
            servers = builtInFallbackServers(),
            updatedAt = "Built-in"
        )
    }

    suspend fun fetchOnlineServers(customUrl: String? = null): Result<CachedServerBundle> =
        withContext(Dispatchers.IO) {
            val targetUrl = (customUrl ?: getServerUpdateUrl()).trim()
            if (targetUrl.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Update URL is empty"))
            }

            try {
                val request = Request.Builder()
                    .url(targetUrl)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("HTTP ${response.code}: ${response.message}")
                        )
                    }

                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Empty JSON response"))
                    }

                    val parsed = gson.fromJson(body, RemoteServerResponse::class.java)
                        ?: return@withContext Result.failure(IllegalStateException("Invalid JSON format"))

                    if (parsed.servers.isEmpty()) {
                        return@withContext Result.failure(IllegalStateException("Server list is empty"))
                    }

                    prefs.edit().putString(KEY_CACHED_JSON, body).apply()
                    Result.success(parsed.toBundle())
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun RemoteServerResponse.toBundle(): CachedServerBundle {
        val mapped = servers.mapIndexed { idx, item ->
            val proto = VpnProtocol.fromJsonKey(item.protocol)
            val code = item.countryCode.ifBlank { "th" }.lowercase()
            ServerNode(
                id = item.id ?: "${proto.jsonKey}-$code-$idx",
                name = item.name,
                countryCode = code,
                countryName = item.countryName ?: code.uppercase(),
                protocol = proto,
                host = item.host,
                port = item.port,
                uuid = item.uuid,
                password = item.password,
                sni = item.sni,
                path = item.path,
                publicKey = item.publicKey,
                dnsServer = item.dnsServer,
                nameserver = item.nameserver,
                subtitle = item.info,
                pingMs = item.pingMs,
                isProtected = item.isProtected
            )
        }
        return CachedServerBundle(
            version = version.ifBlank { "v1" },
            announcement = announcement.ifBlank { DEFAULT_ANNOUNCEMENT },
            servers = mapped,
            updatedAt = updatedAt
        )
    }

    companion object {
        private const val PREFS_NAME = "pao_v2ray_prefs"
        private const val KEY_CACHED_JSON = "cached_servers_json"
        private const val KEY_UPDATE_URL = "server_update_url"

        const val DEFAULT_GITHUB_RAW_URL =
            "https://raw.githubusercontent.com/YOUR_USERNAME/pao-vpn-servers/main/servers.json"
        const val DEFAULT_ANNOUNCEMENT =
            "V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ"

        fun builtInFallbackServers(): List<ServerNode> = listOf(
            ServerNode(
                id = "th-03",
                name = "TH Server 03",
                countryCode = "th",
                countryName = "Thailand",
                protocol = VpnProtocol.VLESS,
                host = "th03.paov2ray.net",
                port = 8080,
                uuid = "c8f92e41-4a12-4b88-9e77-21f48b9910a3",
                sni = "cdn.th-bypass.net",
                path = "/vless-ws",
                publicKey = "m4K8rP2vL9qX0wN7zT5cB3jF6hD1sA8eG4yU2iO9pW0",
                subtitle = "Port 80 Bypass • Protected Config",
                pingMs = 34
            ),
            ServerNode(
                id = "sg-01",
                name = "SG Gaming 01",
                countryCode = "sg",
                countryName = "Singapore",
                protocol = VpnProtocol.VMESS,
                host = "sg01.paov2ray.net",
                port = 443,
                uuid = "a13d7f09-83c2-49d0-b12e-9901c78e44b2",
                sni = "sg-edge.paov2ray.net",
                path = "/vmess-grpc",
                subtitle = "TLS + gRPC • Low Latency",
                pingMs = 28
            ),
            ServerNode(
                id = "jp-02",
                name = "JP Tokyo 02",
                countryCode = "jp",
                countryName = "Japan",
                protocol = VpnProtocol.SHADOWSOCKS,
                host = "jp02.paov2ray.net",
                port = 8388,
                password = "2022-blake3-aes-256-gcm:pAoV2RayTokyoSecretKey==",
                subtitle = "AEAD-2022-BLAKE3 • High Speed",
                pingMs = 62
            ),
            ServerNode(
                id = "th-07",
                name = "TH True/DTAC 07",
                countryCode = "th",
                countryName = "Thailand",
                protocol = VpnProtocol.WEBSOCKET,
                host = "ws-th07.paov2ray.net",
                port = 80,
                uuid = "f74c12a0-5b89-42f1-8d04-77a2b5c91019",
                sni = "m.trueid.net",
                path = "/ws-cdn-80",
                subtitle = "CDN WebSocket • Unlimited Data",
                pingMs = 41
            ),
            ServerNode(
                id = "sg-ssh",
                name = "SG SSH-WS VIP",
                countryCode = "sg",
                countryName = "Singapore",
                protocol = VpnProtocol.SSH_WS,
                host = "ssh-sg.paov2ray.net",
                port = 8880,
                password = "pao-ssh-vip:994120",
                sni = "sg-ws.paov2ray.net",
                path = "/ssh-ws",
                subtitle = "Dropbear + WebSocket Tunnel",
                pingMs = 39
            ),
            ServerNode(
                id = "id-dns",
                name = "ID Jakarta DNS",
                countryCode = "id",
                countryName = "Indonesia",
                protocol = VpnProtocol.SLOWDNS,
                host = "id-dns.paov2ray.net",
                port = 5300,
                password = "pao-slowdns-user",
                publicKey = "7f94b2d8a1c6e30f4a5588991234abcd5678ef90123456789abcdef012345678",
                dnsServer = "1.1.1.1:53",
                nameserver = "ns1.id.paov2ray.net",
                subtitle = "UDP 5300 • Fallback Tunnel",
                pingMs = 118
            )
        )
    }
}
