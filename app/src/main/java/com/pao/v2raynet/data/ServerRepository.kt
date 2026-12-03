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
    val countryCode: String = "sg",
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
    val alpn: String? = null,
    val alterId: Int = 0,
    val vmessSecurity: String? = null,
    val encryption: String? = null,
    val cipher: String? = null,
    val allowInsecure: Boolean = false,
    val info: String = "Imported Config",
    val pingMs: Int = 0,
    val isProtected: Boolean = false
)

data class RemoteServerResponse(
    val version: String = "v1",
    val announcement: String = ServerRepository.DEFAULT_ANNOUNCEMENT,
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
    val alpn: String? = null,
    val alterId: Int = 0,
    val vmessSecurity: String? = null,
    val encryption: String? = null,
    val cipher: String? = null,
    val allowInsecure: Boolean = false,
    val subtitle: String,
    val pingMs: Int = 0,
    val isProtected: Boolean = false,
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
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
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

    fun setSelectedServerId(serverId: String?) {
        if (serverId.isNullOrBlank()) {
            prefs.edit().remove(KEY_SELECTED_SERVER_ID).apply()
        } else {
            prefs.edit().putString(KEY_SELECTED_SERVER_ID, serverId).apply()
        }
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
        val rawBundle = prefs.getString(KEY_SUBSCRIPTION_BUNDLE, null)
        if (!rawBundle.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBundle, CachedServerBundle::class.java)
                if (parsed != null) {
                    return parsed.servers.map { it.copy(isCustom = false) }
                }
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }

    fun getMergedServers(remoteServers: List<ServerNode> = getRemoteServersOnly()): List<ServerNode> {
        return getCustomServers() + remoteServers
    }

    fun loadCachedBundle(): CachedServerBundle {
        val customServers = getCustomServers()
        val rawBundle = prefs.getString(KEY_SUBSCRIPTION_BUNDLE, null)
        if (!rawBundle.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBundle, CachedServerBundle::class.java)
                if (parsed != null && (parsed.servers.isNotEmpty() || customServers.isNotEmpty())) {
                    return parsed.copy(servers = customServers + parsed.servers.map { it.copy(isCustom = false) })
                }
            } catch (_: Exception) {
            }
        }
        return CachedServerBundle(
            version = "READY",
            announcement = if (customServers.isEmpty()) {
                DEFAULT_ANNOUNCEMENT
            } else {
                "${customServers.size} custom server(s) ready • Tap Update to sync subscription"
            },
            servers = customServers,
            updatedAt = ""
        )
    }

    /**
     * Fetches subscription from user's configured URL.
     * Supports JSON (RemoteServerResponse or JSON array), plain multi-line share URIs,
     * and Base64-encoded subscription bodies. Preserves user's custom servers untouched.
     */
    suspend fun fetchOnlineServers(customUrl: String? = null): Result<CachedServerBundle> =
        withContext(Dispatchers.IO) {
            val targetUrl = (customUrl ?: getServerUpdateUrl()).trim()
            if (targetUrl.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Subscription URL is empty"))
            }

            try {
                val request = Request.Builder()
                    .url(targetUrl)
                    .header("User-Agent", "PAO-V2Ray-NET/1.0")
                    .header("Accept", "*/*")
                    .header("Cache-Control", "no-cache")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("HTTP ${response.code}: ${response.message}")
                        )
                    }

                    val body = response.body?.string().orEmpty().trim()
                    if (body.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Subscription response is empty"))
                    }

                    val remoteBundle = parseSubscriptionPayload(body)
                        .getOrElse { err ->
                            return@withContext Result.failure(err)
                        }

                    if (remoteBundle.servers.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("Subscription contains 0 valid servers")
                        )
                    }

                    prefs.edit().putString(KEY_SUBSCRIPTION_BUNDLE, gson.toJson(remoteBundle)).apply()
                    Result.success(
                        remoteBundle.copy(servers = getCustomServers() + remoteBundle.servers)
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseSubscriptionPayload(rawBody: String): Result<CachedServerBundle> {
        val trimmed = rawBody.trim()

        // 1. JSON format (RemoteServerResponse object or JSON array)
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                val element = JsonParser.parseString(trimmed)
                if (element.isJsonObject) {
                    val obj = element.asJsonObject
                    if (obj.has("servers") && obj.get("servers").isJsonArray) {
                        val resp = gson.fromJson(obj, RemoteServerResponse::class.java)
                        val mapped = resp?.servers.orEmpty()
                            .filter { it.host.isNotBlank() && it.port in 1..65535 }
                            .mapIndexed { idx, item ->
                                item.toServerNode(
                                    fallbackId = "sub-${VpnProtocol.fromJsonKey(item.protocol).jsonKey}-$idx",
                                    isCustom = false
                                )
                            }
                        return Result.success(
                            CachedServerBundle(
                                version = resp?.version?.ifBlank { "SYNC" } ?: "SYNC",
                                announcement = resp?.announcement?.ifBlank {
                                    "Synced ${mapped.size} servers from subscription"
                                } ?: "Synced ${mapped.size} servers from subscription",
                                servers = mapped,
                                updatedAt = resp?.updatedAt.orEmpty()
                            )
                        )
                    }
                } else if (element.isJsonArray) {
                    val type = object : TypeToken<List<RemoteServerItem>>() {}.type
                    val items: List<RemoteServerItem>? = gson.fromJson(element, type)
                    val mapped = items.orEmpty()
                        .filter { it.host.isNotBlank() && it.port in 1..65535 }
                        .mapIndexed { idx, item ->
                            item.toServerNode(
                                fallbackId = "sub-${VpnProtocol.fromJsonKey(item.protocol).jsonKey}-$idx",
                                isCustom = false
                            )
                        }
                    return Result.success(
                        CachedServerBundle(
                            version = "SYNC",
                            announcement = "Synced ${mapped.size} servers from JSON feed",
                            servers = mapped,
                            updatedAt = ""
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }

        // 2. Plain URI list or Base64-encoded subscription text
        val imported = importConfigText(trimmed, markAsCustom = false, idPrefix = "sub")
        return imported.map { nodes ->
            CachedServerBundle(
                version = "SUB",
                announcement = "Synced ${nodes.size} servers from subscription feed",
                servers = nodes.map { it.copy(isCustom = false) },
                updatedAt = ""
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "pao_v2ray_prefs_v2"
        private const val KEY_SUBSCRIPTION_BUNDLE = "subscription_bundle_json"
        private const val KEY_CUSTOM_SERVERS_JSON = "custom_servers_json"
        private const val KEY_UPDATE_URL = "server_update_url"
        private const val KEY_SELECTED_SERVER_ID = "selected_server_id"
        private const val PAOLOCK_PREFIX = "paolock://"
        private const val LOCK_SECRET_SEED = "PAO-V2RAY-NET-LOCK-V1-2026"

        // Default subscription URL placeholder — replace with your own raw JSON, URI list, or Base64 subscription link
        const val DEFAULT_GITHUB_RAW_URL =
            "https://raw.githubusercontent.com/PAOVPN/PAO-V2ray/main/servers.json"
        const val DEFAULT_ANNOUNCEMENT =
            "No servers loaded • Tap + Add to import or Update to sync"

        private val staticGson = Gson()

        private fun RemoteServerItem.toServerNode(fallbackId: String, isCustom: Boolean): ServerNode {
            val proto = VpnProtocol.fromJsonKey(protocol)
            val code = countryCode.ifBlank { inferCountryCode(name, host) }.lowercase()
            val validPort = port.coerceIn(1, 65535)
            return ServerNode(
                id = id?.takeIf { it.isNotBlank() } ?: fallbackId,
                name = name.ifBlank { "${proto.shortBadge} $host" },
                countryCode = code,
                countryName = countryName?.takeIf { it.isNotBlank() } ?: code.uppercase(),
                protocol = proto,
                host = host.trim(),
                port = validPort,
                uuid = uuid?.trim(),
                password = password,
                sni = sni?.trim(),
                wsHost = wsHost?.trim(),
                path = path?.trim(),
                publicKey = publicKey?.trim(),
                dnsServer = dnsServer?.trim(),
                nameserver = nameserver?.trim(),
                customPayload = customPayload,
                httpProxy = httpProxy?.trim(),
                obfs = obfs?.trim(),
                transport = transport?.trim()?.lowercase(),
                security = security?.trim()?.lowercase(),
                flow = flow?.trim(),
                fingerprint = fingerprint?.trim(),
                shortId = shortId?.trim(),
                alpn = alpn?.trim(),
                alterId = alterId,
                vmessSecurity = vmessSecurity?.trim(),
                encryption = encryption?.trim(),
                cipher = cipher?.trim(),
                allowInsecure = allowInsecure,
                subtitle = info.ifBlank { "${proto.displayName} • :$validPort" },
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

        fun importConfigText(
            rawContent: String,
            markAsCustom: Boolean = true,
            idPrefix: String = "custom"
        ): Result<List<ServerNode>> {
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
                                if (item.host.isNotBlank() && item.port in 1..65535) {
                                    imported.add(
                                        item.toServerNode(
                                            fallbackId = "$idPrefix-${System.currentTimeMillis()}-$idx",
                                            isCustom = markAsCustom
                                        )
                                    )
                                }
                            }
                        } else if (obj.has("host") && obj.has("protocol")) {
                            val node = staticGson.fromJson(obj, ServerNode::class.java)
                            if (node != null && node.host.isNotBlank()) {
                                imported.add(
                                    node.copy(
                                        id = "$idPrefix-${System.currentTimeMillis()}",
                                        isCustom = markAsCustom
                                    )
                                )
                            } else {
                                val item = staticGson.fromJson(obj, RemoteServerItem::class.java)
                                if (item != null && item.host.isNotBlank()) {
                                    imported.add(
                                        item.toServerNode("$idPrefix-${System.currentTimeMillis()}", isCustom = markAsCustom)
                                    )
                                }
                            }
                        }
                    } else if (element.isJsonArray) {
                        val type = object : TypeToken<List<RemoteServerItem>>() {}.type
                        val list: List<RemoteServerItem>? = staticGson.fromJson(element, type)
                        list?.forEachIndexed { idx, item ->
                            if (item.host.isNotBlank() && item.port in 1..65535) {
                                imported.add(
                                    item.toServerNode(
                                        fallbackId = "$idPrefix-${System.currentTimeMillis()}-$idx",
                                        isCustom = markAsCustom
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

            // 2. If payload looks like Base64-encoded subscription text (no "://"), decode it first
            val normalizedText = if (!trimmed.contains("://")) {
                runCatching {
                    val decoded = decodeBase64Flexible(trimmed.replace("\\s+".toRegex(), ""))
                    if (decoded.contains("://")) decoded else trimmed
                }.getOrDefault(trimmed)
            } else {
                trimmed
            }

            // 3. Multi-line or single-line URI list
            val lines = normalizedText.lines()
                .map { it.trim() }
                .filter { line ->
                    line.isNotBlank() && !line.startsWith("#") && !line.startsWith("//")
                }

            val parsedNodes = mutableListOf<ServerNode>()
            var lastError: Throwable? = null
            val stamp = System.currentTimeMillis()
            lines.forEachIndexed { idx, line ->
                parseShareUri(line)
                    .onSuccess { node ->
                        parsedNodes.add(
                            node.copy(
                                id = "$idPrefix-$stamp-$idx",
                                isCustom = markAsCustom
                            )
                        )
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
                val parsedPort = if (portStr.isBlank()) defaultPort else portStr.toIntOrNull()
                h to parsedPort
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
            val port = parts.port?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in vless:// URI (must be 1-65535)")
            val uuid = parts.userInfo.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing UUID in vless:// URI")

            val params = parts.params
            val remark = parts.fragment ?: "VLESS $host:$port"
            val network = when (params["type"]?.trim()?.lowercase()) {
                "ws", "websocket" -> "ws"
                "grpc" -> "grpc"
                "httpupgrade" -> "httpupgrade"
                "xhttp", "splithttp" -> "xhttp"
                "raw", "tcp", "", null -> "tcp"
                else -> params["type"]!!.trim().lowercase()
            }
            val pubKey = params["pbk"]?.takeIf { it.isNotBlank() }
            val security = params["security"]?.trim()?.lowercase()?.ifBlank { null }
                ?: when {
                    pubKey != null -> "reality"
                    port in listOf(443, 2053, 2083, 2087, 2096, 8443) -> "tls"
                    else -> "none"
                }

            val wsHost = params["host"]?.takeIf { it.isNotBlank() }
            val sni = params["sni"]?.takeIf { it.isNotBlank() } ?: wsHost
            val path = params["path"]?.takeIf { it.isNotBlank() }
                ?: params["serviceName"]?.takeIf { it.isNotBlank() }
            val shortId = params["sid"]?.takeIf { it.isNotBlank() }
            val fingerprint = params["fp"]?.takeIf { it.isNotBlank() }
            val flow = params["flow"]?.takeIf { it.isNotBlank() }
            val encryption = params["encryption"]?.takeIf { it.isNotBlank() } ?: "none"
            val alpn = params["alpn"]?.takeIf { it.isNotBlank() }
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
                    protocol = VpnProtocol.VLESS,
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
                    alpn = alpn,
                    encryption = encryption,
                    allowInsecure = allowInsecure,
                    transport = network,
                    security = security,
                    subtitle = "VLESS • ${network.uppercase()} / ${security.uppercase()} • :$port",
                    pingMs = 0,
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
            }?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in vmess:// JSON (must be 1-65535)")
            val uuid = obj.get("id")?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing 'id' UUID in vmess:// JSON")

            val remark = obj.get("ps")?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: fallbackRemark
                ?: "VMess $host:$port"
            val network = when (obj.get("net")?.asString?.trim()?.lowercase()) {
                "ws", "websocket" -> "ws"
                "grpc" -> "grpc"
                "httpupgrade" -> "httpupgrade"
                "xhttp", "splithttp" -> "xhttp"
                "h2", "http" -> "ws"
                else -> "tcp"
            }
            val tlsFlag = obj.get("tls")?.asString?.trim()?.lowercase().orEmpty()
            val security = if (tlsFlag == "tls" || tlsFlag == "1" || tlsFlag == "true") "tls" else "none"
            val wsHost = obj.get("host")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val sni = obj.get("sni")?.asString?.trim()?.takeIf { it.isNotBlank() } ?: wsHost
            val path = obj.get("path")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val fp = obj.get("fp")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val alpn = obj.get("alpn")?.asString?.trim()?.takeIf { it.isNotBlank() }
            val alterId = (obj.get("aid") ?: obj.get("alterId"))?.let { el ->
                if (el.isJsonPrimitive) el.asString.trim().toIntOrNull() else null
            } ?: 0
            val scy = (obj.get("scy") ?: obj.get("security"))?.asString?.trim()?.takeIf { it.isNotBlank() }
                ?: "auto"
            val allowInsecure = obj.get("allowInsecure")?.let {
                it.asString == "1" || it.asString.equals("true", ignoreCase = true)
            } ?: false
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
                    alpn = alpn,
                    alterId = alterId,
                    vmessSecurity = scy,
                    allowInsecure = allowInsecure,
                    transport = network,
                    security = security,
                    subtitle = "VMess • ${network.uppercase()} / ${security.uppercase()} • :$port",
                    pingMs = 0,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseShadowsocksUri(raw: String): Result<ServerNode> {
            val withoutScheme = raw.substringAfter("://")
            val fragmentSplit = withoutScheme.split("#", limit = 2)
            val remark = fragmentSplit.getOrNull(1)?.let { urlDecode(it) }?.takeIf { it.isNotBlank() }
            val mainAndQuery = fragmentSplit[0]
            val mainPart = mainAndQuery.substringBefore("?")

            val (methodAndPass, hostPort) = if (mainPart.contains("@")) {
                val atIdx = mainPart.lastIndexOf('@')
                val leftRaw = mainPart.substring(0, atIdx)
                val rightRaw = mainPart.substring(atIdx + 1)
                val decodedUser = urlDecode(leftRaw)
                val credRaw = if (decodedUser.contains(":")) {
                    decodedUser
                } else {
                    decodeBase64Flexible(leftRaw)
                }
                credRaw to rightRaw
            } else {
                val decoded = decodeBase64Flexible(mainPart)
                val atIdx = decoded.lastIndexOf('@')
                if (atIdx <= 0) {
                    throw IllegalArgumentException("Invalid ss:// URI format")
                }
                decoded.substring(0, atIdx) to decoded.substring(atIdx + 1)
            }

            val cleanHostPort = hostPort.substringBefore("/")
            val (host, port) = if (cleanHostPort.startsWith("[")) {
                val close = cleanHostPort.indexOf(']')
                if (close <= 0) throw IllegalArgumentException("Invalid IPv6 host in ss:// URI")
                val h = cleanHostPort.substring(1, close)
                val p = cleanHostPort.substring(close + 1).removePrefix(":").toIntOrNull()
                h to p
            } else {
                val lastColon = cleanHostPort.lastIndexOf(':')
                if (lastColon <= 0) throw IllegalArgumentException("Missing port in ss:// URI")
                cleanHostPort.substring(0, lastColon) to cleanHostPort.substring(lastColon + 1).toIntOrNull()
            }

            val validPort = port?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in ss:// URI (must be 1-65535)")
            if (host.isBlank()) throw IllegalArgumentException("Missing host in ss:// URI")

            val credParts = methodAndPass.split(":", limit = 2)
            val method = credParts[0].trim().ifBlank { "aes-256-gcm" }
            val secret = credParts.getOrElse(1) { "" }
            val finalRemark = remark ?: "SS $host:$validPort"
            val country = inferCountryCode(finalRemark, host)

            return Result.success(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = finalRemark,
                    countryCode = country,
                    countryName = country.uppercase(),
                    protocol = VpnProtocol.SHADOWSOCKS,
                    host = host.trim(),
                    port = validPort,
                    password = "$method:$secret",
                    cipher = method,
                    subtitle = "Shadowsocks • $method • :$validPort",
                    pingMs = 0,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseTrojanUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 443)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in trojan:// URI")
            val port = parts.port?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in trojan:// URI (must be 1-65535)")
            val password = parts.userInfo.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing password in trojan:// URI")
            val params = parts.params
            val remark = parts.fragment ?: "Trojan $host:$port"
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
                    subtitle = "Trojan • ${network.uppercase()} / ${security.uppercase()} • :$port",
                    pingMs = 0,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseSshUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 80)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in ssh:// URI")
            val port = parts.port?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in ssh:// URI (must be 1-65535)")
            val params = parts.params
            val remark = parts.fragment ?: "SSH $host:$port"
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
                    pingMs = 0,
                    isProtected = false,
                    isCustom = true
                )
            )
        }

        private fun parseZivpnUri(raw: String): Result<ServerNode> {
            val parts = splitUriParts(raw, 5667)
            val host = parts.host.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Missing host in zivpn:// URI")
            val port = parts.port?.takeIf { it in 1..65535 }
                ?: throw IllegalArgumentException("Invalid port in zivpn:// URI (must be 1-65535)")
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
                    pingMs = 0,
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
                URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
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
    }
}
