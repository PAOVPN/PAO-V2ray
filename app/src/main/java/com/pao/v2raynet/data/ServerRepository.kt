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
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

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
    ZIVPN_UDP("zivpn", "ZIVPN UDP", "ZIVPN"),
    TROJAN("trojan", "Trojan", "Trojan");

    companion object {
        fun fromJsonKey(key: String?): VpnProtocol {
            val normalized = key?.trim()?.lowercase()
            return when (normalized) {
                "ss" -> SHADOWSOCKS
                "ssh", "ssh_ws", "sshws" -> SSH_WS
                "dnstt", "slowdns" -> SLOWDNS
                "zivpn", "zivpn_udp", "hysteria", "hysteria2", "udp" -> ZIVPN_UDP
                else -> entries.firstOrNull { it.jsonKey.equals(normalized, ignoreCase = true) } ?: VLESS
            }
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
    val wsHost: String? = null,
    val path: String? = null,
    val publicKey: String? = null,
    val dnsServer: String? = null,
    val nameserver: String? = null,
    val customPayload: String? = null,
    val httpProxy: String? = null,
    val obfs: String? = null,
    val transport: String? = null,
    val security: String? = null,
    val flow: String? = null,
    val fingerprint: String? = null,
    val shortId: String? = null,
    val allowInsecure: Boolean = false,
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
    val wsHost: String? = null,
    val path: String? = null,
    val publicKey: String? = null,
    val dnsServer: String? = null,
    val nameserver: String? = null,
    val customPayload: String? = null,
    val httpProxy: String? = null,
    val obfs: String? = null,
    val transport: String? = null,
    val security: String? = null,
    val flow: String? = null,
    val fingerprint: String? = null,
    val shortId: String? = null,
    val allowInsecure: Boolean = false,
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
        val entry = node.copy(isCustom = true)
        val idx = existing.indexOfFirst { it.id == entry.id }
        if (idx >= 0) {
            existing[idx] = entry
        } else {
            existing.add(0, entry)
        }
        persistCustomServers(existing)
        return existing
    }

    fun saveCustomServersBatch(nodes: List<ServerNode>): List<ServerNode> {
        var existing = getCustomServers()
        nodes.reversed().forEach { node ->
            existing = saveCustomServer(node)
        }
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
            item.toServerNode(
                fallbackId = "${VpnProtocol.fromJsonKey(item.protocol).jsonKey}-${item.countryCode.ifBlank { "th" }.lowercase()}-$idx",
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
        private const val PAOLOCK_PREFIX = "paolock://"
        private const val LOCK_SECRET_SEED = "PAO-V2RAY-NET-LOCK-V1-2026"

        const val DEFAULT_GITHUB_RAW_URL =
            "https://raw.githubusercontent.com/PAOVPN/PAO-V2ray/main/servers.json"
        const val DEFAULT_ANNOUNCEMENT =
            "V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ"

        private val staticGson = Gson()

        private fun RemoteServerItem.toServerNode(fallbackId: String, isCustom: Boolean): ServerNode {
            val proto = VpnProtocol.fromJsonKey(protocol)
            val code = countryCode.ifBlank { inferCountryCode(name, host) }.lowercase()
            return ServerNode(
                id = id?.takeIf { it.isNotBlank() } ?: fallbackId,
                name = name.ifBlank { "${proto.shortBadge} $host" },
                countryCode = code,
                countryName = countryName?.takeIf { it.isNotBlank() } ?: code.uppercase(),
                protocol = proto,
                host = host,
                port = port,
                uuid = uuid,
                password = password,
                sni = sni,
                wsHost = wsHost,
                path = path,
                publicKey = publicKey,
                dnsServer = dnsServer,
                nameserver = nameserver,
                customPayload = customPayload,
                httpProxy = httpProxy,
                obfs = obfs,
                transport = transport,
                security = security,
                flow = flow,
                fingerprint = fingerprint,
                shortId = shortId,
                allowInsecure = allowInsecure,
                subtitle = info.ifBlank { "${proto.displayName} • :$port" },
                pingMs = pingMs,
                isProtected = isProtected,
                isCustom = isCustom
            )
        }

        private fun lockKeySpec(): SecretKeySpec {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(LOCK_SECRET_SEED.toByteArray(Charsets.UTF_8))
            return SecretKeySpec(digest, "AES")
        }

        fun exportLockedConfig(node: ServerNode): String {
            val payload = staticGson.toJson(
                node.copy(isProtected = true, isCustom = true)
            )
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, lockKeySpec(), GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            val encoded = Base64.encodeToString(
                combined,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            return "$PAOLOCK_PREFIX$encoded"
        }

        private fun decodeLockedConfig(raw: String): Result<ServerNode> {
            return try {
                val clean = raw.trim().removePrefix(PAOLOCK_PREFIX)
                    .removePrefix("PAOLOCK://")
                    .trim()
                val rawBytes = decodeBase64BytesFlexible(clean)
                if (rawBytes.size <= 12) {
                    return Result.failure(IllegalArgumentException("Corrupted paolock:// payload"))
                }
                val iv = rawBytes.copyOfRange(0, 12)
                val ciphertext = rawBytes.copyOfRange(12, rawBytes.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, lockKeySpec(), GCMParameterSpec(128, iv))
                val decryptedJson = String(cipher.doFinal(ciphertext), Charsets.UTF_8)
                val parsed = staticGson.fromJson(decryptedJson, ServerNode::class.java)
                    ?: return Result.failure(IllegalArgumentException("Invalid decrypted server JSON"))
                Result.success(
                    parsed.copy(
                        id = "custom-${System.currentTimeMillis()}",
                        isProtected = true,
                        isCustom = true
                    )
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalArgumentException("Failed to decrypt paolock:// config: ${e.localizedMessage ?: "Invalid key"}")
                )
            }
        }

        fun importConfigText(rawContent: String): Result<List<ServerNode>> {
            val trimmed = rawContent.trim()
            if (trimmed.isBlank()) {
                return Result.failure(IllegalArgumentException("Configuration input or file is empty"))
            }

            // 1. JSON file (.pao / .vip / servers.json)
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                try {
                    val element = JsonParser.parseString(trimmed)
                    val imported = mutableListOf<ServerNode>()
                    if (element.isJsonObject) {
                        val obj = element.asJsonObject
                        if (obj.has("servers") && obj.get("servers").isJsonArray) {
                            val resp = staticGson.fromJson(obj, RemoteServerResponse::class.java)
                            resp?.servers?.forEachIndexed { idx, item ->
                                imported.add(
                                    item.toServerNode(
                                        fallbackId = "custom-${System.currentTimeMillis()}-$idx",
                                        isCustom = true
                                    )
                                )
                            }
                        } else if (obj.has("host") && obj.has("protocol")) {
                            val node = staticGson.fromJson(obj, ServerNode::class.java)
                            if (node != null && node.host.isNotBlank()) {
                                imported.add(
                                    node.copy(
                                        id = "custom-${System.currentTimeMillis()}",
                                        isCustom = true
                                    )
                                )
                            } else {
                                val item = staticGson.fromJson(obj, RemoteServerItem::class.java)
                                if (item != null && item.host.isNotBlank()) {
                                    imported.add(
                                        item.toServerNode("custom-${System.currentTimeMillis()}", isCustom = true)
                                    )
                                }
                            }
                        }
                    } else if (element.isJsonArray) {
                        val type = object : TypeToken<List<RemoteServerItem>>() {}.type
                        val list: List<RemoteServerItem>? = staticGson.fromJson(element, type)
                        list?.forEachIndexed { idx, item ->
                            if (item.host.isNotBlank()) {
                                imported.add(
                                    item.toServerNode(
                                        fallbackId = "custom-${System.currentTimeMillis()}-$idx",
                                        isCustom = true
                                    )
                                )
                            }
                        }
                    }
                    if (imported.isNotEmpty()) {
                        return Result.success(imported)
                    }
                } catch (_: Exception) {
                }
            }

            // 2. Multi-line or single-line URI list (.txt / clipboard)
            val lines = trimmed.lines()
                .map { it.trim() }
                .filter { line ->
                    line.isNotBlank() && !line.startsWith("#") && !line.startsWith("//")
                }

            val parsedNodes = mutableListOf<ServerNode>()
            var lastError: Throwable? = null
            lines.forEachIndexed { idx, line ->
                parseShareUri(line)
                    .onSuccess { node ->
                        parsedNodes.add(node.copy(id = "custom-${System.currentTimeMillis()}-$idx"))
                    }
                    .onFailure { err -> lastError = err }
            }

            if (parsedNodes.isNotEmpty()) {
                return Result.success(parsedNodes)
            }

            return Result.failure(
                lastError ?: IllegalArgumentException("No valid vless://, vmess://, ss://, trojan://, ssh://, zivpn://, or paolock:// config found")
            )
        }

        fun parseShareUri(rawInput: String): Result<ServerNode> {
            val raw = rawInput.trim()
            if (raw.isBlank()) {
                return Result.failure(IllegalArgumentException("Clipboard / URI is empty"))
            }

            return try {
                when {
                    raw.startsWith(PAOLOCK_PREFIX, ignoreCase = true) -> decodeLockedConfig(raw)
                    raw.startsWith("vless://", ignoreCase = true) -> parseVlessUri(raw)
                    raw.startsWith("vmess://", ignoreCase = true) -> parseVmessUri(raw)
                    raw.startsWith("ss://", ignoreCase = true) -> parseShadowsocksUri(raw)
                    raw.startsWith("trojan://", ignoreCase = true) -> parseTrojanUri(raw)
                    raw.startsWith("ssh://", ignoreCase = true) -> parseSshUri(raw)
                    raw.startsWith("zivpn://", ignoreCase = true) -> parseZivpnUri(raw)
                    else -> Result.failure(
                        IllegalArgumentException(
                            "Unsupported scheme. Use vless://, vmess://, ss://, trojan://, ssh://, zivpn://, or paolock://"
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(
                    IllegalArgumentException(e.localizedMessage ?: "Failed to parse configuration URI")
                )
            }
        }

        private data class ParsedUriParts(
            val userInfo: String,
            val host: String,
            val port: Int?,
            val params: Map<String, String>,
            val fragment: String?
        )

        private fun splitUriParts(raw: String, defaultPort: Int): ParsedUriParts {
            val afterScheme = raw.substringAfter("://")
            val fragIdx = afterScheme.indexOf('#')
            val beforeFrag = if (fragIdx >= 0) afterScheme.substring(0, fragIdx) else afterScheme
            val fragment = if (fragIdx >= 0) decodeFragment(afterScheme.substring(fragIdx + 1)) else null

            val queryIdx = beforeFrag.indexOf('?')
            val authority = if (queryIdx >= 0) beforeFrag.substring(0, queryIdx) else beforeFrag
            val rawQuery = if (queryIdx >= 0) beforeFrag.substring(queryIdx + 1) else null
            val params = parseQueryParams(rawQuery)

            val atIdx = authority.lastIndexOf('@')
            val userInfo = if (atIdx >= 0) urlDecode(authority.substring(0, atIdx)) else ""
            val hostPortRaw = (if (atIdx >= 0) authority.substring(atIdx + 1) else authority).substringBefore("/")

            val (host, port) = if (hostPortRaw.startsWith("[")) {
                val closeBracket = hostPortRaw.indexOf(']')
                if (closeBracket <= 0) throw IllegalArgumentException("Invalid IPv6 host in URI")
                val h = hostPortRaw.substring(1, closeBracket)
                val portStr = hostPortRaw.substring(closeBracket + 1).removePrefix(":")
                h to portStr.toIntOrNull()
            } else {
                val colonIdx = hostPortRaw.lastIndexOf(':')
                if (colonIdx > 0) {
                    hostPortRaw.substring(0, colonIdx) to hostPortRaw.substring(colonIdx + 1).toIntOrNull()
                } else {
                    hostPortRaw to defaultPort
                }
            }

            return ParsedUriParts(
                userInfo = userInfo,
                host = host.trim(),
                port = port,
                params = params,
                fragment = fragment
            )
        }

        private fun parseVlessUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 443)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in vless:// URI")
            val port = parts.port ?: 443
            val uuid = parts.userInfo.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing UUID in vless:// URI")
            val params = parts.params
            val remark = parts.fragment ?: "VLESS $host"
            val network = params["type"]?.lowercase()?.ifBlank { "tcp" } ?: "tcp"
            val security = params["security"]?.lowercase()?.ifBlank { null }
                ?: if (!params["pbk"].isNullOrBlank()) "reality"
                else if (port == 443 || port == 8443) "tls" else "none"
            val wsHost = params["host"]?.takeIf { it.isNotBlank() }
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: wsHost
            val path = params["path"]?.takeIf { it.isNotBlank() }
                ?: params["serviceName"]?.takeIf { it.isNotBlank() }
            val pubKey = params["pbk"]?.takeIf { it.isNotBlank() }
            val shortId = params["sid"]?.takeIf { it.isNotBlank() }
            val fingerprint = params["fp"]?.takeIf { it.isNotBlank() }
            val flow = params["flow"]?.takeIf { it.isNotBlank() }
            val allowInsecure = params["allowInsecure"] == "1" ||
                params["allowInsecure"].equals("true", ignoreCase = true) ||
                params["insecure"] == "1" ||
                params["insecure"].equals("true", ignoreCase = true)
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
                    wsHost = wsHost,
                    path = path,
                    publicKey = pubKey,
                    shortId = shortId,
                    fingerprint = fingerprint,
                    flow = flow,
                    allowInsecure = allowInsecure,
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
            val afterScheme = raw.substringAfter("://").trim()
            val encoded = afterScheme.substringBefore("#").trim()
            val fallbackRemark = afterScheme.substringAfter("#", "").let { decodeFragment(it) }
            val decodedJson = decodeBase64Flexible(encoded)
            val obj = JsonParser.parseString(decodedJson).asJsonObject

            val host = obj.get("add")?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing 'add' host in vmess:// JSON")
            val port = obj.get("port")?.let { el ->
                if (el.isJsonPrimitive) el.asString.trim().toIntOrNull() else null
            } ?: 443
            val uuid = obj.get("id")?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing 'id' UUID in vmess:// JSON")
            val remark = obj.get("ps")?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: fallbackRemark
                ?: "VMess $host"
            val network = obj.get("net")?.asString?.trim()?.lowercase()?.ifBlank { "tcp" } ?: "tcp"
            val tlsFlag = obj.get("tls")?.asString?.trim()?.lowercase().orEmpty()
            val security = if (tlsFlag == "tls" || tlsFlag == "1" || tlsFlag == "true") "tls" else "none"
            val wsHost = obj.get("host")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val sni = obj.get("sni")?.asString?.trim()?.takeIf { it.isNotBlank() } ?: wsHost
            val path = obj.get("path")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val fp = obj.get("fp")?.asString?.trim()?.takeIf { it.isNotBlank() }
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
                    wsHost = wsHost,
                    path = path,
                    fingerprint = fp,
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
                val decodedUser = urlDecode(atParts[0])
                val credRaw = if (decodedUser.contains(":")) {
                    decodedUser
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

            val cleanHostPort = hostPort.substringBefore("/")
            val lastColon = cleanHostPort.lastIndexOf(':')
            if (lastColon <= 0) throw IllegalArgumentException("Missing port in ss:// URI")
            val host = cleanHostPort.substring(0, lastColon).trim('[', ']')
            val port = cleanHostPort.substring(lastColon + 1).toIntOrNull()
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
            val parts = splitUriParts(raw, 443)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in trojan:// URI")
            val port = parts.port ?: 443
            val password = parts.userInfo.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing password in trojan:// URI")
            val params = parts.params
            val remark = parts.fragment ?: "Trojan $host"
            val network = params["type"]?.lowercase()?.ifBlank { "tcp" } ?: "tcp"
            val security = params["security"]?.lowercase()?.ifBlank { "tls" } ?: "tls"
            val wsHost = params["host"]?.takeIf { it.isNotBlank() }
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: wsHost
            val path = params["path"]?.takeIf { it.isNotBlank() }
                ?: params["serviceName"]?.takeIf { it.isNotBlank() }
            val fp = params["fp"]?.takeIf { it.isNotBlank() }
            val allowInsecure = params["allowInsecure"] == "1" ||
                params["allowInsecure"].equals("true", ignoreCase = true) ||
                params["insecure"] == "1" ||
                params["insecure"].equals("true", ignoreCase = true)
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
                    wsHost = wsHost,
                    path = path,
                    fingerprint = fp,
                    allowInsecure = allowInsecure,
                    transport = network,
                    security = security,
                    subtitle = "Custom Trojan • ${network.uppercase()} / ${security.uppercase()}",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseSshUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 80)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in ssh:// URI")
            val port = parts.port ?: 80
            val params = parts.params
            val remark = parts.fragment ?: "SSH $host"
            val credentials = parts.userInfo.ifBlank {
                val u = params["user"] ?: params["username"] ?: "root"
                val p = params["pass"] ?: params["password"] ?: ""
                "$u:$p"
            }
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: params["host"]?.takeIf { it.isNotBlank() }
            val path = params["path"]?.takeIf { it.isNotBlank() } ?: "/"
            val httpProxy = params["proxy"]?.takeIf { it.isNotBlank() }
            val payload = params["payload"]?.takeIf { it.isNotBlank() }
            val country = inferCountryCode(remark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = remark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.SSH_WS,
                    host = host,
                    port = port,
                    password = credentials,
                    sni = sni,
                    path = path,
                    httpProxy = httpProxy,
                    customPayload = payload,
                    subtitle = if (httpProxy != null) "SSH Proxy ($httpProxy) • :$port" else "SSH Tunnel • :$port",
                    pingMs = 45,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseZivpnUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 5667)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in zivpn:// URI")
            val port = parts.port ?: 5667
            val params = parts.params
            val remark = parts.fragment ?: "ZIVPN UDP $host"
            val password = parts.userInfo.ifBlank { params["password"] ?: params["auth"] ?: "" }
            val obfs = params["obfs"]?.takeIf { it.isNotBlank() }
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: host
            val country = inferCountryCode(remark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = remark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.ZIVPN_UDP,
                    host = host,
                    port = port,
                    password = password,
                    obfs = obfs,
                    sni = sni,
                    subtitle = "ZIVPN UDP • :$port",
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

        private fun decodeBase64BytesFlexible(input: String): ByteArray {
            val clean = input.trim().replace("-", "+").replace("_", "/")
            val padded = when (clean.length % 4) {
                2 -> "$clean=="
                3 -> "$clean="
                else -> clean
            }
            return Base64.decode(padded, Base64.DEFAULT)
        }

        private fun decodeBase64Flexible(input: String): String {
            return String(decodeBase64BytesFlexible(input), Charsets.UTF_8)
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
                port = 443,
                uuid = "c8f92e41-4a12-4b88-9e77-21f48b9910a3",
                sni = "cdn.th-bypass.net",
                publicKey = "m4K8rP2vL9qX0wN7zT5cB3jF6hD1sA8eG4yU2iO9pW0",
                transport = "tcp",
                security = "reality",
                flow = "xtls-rprx-vision",
                subtitle = "VLESS Reality • Protected Config",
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
                transport = "grpc",
                security = "tls",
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
                transport = "ws",
                security = "none",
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
