package com.pao.v2raynet.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.pao.v2raynet.BuildConfig
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Locale

data class DetectedTool(
    val packageName: String,
    val label: String
)

data class SecurityAuditReport(
    val isRooted: Boolean,
    val isTampered: Boolean,
    val rootReasons: List<String>,
    val tamperReasons: List<String>,
    val detectedSniffers: List<DetectedTool>,
    val signatureSha256: String
) {
    val isExecutionBlocked: Boolean
        get() = isRooted || isTampered

    val isVpnBlocked: Boolean
        get() = isExecutionBlocked || detectedSniffers.isNotEmpty()

    fun primaryReason(): String {
        if (tamperReasons.isNotEmpty()) return tamperReasons.first()
        if (rootReasons.isNotEmpty()) return rootReasons.first()
        if (detectedSniffers.isNotEmpty()) {
            val first = detectedSniffers.first()
            return "Packet sniffer detected: ${first.label} (${first.packageName})"
        }
        return "Security check passed"
    }
}

/**
 * Runtime integrity, anti-sniffing, anti-root, and obfuscated secret protection.
 */
object SecurityGuard {

    private class ObfuscatedSpec(
        val seed: Int,
        val payload: IntArray,
        val label: String
    )

    // Optional release signing certificate SHA-256 (lowercase hex, no colons) for strict keystore pinning.
    // Leave empty to accept any valid non-tampered developer release signing certificate.
    private const val PINNED_RELEASE_SIGNER_SHA256 = ""

    // Split XOR-obfuscated AES key seed chunks
    private val aesKeySeedChunks: Array<Pair<Int, IntArray>> = arrayOf(
        0x5A to intArrayOf(0x0A, 0x26, 0x3B, 0xAC, 0xD8, 0xA9, 0xFA, 0xF4, 0x9B),
        0xA3 to intArrayOf(0x8E, 0xFE, 0xF8, 0x9E, 0xFA, 0xA8, 0xBE, 0xBD, 0x40),
        0x37 to intArrayOf(0x1A, 0x12, 0x60, 0x73, 0x59, 0x48, 0xB7, 0xA4)
    )

    // Split XOR-obfuscated GitHub raw update URL chunks
    private val updateEndpointChunks: Array<Pair<Int, IntArray>> = arrayOf(
        0x6B to intArrayOf(
            0x03, 0x0C, 0xF1, 0xE2, 0xEC, 0x96, 0x96, 0xE9, 0xA1, 0x81,
            0x9A, 0xD4, 0x60, 0x7D, 0x55, 0x46, 0x4E
        ),
        0xC4 to intArrayOf(
            0xA6, 0xA4, 0xAD, 0x8E, 0x8A, 0x66, 0x7D, 0x71, 0x58, 0x5C,
            0x28, 0x27, 0x4E, 0x0E, 0x15, 0xEA, 0xBB
        ),
        0x2E to intArrayOf(
            0x7E, 0x7A, 0x07, 0x03, 0x32, 0x21, 0x53, 0xD9, 0xD7, 0xEC,
            0x9D, 0xEB, 0xF8, 0xA5, 0x85, 0x88, 0xD1
        ),
        0x91 to intArrayOf(
            0xFC, 0xFF, 0xC2, 0xD6, 0xEA, 0xA1, 0xBA, 0x9E, 0x8F, 0x63,
            0x61, 0x53, 0x03, 0x50, 0x34, 0x3B, 0x0F
        )
    )

    // Split XOR-obfuscated expected application package ID
    private val expectedPackageChunks: Array<Pair<Int, IntArray>> = arrayOf(
        0x4D to intArrayOf(0x2E, 0x35, 0x0A, 0x5A, 0xF1, 0xEF, 0xF4, 0x86),
        0xB7 to intArrayOf(0xC1, 0xF6, 0xA3, 0xBF, 0x92, 0x96, 0x60, 0x66)
    )

