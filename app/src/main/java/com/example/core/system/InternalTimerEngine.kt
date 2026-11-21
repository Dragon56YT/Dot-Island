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

enum class PomodoroPhase {
    NONE,
    FOCUS,
    BREAK,
}

data class InternalTimerSnapshot(
    val active: Boolean = false,
    val label: String = "Temporizador",
    val isStopwatch: Boolean = false,
    val totalMs: Long = 0L,
    val currentMs: Long = 0L,
    val isRunning: Boolean = false,
    val finished: Boolean = false,
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.NONE,
    val pomodoroCycle: Int = 0,
    val pomodoroTotalCycles: Int = 0,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val autoDndEnabled: Boolean = false,
)

class InternalTimerEngine(
    private val eventManager: IslandEventManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null

    var onAutoDndChanged: ((Boolean) -> Unit)? = null

    private val _snapshot = MutableStateFlow(InternalTimerSnapshot())
    val snapshot: StateFlow<InternalTimerSnapshot> = _snapshot.asStateFlow()

    fun startCountdown(durationSeconds: Long, label: String = "Temporizador") {
        deactivatePomodoroDndIfNeeded(_snapshot.value)
        val totalMs = (durationSeconds * 1000L).coerceAtLeast(1000L)
        _snapshot.value = InternalTimerSnapshot(
            active = true,
            label = label,
            isStopwatch = false,
            totalMs = totalMs,
            currentMs = totalMs,
            isRunning = true,
            finished = false,
            pomodoroPhase = PomodoroPhase.NONE,
        )
        publishEvent(autoExpand = true)
        launchTicker()
    }

    fun startStopwatch(label: String = "Cronómetro") {
        deactivatePomodoroDndIfNeeded(_snapshot.value)
        _snapshot.value = InternalTimerSnapshot(
            active = true,
            label = label,
            isStopwatch = true,
            totalMs = 0L,
            currentMs = 0L,
            isRunning = true,
            finished = false,
            pomodoroPhase = PomodoroPhase.NONE,
        )
        publishEvent(autoExpand = true)
        launchTicker()
    }

    fun startPomodoro(
        focusMinutes: Int = 25,
        breakMinutes: Int = 5,
        cycles: Int = 4,
        autoDnd: Boolean = true,
    ) {
        if (!autoDnd) {
            deactivatePomodoroDndIfNeeded(_snapshot.value)
        }
        val safeFocus = focusMinutes.coerceIn(1, 90)
        val safeBreak = breakMinutes.coerceIn(1, 30)
        val safeCycles = cycles.coerceIn(1, 8)
        val totalMs = safeFocus * 60_000L
        _snapshot.value = InternalTimerSnapshot(
            active = true,
            label = formatPomodoroLabel(PomodoroPhase.FOCUS, 1, safeCycles),
            isStopwatch = false,
            totalMs = totalMs,
            currentMs = totalMs,
            isRunning = true,
            finished = false,
            pomodoroPhase = PomodoroPhase.FOCUS,
            pomodoroCycle = 1,
            pomodoroTotalCycles = safeCycles,
            pomodoroFocusMinutes = safeFocus,
            pomodoroBreakMinutes = safeBreak,
            autoDndEnabled = autoDnd,
        )
        if (autoDnd) {
            onAutoDndChanged?.invoke(true)
        }
        publishEvent(autoExpand = true)
        launchTicker()
    }

    fun skipPomodoroPhase() {
        val cur = _snapshot.value
        if (!cur.active || cur.pomodoroPhase == PomodoroPhase.NONE) return
        advancePomodoroOrFinish(cur)
    }

    fun togglePauseResume() {
        val cur = _snapshot.value
        if (!cur.active || cur.finished) return
        val nextRunning = !cur.isRunning
        _snapshot.value = cur.copy(isRunning = nextRunning)
        if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.autoDndEnabled) {
            onAutoDndChanged?.invoke(nextRunning)
        }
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
        val prev = _snapshot.value
        tickerJob?.cancel()
        deactivatePomodoroDndIfNeeded(prev)
        _snapshot.value = InternalTimerSnapshot()
        eventManager.removeEvent(INTERNAL_TIMER_EVENT_ID)
    }

    private fun deactivatePomodoroDndIfNeeded(prev: InternalTimerSnapshot) {
        if (prev.pomodoroPhase == PomodoroPhase.FOCUS && prev.autoDndEnabled) {
            onAutoDndChanged?.invoke(false)
        }
    }

    private fun advancePomodoroOrFinish(cur: InternalTimerSnapshot): Boolean {
        if (cur.pomodoroPhase == PomodoroPhase.FOCUS) {
            if (cur.pomodoroCycle < cur.pomodoroTotalCycles) {
                if (cur.autoDndEnabled) {
                    onAutoDndChanged?.invoke(false)
                }
                val breakMs = cur.pomodoroBreakMinutes * 60_000L
                val nextSnap = cur.copy(
                    label = formatPomodoroLabel(PomodoroPhase.BREAK, cur.pomodoroCycle, cur.pomodoroTotalCycles),
                    totalMs = breakMs,
                    currentMs = breakMs,
                    isRunning = true,
                    finished = false,
                    pomodoroPhase = PomodoroPhase.BREAK,
                )
                _snapshot.value = nextSnap
                publishEvent(autoExpand = true)
                launchTicker()
                return true
            }
        } else if (cur.pomodoroPhase == PomodoroPhase.BREAK) {
            val nextCycle = cur.pomodoroCycle + 1
            if (nextCycle <= cur.pomodoroTotalCycles) {
                val focusMs = cur.pomodoroFocusMinutes * 60_000L
                val nextSnap = cur.copy(
                    label = formatPomodoroLabel(PomodoroPhase.FOCUS, nextCycle, cur.pomodoroTotalCycles),
                    totalMs = focusMs,
                    currentMs = focusMs,
                    isRunning = true,
                    finished = false,
                    pomodoroPhase = PomodoroPhase.FOCUS,
                    pomodoroCycle = nextCycle,
                )
                _snapshot.value = nextSnap
                if (cur.autoDndEnabled) {
                    onAutoDndChanged?.invoke(true)
                }
                publishEvent(autoExpand = true)
                launchTicker()
                return true
            }
        }
        finishTimer(cur)
        return false
    }

    private fun finishTimer(cur: InternalTimerSnapshot) {
        if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.autoDndEnabled) {
            onAutoDndChanged?.invoke(false)
        }
        _snapshot.value = cur.copy(
            currentMs = 0L,
            isRunning = false,
            finished = true,
            pomodoroPhase = PomodoroPhase.NONE,
        )
        val finishedLabel = if (cur.pomodoroTotalCycles > 0) {
            "Pomodoro completado (${cur.pomodoroTotalCycles}/${cur.pomodoroTotalCycles})"
        } else {
            "${cur.label} • Finalizado"
        }
        eventManager.upsertEvent(
            IslandEvent.TimerEvent(
                id = INTERNAL_TIMER_EVENT_ID,
                label = finishedLabel,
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
                        if (cur.pomodoroPhase != PomodoroPhase.NONE) {
                            advancePomodoroOrFinish(cur)
                        } else {
                            finishTimer(cur)
                        }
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

        fun formatPomodoroLabel(phase: PomodoroPhase, cycle: Int, totalCycles: Int): String = when (phase) {
            PomodoroPhase.FOCUS -> "Focus $cycle/$totalCycles"
            PomodoroPhase.BREAK -> "Descanso $cycle/$totalCycles"
            PomodoroPhase.NONE -> "Pomodoro"
        }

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
