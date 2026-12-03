package com.pao.v2raynet.core

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Installs a process-wide UncaughtExceptionHandler that persists fatal crash
 * stacktraces synchronously to SharedPreferences so they appear in the home
 * screen Connection Log on the next launch.
 */
object CrashReporter {

    private const val PREFS_NAME = "pao_crash_logger_prefs"
    private const val KEY_STACKTRACE = "last_crash_stacktrace"
    private const val KEY_TIMESTAMP = "last_crash_timestamp"
    private const val KEY_THREAD = "last_crash_thread"

    @Volatile
    private var installed = false

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    saveCrash(appContext, thread.name, throwable)
                }
                val prev = previousHandler
                if (prev != null) {
                    prev.uncaughtException(thread, throwable)
                } else {
                    android.os.Process.killProcess(android.os.Process.myPid())
                    kotlin.system.exitProcess(10)
                }
            }
            installed = true
        }
    }

    private fun saveCrash(context: Context, threadName: String, throwable: Throwable) {
        val stackTrace = Log.getStackTraceString(throwable)
            .ifBlank { throwable.toString() }
            .take(6000)
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TIMESTAMP, ts)
            .putString(KEY_THREAD, threadName)
            .putString(KEY_STACKTRACE, stackTrace)
            .commit()
    }

    /**
     * Reads and clears any crash saved from the previous run, pushing lines
     * directly into [VpnRuntimeState] so the user can inspect them in Connection Log.
     * Returns true if a previous crash was found and restored.
     */
    fun restorePendingCrashToLog(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stack = prefs.getString(KEY_STACKTRACE, null) ?: return false
        val ts = prefs.getString(KEY_TIMESTAMP, "unknown") ?: "unknown"
        val thread = prefs.getString(KEY_THREAD, "unknown") ?: "unknown"

        prefs.edit()
            .remove(KEY_STACKTRACE)
            .remove(KEY_TIMESTAMP)
            .remove(KEY_THREAD)
            .apply()

        VpnRuntimeState.appendLog("WARN", "=== PREVIOUS CRASH DETECTED ($ts • thread=$thread) ===")
        stack.lineSequence()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .take(35)
            .forEach { line ->
                VpnRuntimeState.appendLog("WARN", line)
            }
        VpnRuntimeState.appendLog("WARN", "=== END CRASH TRACE ===")
        return true
    }
}