    // XOR-obfuscated packet capture / HTTP sniffer / MITM package signatures
    private val snifferSpecs: List<ObfuscatedSpec> = listOf(
        ObfuscatedSpec(0x31, intArrayOf(0x52, 0x51, 0x26, 0x76, 0x02, 0x07, 0x10, 0xFF, 0xF1, 0xCF, 0x9D, 0xA8, 0xB9, 0xAE, 0x97, 0x97, 0x60, 0x60, 0x7A, 0x5A, 0x4C), "HttpCanary"),
        ObfuscatedSpec(0x42, intArrayOf(0x21, 0x20, 0x31, 0x47, 0x11, 0xF6, 0xFF, 0xEE, 0xC2, 0xDE, 0xEA, 0xB9, 0xAA, 0x9F, 0x88, 0x66, 0x73, 0x71, 0x4D, 0x4B, 0x3F, 0x7D, 0x10, 0x1F, 0x1F, 0xEA, 0xFD, 0xD4, 0xC3), "HttpCanary Pro"),
        ObfuscatedSpec(0x53, intArrayOf(0x30, 0x0F, 0x00, 0x54, 0xF4, 0xFA, 0xC8, 0xC8, 0xDD, 0xAD, 0xA7, 0xCC, 0x87, 0x88, 0x7D, 0x66, 0x40, 0x51, 0x53, 0x2B, 0x25, 0x1D), "HttpCanary Sniffer"),
        ObfuscatedSpec(0x64, intArrayOf(0x05, 0x01, 0x0E, 0xA5, 0xFF, 0xD7, 0xD7, 0xC6, 0xBF, 0xB1, 0x8F, 0x81, 0x74, 0x7E, 0x34, 0x54, 0x47, 0x2D, 0x2D, 0x3A, 0x18, 0x01, 0xF7, 0xFD, 0xF9), "Packet Capture"),
        ObfuscatedSpec(0x75, intArrayOf(0x16, 0xED, 0xE2, 0xB2, 0xC4, 0xDF, 0xAD, 0xB8, 0xA8, 0x83, 0xD9, 0x6A, 0x74, 0x6A, 0x5C, 0x57, 0x37, 0x39, 0x3C, 0x0D, 0x09, 0xF2, 0xE6, 0xD2, 0xC8), "Network Capture"),
        ObfuscatedSpec(0x86, intArrayOf(0xE5, 0xFC, 0xCD, 0x83, 0xD7, 0xAE, 0xBA, 0x89, 0x9B, 0x92, 0x26, 0x7B, 0x47, 0x5B, 0x4B, 0x26, 0x24, 0x08, 0x13, 0x1C, 0xFA, 0xE3, 0xD1, 0xC3, 0xDB, 0xE5, 0xA8, 0x97, 0x9D), "Network Capture Pro"),
        ObfuscatedSpec(0x97, intArrayOf(0xF4, 0xCB, 0xDC, 0x90, 0xAE, 0xBF, 0x8A, 0x80, 0x90, 0x7A, 0x78, 0x48, 0x57, 0x32, 0x28, 0x23, 0x15, 0x19, 0xAF, 0xFE, 0xF8, 0xC9, 0xC5, 0xB0, 0xAA, 0xB1, 0x86, 0x82, 0x66), "PCAP Remote"),
        ObfuscatedSpec(0xA8, intArrayOf(0xCB, 0xDA, 0xAF, 0xE1, 0xB9, 0x84, 0x97, 0x6D, 0x65, 0x78, 0x46, 0x52, 0x22, 0x7F, 0x2C, 0x0E, 0x15, 0xEA, 0xE6, 0xFA, 0xF3, 0xDA, 0xA7, 0xA3, 0x94, 0x98, 0x88, 0x62), "PCAPdroid"),
        ObfuscatedSpec(0xB9, intArrayOf(0xD6, 0xB4, 0xB4, 0xCE, 0x9D, 0x88, 0x68, 0x6C, 0x58, 0x4A, 0x49, 0x27, 0x3C, 0x06), "ProxyDroid"),
        ObfuscatedSpec(0xCA, intArrayOf(0xA9, 0xB8, 0x89, 0xDF, 0x9B, 0x7D, 0x77, 0x5F, 0x5B, 0x11, 0x25, 0x37, 0x0C, 0x16, 0xE3, 0xF9, 0xF5, 0xD5), "HTTP Injector"),
        ObfuscatedSpec(0xDB, intArrayOf(0xB8, 0x87, 0x98, 0x2C, 0x6A, 0x6A, 0x46, 0x4C, 0x2A, 0x7E, 0x34, 0x04, 0x1D, 0xE1, 0xF2, 0xEA, 0xC4, 0xCA, 0xEB, 0xBE, 0xB6, 0x98, 0x9C), "HTTP Injector Lite"),
        ObfuscatedSpec(0xEC, intArrayOf(0x8F, 0x96, 0x6B, 0x3D, 0x52, 0x48, 0x4B, 0x26, 0x36, 0x0D, 0x0B, 0x55, 0xE9, 0xFB, 0xC6, 0xDD, 0xD3, 0xA0, 0xB2), "Reqable"),
        ObfuscatedSpec(0x1D, intArrayOf(0x77, 0x5A, 0x19, 0x27, 0x3E, 0x70, 0x1F, 0x19, 0xEA, 0xE1, 0xF0, 0xCA, 0xCD, 0xB1, 0xB2, 0x92, 0x88, 0xD4, 0x66, 0x7A, 0x45, 0x5C, 0x54, 0x21, 0x31, 0x4C, 0x1F, 0x1D, 0xEA, 0xFD, 0xC6, 0xC4, 0xDE, 0xAB, 0xA7, 0x90, 0x84, 0x8C, 0x6E), "tPacketCapture"),
        ObfuscatedSpec(0x2E, intArrayOf(0x4D, 0x54, 0x25, 0x7B, 0x1A, 0x04, 0x4B, 0xBB, 0xB8, 0xC0, 0xD8, 0xDC, 0xB8, 0xBB, 0x81, 0x82), "Charles Proxy"),
        ObfuscatedSpec(0x3F, intArrayOf(0x5C, 0x23, 0x34, 0x48, 0x07, 0xE5, 0xE1, 0xFF, 0xD5, 0xDD, 0xAA, 0xE0, 0xBD, 0x81, 0x91, 0x66, 0x63, 0x79, 0x5B), "Fiddler"),
        ObfuscatedSpec(0x4A, intArrayOf(0x29, 0x38, 0x09, 0x5F, 0x0E, 0xEA, 0xFB, 0xCE, 0xD3, 0xD8, 0xA9, 0xAA, 0xC8, 0x80, 0x6E, 0x64, 0x7C, 0x41, 0x51, 0x33), "Packet Sniffer")
    )

