package com.pao.v2raynet.core

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import java.security.MessageDigest
import java.util.Locale

/**
 * Generates deterministic hardware-bound Device IDs (`PAO-XXXX-XXXX`) and verifies
 * hidden Admin Mode credentials using constant-time salted SHA-256 digests.
 */
object DeviceIdManager {

    private const val DEVICE_ID_SALT = "PAO-VPN-HW-DEVICE-SALT-2026"
    private const val ADMIN_PASSWORD_SALT = "PAO-ADMIN-SALT-2026:"
    private const val ADMIN_PASSWORD_SHA256_HEX =
        "47a828f287e479a12f1ecbb16e8de607bcc8296db033c0c9d04c9965765d3573"

    @Volatile
    private var cachedDeviceId: String? = null

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        cachedDeviceId?.let { return it }
        val appContext = context.applicationContext ?: context
        val androidId = try {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
                ?.trim()
                .orEmpty()
        } catch (_: Throwable) {
            ""
        }

        val hardwareBasis = if (androidId.isNotBlank()) {
            androidId
        } else {
            "${appContext.packageName}:${Build.BOARD}:${Build.BRAND}:${Build.MODEL}"
        }

        val seed = "$hardwareBasis:$DEVICE_ID_SALT"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray(Charsets.UTF_8))

        val hex = buildString(8) {
            for (i in 0 until 4) {
                append(String.format(Locale.US, "%02X", digest[i].toInt() and 0xFF))
            }
        }
        val formatted = "PAO-${hex.substring(0, 4)}-${hex.substring(4, 8)}"
        cachedDeviceId = formatted
        return formatted
    }

    fun copyDeviceId(context: Context): String {
        val deviceId = getDeviceId(context)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PAO Device ID", deviceId))
        Toast.makeText(context, "Device ID copied: $deviceId", Toast.LENGTH_SHORT).show()
        return deviceId
    }

    fun verifyAdminPassword(candidate: String): Boolean {
        if (candidate.isEmpty()) return false
        val actualDigest = MessageDigest.getInstance("SHA-256")
            .digest("$ADMIN_PASSWORD_SALT$candidate".toByteArray(Charsets.UTF_8))
        val expectedDigest = hexToBytes(ADMIN_PASSWORD_SHA256_HEX)
        return MessageDigest.isEqual(actualDigest, expectedDigest)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val idx = i * 2
            out[i] = hex.substring(idx, idx + 2).toInt(16).toByte()
        }
        return out
    }
}
