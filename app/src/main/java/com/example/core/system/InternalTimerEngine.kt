package com.example.core.system

import android.os.SystemClock
import com.example.core.engine.IslandEventManager
import com.example.domain.model.IslandEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class InternalTimerSnapshot(
    val active: Boolean = false,
    val label: String = "Temporizador",
    val isStopwatch: Boolean = false,
    val totalMs: Long = 0L,
    val currentMs: Long = 0L,
    val isRunning: Boolean = false,
    val finished: Boolean = false,
)

class InternalTimerEngine(
    private val eventManager: IslandEventManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null

    private val _snapshot = MutableStateFlow(InternalTimerSnapshot())
    val snapshot: StateFlow<InternalTimerSnapshot> = _snapshot.asStateFlow()

    fun startCountdown(durationSeconds: Long, label: String = "Temporizador") {
        val totalMs = (durationSeconds * 1000L).coerceAtLeast(1000L)
        _snapshot.value = InternalTimerSnapshot(
            active = true,
            label = label,
            isStopwatch = false,
            totalMs = totalMs,
            currentMs = totalMs,
            isRunning = true,
            finished = false,
        )
        publishEvent(autoExpand = true)
        launchTicker()
    }

    fun startStopwatch(label: String = "Cronómetro") {
        _snapshot.value = InternalTimerSnapshot(
            active = true,
            label = label,
            isStopwatch = true,
            totalMs = 0L,
            currentMs = 0L,
            isRunning = true,
            finished = false,
        )
        publishEvent(autoExpand = true)
        launchTicker()
    }

    fun togglePauseResume() {
        val cur = _snapshot.value
        if (!cur.active || cur.finished) return
        val nextRunning = !cur.isRunning
        _snapshot.value = cur.copy(isRunning = nextRunning)
        if (nextRunning) {
            launchTicker()
        } else {
            tickerJob?.cancel()
        }
        publishEvent(autoExpand = false)
    }

    fun addTimeSeconds(extraSeconds: Long) {
        val cur = _snapshot.value
        if (!cur.active || cur.isStopwatch || cur.finished || extraSeconds <= 0L) return
        val extraMs = extraSeconds * 1000L
        _snapshot.value = cur.copy(
            totalMs = cur.totalMs + extraMs,
            currentMs = cur.currentMs + extraMs,
        )
        publishEvent(autoExpand = false)
    }

    fun stopAndClear() {
        tickerJob?.cancel()
        _snapshot.value = InternalTimerSnapshot()
        eventManager.removeEvent(INTERNAL_TIMER_EVENT_ID)
    }

    private fun launchTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            var lastPublishedSec = -1L
            while (isActive) {
                delay(500L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastTick).coerceAtLeast(0L)
                lastTick = now

                val cur = _snapshot.value
                if (!cur.active || !cur.isRunning) break

                if (cur.isStopwatch) {
                    val nextMs = cur.currentMs + delta
                    _snapshot.value = cur.copy(currentMs = nextMs)
                    val sec = nextMs / 1000L
                    if (sec != lastPublishedSec) {
                        lastPublishedSec = sec
                        publishEvent(autoExpand = false)
                    }
                } else {
                    val remaining = (cur.currentMs - delta).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        _snapshot.value = cur.copy(currentMs = 0L, isRunning = false, finished = true)
                        eventManager.upsertEvent(
                            IslandEvent.TimerEvent(
                                id = INTERNAL_TIMER_EVENT_ID,
                                label = "${cur.label} • Finalizado",
                                isStopwatch = false,
                                totalMs = cur.totalMs,
                                currentMs = 0L,
                                isRunning = false,
                                isExternal = false,
                                isPersistent = false,
                            ),
                            autoExpandIfAllowed = true,
                            transientTimeoutSec = 8,
                        )
                        break
                    } else {
                        _snapshot.value = cur.copy(currentMs = remaining)
                        val sec = remaining / 1000L
                        if (sec != lastPublishedSec) {
                            lastPublishedSec = sec
                            publishEvent(autoExpand = false)
                        }
                    }
                }
            }
        }
    }

    private fun publishEvent(autoExpand: Boolean) {
        val cur = _snapshot.value
        if (!cur.active) return
        eventManager.upsertEvent(
            IslandEvent.TimerEvent(
                id = INTERNAL_TIMER_EVENT_ID,
                label = cur.label,
                isStopwatch = cur.isStopwatch,
                totalMs = cur.totalMs,
                currentMs = cur.currentMs,
                isRunning = cur.isRunning,
                isExternal = false,
                isPersistent = true,
            ),
            autoExpandIfAllowed = autoExpand,
        )
    }

    companion object {
        const val INTERNAL_TIMER_EVENT_ID = "internal_timer_active"

        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
    }
}