    private val rootBinaryPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/data/local/su",
        "/su/bin/su",
        "/vendor/bin/su",
        "/apex/com.android.runtime/bin/su",
        "/system/app/Superuser.apk",
        "/sbin/magisk",
        "/system/bin/magisk"
    )

    private val rootManagerPackages = listOf(
        "com.topjohnwu.magisk" to "Magisk",
        "io.github.vvb2060.magisk" to "Magisk Alpha",
        "eu.chainfire.supersu" to "SuperSU",
        "com.koushikdutta.superuser" to "Superuser",
        "com.noshufou.android.su" to "Superuser",
        "me.phh.superuser" to "PHH Superuser"
    )

    private val hookFrameworkPackages = listOf(
        "de.robv.android.xposed.installer" to "Xposed Installer",
        "org.lsposed.manager" to "LSPosed Manager"
    )

    private fun decodeChunks(chunks: Array<Pair<Int, IntArray>>): ByteArray {
        var totalLen = 0
        for (chunk in chunks) {
            totalLen += chunk.second.size
        }
        val out = ByteArray(totalLen)
        var offset = 0
        for ((seed, data) in chunks) {
            for (i in data.indices) {
                val mask = (seed + i * 13) and 0xFF
                out[offset++] = (data[i] xor mask).toByte()
            }
        }
        return out
    }

    private fun decodeSingle(seed: Int, data: IntArray): String {
        val out = ByteArray(data.size)
        for (i in data.indices) {
            val mask = (seed + i * 13) and 0xFF
            out[i] = (data[i] xor mask).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    /** Reconstructs the AES key seed bytes in memory; caller should zero the returned array after use. */
    fun resolveAesSeedBytes(): ByteArray = decodeChunks(aesKeySeedChunks)

    /** Reconstructs the GitHub subscription update URL without exposing a single plaintext literal. */
    fun resolveUpdateEndpoint(): String {
        val bytes = decodeChunks(updateEndpointChunks)
        return try {
            String(bytes, Charsets.UTF_8)
        } finally {
            bytes.fill(0)
        }
    }

    private fun resolveExpectedBasePackageId(): String {
        val bytes = decodeChunks(expectedPackageChunks)
        return try {
            String(bytes, Charsets.UTF_8)
        } finally {
            bytes.fill(0)
        }
    }

    fun detectSniffingTools(context: Context): List<DetectedTool> {
        val pm = context.packageManager
        val found = LinkedHashMap<String, DetectedTool>()

        for (spec in snifferSpecs) {
            val pkg = decodeSingle(spec.seed, spec.payload)
            if (isPackageInstalled(pm, pkg)) {
                val label = resolveInstalledAppLabel(pm, pkg) ?: spec.label
                found[pkg] = DetectedTool(packageName = pkg, label = label)
            }
        }

        // Secondary scan across getInstalledPackages when visibility permits
        runCatching {
            val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
            val targetMap = snifferSpecs.associateBy { decodeSingle(it.seed, it.payload) }
            for (info in installed) {
                val spec = targetMap[info.packageName]
                if (spec != null && !found.containsKey(info.packageName)) {
                    val label = info.applicationInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                        ?: spec.label
                    found[info.packageName] = DetectedTool(
                        packageName = info.packageName,
                        label = label
                    )
                }
            }
        }

        return found.values.toList()
    }

    fun audit(context: Context): SecurityAuditReport {
        val appContext = context.applicationContext ?: context
        val pm = appContext.packageManager
        val sniffers = detectSniffingTools(appContext)
        val rootReasons = mutableListOf<String>()
        val tamperReasons = mutableListOf<String>()

        // 1. Root checks: build tags (test-keys), su binaries in standard paths & PATH, root managers
        val tags = Build.TAGS
        if (!tags.isNullOrBlank() && tags.contains("test-keys", ignoreCase = true)) {
            rootReasons.add("Unofficial OS build tags detected (test-keys)")
        }

        val foundSuPath = rootBinaryPaths.firstOrNull { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        if (foundSuPath != null) {
            rootReasons.add("Root binary detected ($foundSuPath)")
        } else {
            val envPath = System.getenv("PATH").orEmpty()
            val pathSu = envPath.split(':').firstOrNull { dir ->
                dir.isNotBlank() && runCatching { File(dir, "su").exists() }.getOrDefault(false)
            }
            if (pathSu != null) {
                rootReasons.add("Root su binary detected in system PATH")
            }
        }

        for ((pkg, label) in rootManagerPackages) {
            if (isPackageInstalled(pm, pkg)) {
                rootReasons.add("Root management app installed ($label)")
            }
        }

        // 2. Signature & package/runtime integrity checks
        val expectedBasePkg = resolveExpectedBasePackageId()
        val actualPkg = appContext.packageName
        val validPackage = actualPkg == expectedBasePkg ||
            (BuildConfig.DEBUG && actualPkg == "$expectedBasePkg.debug")
        if (!validPackage) {
            tamperReasons.add("Package ID mismatch (repackaged APK)")
        }

        val certSha256 = readSigningCertificateSha256(appContext)
        if (certSha256.isBlank()) {
            tamperReasons.add("Missing or invalid APK signing certificate")
        } else if (
            PINNED_RELEASE_SIGNER_SHA256.isNotBlank() &&
            !BuildConfig.DEBUG &&
            !certSha256.equals(PINNED_RELEASE_SIGNER_SHA256, ignoreCase = true)
        ) {
            tamperReasons.add("APK signature verification failed (re-signed build)")
        }

        if (!BuildConfig.DEBUG) {
            val flags = appContext.applicationInfo.flags
            if ((flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                tamperReasons.add("Tampered debuggable manifest flag detected")
            }
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
                tamperReasons.add("Active debugger attached")
            }
            if (readTracerPid() > 0) {
                tamperReasons.add("Process instrumentation / ptrace attach detected")
            }
            if (detectHookLibrariesInMaps()) {
                tamperReasons.add("Runtime hooking framework detected in memory")
            }
        }

        for ((pkg, label) in hookFrameworkPackages) {
            if (isPackageInstalled(pm, pkg)) {
                tamperReasons.add("Hooking framework installed ($label)")
            }
        }

        return SecurityAuditReport(
            isRooted = rootReasons.isNotEmpty(),
            isTampered = tamperReasons.isNotEmpty(),
            rootReasons = rootReasons.distinct(),
            tamperReasons = tamperReasons.distinct(),
            detectedSniffers = sniffers,
            signatureSha256 = certSha256
        )
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveInstalledAppLabel(pm: PackageManager, packageName: String): String? {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info).toString().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun readSigningCertificateSha256(context: Context): String {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        pkg,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                }
                val signingInfo = info.signingInfo
                val signers = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }

            if (certBytes == null || certBytes.isEmpty()) return ""
            val certFactory = CertificateFactory.getInstance("X.509")
            val cert = certFactory.generateCertificate(ByteArrayInputStream(certBytes)) as? X509Certificate
                ?: return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            digest.joinToString("") { b -> String.format(Locale.US, "%02x", b.toInt() and 0xFF) }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun readTracerPid(): Int {
        return runCatching {
            File("/proc/self/status").useLines { lines ->
                lines.firstOrNull { it.startsWith("TracerPid:") }
                    ?.substringAfter("TracerPid:")
                    ?.trim()
                    ?.toIntOrNull()
                    ?: 0
            }
        }.getOrDefault(0)
    }

    private fun detectHookLibrariesInMaps(): Boolean {
        return runCatching {
            val markers = listOf("frida", "xposed", "lsposed", "substrate")
            File("/proc/self/maps").useLines { lines ->
                lines.any { line ->
                    val lower = line.lowercase(Locale.US)
                    markers.any { lower.contains(it) }
                }
            }
        }.getOrDefault(false)
    }
}
