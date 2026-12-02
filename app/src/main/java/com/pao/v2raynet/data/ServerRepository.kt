package com.pao.v2raynet.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLDecoder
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
    SLOWDNS("slowdns", "SlowDNS", "SlowDNS"),
    TROJAN("trojan", "Trojan", "Trojan");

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
    val customPayload: String? = null,
    val transport: String? = null,
    val security: String? = null,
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
    val customPayload: String? = null,
    val transport: String? = null,
    val security: String? = null,
    val subtitle: String,
    val pingMs: Int = 45,
    val isProtected: Boolean = true,
    val isCustom: Boolean = false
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
        val saved = prefs.getString(KEY_UPDATE_URL, null)
        return if (saved.isNullOrBlank()) DEFAULT_GITHUB_RAW_URL else saved
    }

    fun setServerUpdateUrl(url: String) {
        val clean = url.trim().ifBlank { DEFAULT_GITHUB_RAW_URL }
        prefs.edit().putString(KEY_UPDATE_URL, clean).apply()
    }

    fun getSelectedServerId(): String? = prefs.getString(KEY_SELECTED_SERVER_ID, null)

    fun setSelectedServerId(serverId: String) {
        prefs.edit().putString(KEY_SELECTED_SERVER_ID, serverId).apply()
    }

    fun getCustomServers(): List<ServerNode> {
        val raw = prefs.getString(KEY_CUSTOM_SERVERS_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ServerNode>>() {}.type
            val list: List<ServerNode>? = gson.fromJson(raw, type)
            list?.map { it.copy(isCustom = true) }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCustomServers(customList: List<ServerNode>) {
        val normalized = customList.map { it.copy(isCustom = true) }
        prefs.edit().putString(KEY_CUSTOM_SERVERS_JSON, gson.toJson(normalized)).apply()
    }

    fun saveCustomServer(node: ServerNode): List<ServerNode> {
        val existing = getCustomServers().toMutableList()
        val entry = node.copy(isCustom = true, isProtected = false)
        val idx = existing.indexOfFirst { it.id == entry.id }
        if (idx >= 0) {
            existing[idx] = entry
        } else {
            existing.add(0, entry)
        }
        persistCustomServers(existing)
        return existing
    }

    fun deleteCustomServer(serverId: String): List<ServerNode> {
        val updated = getCustomServers().filterNot { it.id == serverId }
        persistCustomServers(updated)
        return updated
    }

    fun getRemoteServersOnly(): List<ServerNode> {
        val rawJson = prefs.getString(KEY_CACHED_JSON, null)
        if (!rawJson.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawJson, RemoteServerResponse::class.java)
                if (parsed != null && parsed.servers.isNotEmpty()) {
                    return parsed.toBundle().servers
                }
            } catch (_: Exception) {
            }
        }
        return builtInFallbackServers()
    }

    fun getMergedServers(remoteServers: List<ServerNode> = getRemoteServersOnly()): List<ServerNode> {
        return getCustomServers() + remoteServers
    }

    fun loadCachedBundle(): CachedServerBundle {
        val customServers = getCustomServers()
        val rawJson = prefs.getString(KEY_CACHED_JSON, null)
        if (!rawJson.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawJson, RemoteServerResponse::class.java)
                if (parsed != null && parsed.servers.isNotEmpty()) {
                    val remoteBundle = parsed.toBundle()
                    return remoteBundle.copy(servers = customServers + remoteBundle.servers)
                }
            } catch (_: Exception) {
            }
        }
        return CachedServerBundle(
            version = "v1",
            announcement = DEFAULT_ANNOUNCEMENT,
            servers = customServers + builtInFallbackServers(),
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
                    val remoteBundle = parsed.toBundle()
                    Result.success(
                        remoteBundle.copy(servers = getCustomServers() + remoteBundle.servers)
                    )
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
                customPayload = item.customPayload,
                transport = item.transport,
                security = item.security,
                subtitle = item.info,
                pingMs = item.pingMs,
                isProtected = item.isProtected,
                isCustom = false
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
        private const val KEY_CUSTOM_SERVERS_JSON = "custom_servers_json"
        private const val KEY_UPDATE_URL = "server_update_url"
        private const val KEY_SELECTED_SERVER_ID = "selected_server_id"

        const val DEFAULT_GITHUB_RAW_URL =
            "https://raw.githubusercontent.com/PAOVPN/PAO-V2ray/main/servers.json"
        const val DEFAULT_ANNOUNCEMENT =
            "V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ"

        fun parseShareUri(rawInput: String): Result<ServerNode> {
            val raw = rawInput.trim()
            if (raw.isBlank()) {
                return Result.failure(IllegalArgumentException("Clipboard / URI is empty"))
            }

            return try {
                when {
                    raw.startsWith("vless://", ignoreCase = true) -> parseVlessUri(raw)
                    raw.startsWith("vmess://", ignoreCase = true) -> parseVmessUri(raw)
                    raw.startsWith("ss://", ignoreCase = true) -> parseShadowsocksUri(raw)
                    raw.startsWith("trojan://", ignoreCase = true) -> parseTrojanUri(raw)
                    else -> Result.failure(
                        IllegalArgumentException("Unsupported URI scheme. Use vless://, vmess://, ss://, or trojan://")
                    )
                }
            } catch (e: Exception) {
                Result.failure(
                    IllegalArgumentException(e.localizedMessage ?: "Failed to parse configuration URI")
                )
            }
        }

        private fun parseVlessUri(raw: String): Result<ServerNode> {
            val uri = URI(raw)
            val host = uri.host ?: throw IllegalArgumentException("Missing host in vless:// URI")
            val port = if (uri.port > 0) uri.port else 443
            val uuid = uri.userInfo?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing UUID in vless:// URI")
            val params = parseQueryParams(uri.rawQuery)
            val remark = decodeFragment(uri.rawFragment) ?: "VLESS $host"
            val network = params["type"]?.lowercase() ?: "tcp"
            val security = params["security"]?.lowercase() ?: if (port == 443 || port == 8443) "tls" else "none"
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: params["host"]?.takeIf { it.isNotBlank() }
            val path = params["path"]?.takeIf { it.isNotBlank() } ?: params["serviceName"]?.takeIf { it.isNotBlank() }
            val pubKey = params["pbk"]?.takeIf { it.isNotBlank() }
            val country = inferCountryCode(remark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = remark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = if (network == "ws" && security == "none") VpnProtocol.WEBSOCKET else VpnProtocol.VLESS,
                    host = host,
                    port = port,
                    uuid = uuid,
                    sni = sni,
                    path = path,
                    publicKey = pubKey,
                    transport = network,
                    security = security,
                    subtitle = "Custom Import • ${network.uppercase()} / ${security.uppercase()}",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseVmessUri(raw: String): Result<ServerNode> {
            val encoded = raw.substringAfter("://").trim()
            val decodedJson = decodeBase64Flexible(encoded)
            val obj = JsonParser.parseString(decodedJson).asJsonObject

            val host = obj.get("add")?.asString?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing 'add' host in vmess:// JSON")
            val port = obj.get("port")?.asString?.toIntOrNull()
                ?: obj.get("port")?.asInt
                ?: 443
            val uuid = obj.get("id")?.asString?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing 'id' UUID in vmess:// JSON")
            val remark = obj.get("ps")?.asString?.takeIf { it.isNotBlank() } ?: "VMess $host"
            val network = obj.get("net")?.asString?.lowercase()?.ifBlank { "tcp" } ?: "tcp"
            val tlsFlag = obj.get("tls")?.asString?.lowercase().orEmpty()
            val security = if (tlsFlag == "tls" || tlsFlag == "1") "tls" else "none"
            val sni = obj.get("sni")?.asString?.takeIf { it.isNotBlank() }
                ?: obj.get("host")?.asString?.takeIf { it.isNotBlank() }
            val path = obj.get("path")?.asString?.takeIf { it.isNotBlank() }
            val country = inferCountryCode(remark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = remark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.VMESS,
                    host = host,
                    port = port,
                    uuid = uuid,
                    sni = sni,
                    path = path,
                    transport = network,
                    security = security,
                    subtitle = "Custom VMess • ${network.uppercase()} / ${security.uppercase()}",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseShadowsocksUri(raw: String): Result<ServerNode> {
            val withoutScheme = raw.substringAfter("://")
            val fragmentSplit = withoutScheme.split("#", limit = 2)
            val remark = fragmentSplit.getOrNull(1)?.let { urlDecode(it) }?.takeIf { it.isNotBlank() }
            val mainPart = fragmentSplit[0].substringBefore("?")

            val (methodAndPass, hostPort) = if (mainPart.contains("@")) {
                val atParts = mainPart.split("@", limit = 2)
                val credRaw = if (atParts[0].contains(":")) {
                    atParts[0]
                } else {
                    decodeBase64Flexible(atParts[0])
                }
                credRaw to atParts[1]
            } else {
                val decoded = decodeBase64Flexible(mainPart)
                val atParts = decoded.split("@", limit = 2)
                if (atParts.size != 2) {
                    throw IllegalArgumentException("Invalid ss:// URI format")
                }
                atParts[0] to atParts[1]
            }

            val lastColon = hostPort.lastIndexOf(':')
            if (lastColon <= 0) throw IllegalArgumentException("Missing port in ss:// URI")
            val host = hostPort.substring(0, lastColon).trim('[', ']')
            val port = hostPort.substring(lastColon + 1).toIntOrNull()
                ?: throw IllegalArgumentException("Invalid port in ss:// URI")
            val finalRemark = remark ?: "SS $host"
            val country = inferCountryCode(finalRemark, host)
            val method = methodAndPass.substringBefore(":", "aes-256-gcm")

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = finalRemark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.SHADOWSOCKS,
                    host = host,
                    port = port,
                    password = methodAndPass,
                    subtitle = "Custom Shadowsocks • $method",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseTrojanUri(raw: String): Result<ServerNode> {
            val uri = URI(raw)
            val host = uri.host ?: throw IllegalArgumentException("Missing host in trojan:// URI")
            val port = if (uri.port > 0) uri.port else 443
            val password = uri.userInfo?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing password in trojan:// URI")
            val params = parseQueryParams(uri.rawQuery)
            val remark = decodeFragment(uri.rawFragment) ?: "Trojan $host"
            val network = params["type"]?.lowercase() ?: "tcp"
            val security = params["security"]?.lowercase() ?: "tls"
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: params["host"]?.takeIf { it.isNotBlank() }
            val path = params["path"]?.takeIf { it.isNotBlank() }
            val country = inferCountryCode(remark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = remark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.TROJAN,
                    host = host,
                    port = port,
                    password = password,
                    sni = sni,
                    path = path,
                    transport = network,
                    security = security,
                    subtitle = "Custom Trojan • ${network.uppercase()} / ${security.uppercase()}",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseQueryParams(rawQuery: String?): Map<String, String> {
            if (rawQuery.isNullOrBlank()) return emptyMap()
            return rawQuery.split("&")
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) null
                    else urlDecode(pair.substring(0, idx)) to urlDecode(pair.substring(idx + 1))
                }
                .toMap()
        }

        private fun decodeFragment(rawFragment: String?): String? {
            if (rawFragment.isNullOrBlank()) return null
            return urlDecode(rawFragment).trim().takeIf { it.isNotBlank() }
        }

        private fun urlDecode(value: String): String {
            return try {
                URLDecoder.decode(value, "UTF-8")
            } catch (_: Exception) {
                value
            }
        }

        private fun decodeBase64Flexible(input: String): String {
            val clean = input.trim().replace("-", "+").replace("_", "/")
            val padded = when (clean.length % 4) {
                2 -> "$clean=="
                3 -> "$clean="
                else -> clean
            }
            return String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
        }

        private fun inferCountryCode(name: String, host: String): String {
            val combined = "$name $host".lowercase()
            return when {
                combined.contains("sg") || combined.contains("singapore") -> "sg"
                combined.contains("th") || combined.contains("thailand") || combined.contains("bkk") -> "th"
                combined.contains("jp") || combined.contains("japan") || combined.contains("tokyo") -> "jp"
                combined.contains("id") || combined.contains("indonesia") || combined.contains("jakarta") -> "id"
                combined.contains("us") || combined.contains("usa") || combined.contains("america") -> "us"
                combined.contains("kr") || combined.contains("korea") || combined.contains("seoul") -> "kr"
                combined.contains("uk") || combined.contains("gb") || combined.contains("london") -> "gb"
                combined.contains("de") || combined.contains("germany") || combined.contains("frankfurt") -> "de"
                combined.contains("hk") || combined.contains("hongkong") -> "hk"
                combined.contains("tw") || combined.contains("taiwan") -> "tw"
                combined.contains("my") || combined.contains("malaysia") -> "my"
                combined.contains("vn") || combined.contains("vietnam") -> "vn"
                else -> "sg"
            }
        }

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
