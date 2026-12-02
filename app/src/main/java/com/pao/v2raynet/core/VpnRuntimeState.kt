package com.pao.v2raynet.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TunnelState(val label: String) {
    DISCONNECTED("DISCONNECTED"),
    CONNECTING("CONNECTING..."),
    CONNECTED("CONNECTED")
}

data class LogEntry(
    val timestamp: String,
    val level: String,
    val message: String
)

data class TrafficSnapshot(
    val totalDownBytes: Long = 0L,
    val totalUpBytes: Long = 0L,
    val speedDownBps: Long = 0L,
    val speedUpBps: Long = 0L
)

/**
 * Process-wide reactive bridge between PaoVpnService and Jetpack Compose UI.
 */
object VpnRuntimeState {

    private val _tunnelState = MutableStateFlow(TunnelState.DISCONNECTED)
    val tunnelState: StateFlow<TunnelState> = _tunnelState.asStateFlow()

    private val _traffic = MutableStateFlow(TrafficSnapshot())
    val traffic: StateFlow<TrafficSnapshot> = _traffic.asStateFlow()

    private val _logs = MutableStateFlow(
        listOf(
            LogEntry(now(), "INFO", "PAO V2Ray NET Engine ready • Waiting for connection")
        )
    )
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    fun setState(state: TunnelState) {
        _tunnelState.value = state
        if (state == TunnelState.DISCONNECTED) {
            _traffic.update { it.copy(speedDownBps = 0L, speedUpBps = 0L) }
        }
    }

    fun resetTraffic() {
        _traffic.value = TrafficSnapshot()
    }

    fun updateTraffic(totalDown: Long, totalUp: Long, downBps: Long, upBps: Long) {
        _traffic.value = TrafficSnapshot(
            totalDownBytes = totalDown,
            totalUpBytes = totalUp,
            speedDownBps = downBps,
            speedUpBps = upBps
        )
    }

    fun appendLog(level: String, message: String) {
        _logs.update { current ->
            (current + LogEntry(now(), level, message)).takeLast(150)
        }
    }

    fun clearLogs() {
        _logs.value = listOf(LogEntry(now(), "INFO", "Log buffer cleared"))
    }

    private fun now(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
