package com.example.core.system

import android.os.SystemClock
import com.example.core.engine.IslandEventManager
import com.example.domain.model.IslandEvent
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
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
import java.util.Locale

enum class PomodoroPhase {
    NONE,
    FOCUS,
    BREAK,
}

data class InternalTimerSnapshot(
    val timerId: String = InternalTimerEngine.INTERNAL_TIMER_EVENT_ID,
    val active: Boolean = false,
    val label: String = "Timer",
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
    private val stateLock = Any()
    private val activeTimers = LinkedHashMap<String, InternalTimerSnapshot>()
    private var tickerJob: Job? = null
    private var tickerGeneration = 0L
    private var lastCountdownDurationSec: Long = 0L
    private var lastCountdownLabel: String = ""

    var onAutoDndChanged: ((Boolean) -> Unit)? = null

    private val _snapshot = MutableStateFlow(InternalTimerSnapshot())
    val snapshot: StateFlow<InternalTimerSnapshot> = _snapshot.asStateFlow()

    private val _snapshots = MutableStateFlow<List<InternalTimerSnapshot>>(emptyList())
    val snapshots: StateFlow<List<InternalTimerSnapshot>> = _snapshots.asStateFlow()

    private fun svc() = AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    fun startCountdown(durationSeconds: Long, label: String = "") {
        val safeDurationSec = durationSeconds.coerceAtLeast(1L)
        val resolvedLabel = label.ifBlank { svc().timerDefaultLabel }
        val totalMs = (safeDurationSec * 1000L).coerceAtLeast(1000L)
        val slotId: String
        val next: InternalTimerSnapshot
        val gen: Long
        var dndStillNeeded = false
        var dndChangedOff = false
        synchronized(stateLock) {
            lastCountdownDurationSec = safeDurationSec
            lastCountdownLabel = resolvedLabel
            slotId = allocateCountdownSlotIdLocked()
            val prevSlot = activeTimers[slotId]
            if (prevSlot?.pomodoroPhase == PomodoroPhase.FOCUS && prevSlot.autoDndEnabled) {
                dndChangedOff = true
            }
            next = InternalTimerSnapshot(
                timerId = slotId,
                active = true,
                label = resolvedLabel,
                isStopwatch = false,
                totalMs = totalMs,
                currentMs = totalMs,
                isRunning = true,
                finished = false,
                pomodoroPhase = PomodoroPhase.NONE,
            )
            activeTimers[slotId] = next
            dndStillNeeded = hasActiveFocusDndLocked()
            refreshStateFlowsLocked(preferredPrimaryId = slotId)
            gen = ++tickerGeneration
        }
        eventManager.updateLastTimerMetadata(safeDurationSec, resolvedLabel)
        if (dndChangedOff && !dndStillNeeded) {
            onAutoDndChanged?.invoke(false)
        }
        publishSnapshot(next, autoExpand = true)
        launchTickerLocked(gen)
    }

    fun repeatLastCountdown(): Boolean {
        val durationSec: Long
        val label: String
        synchronized(stateLock) {
            durationSec = lastCountdownDurationSec
            label = lastCountdownLabel
        }
        if (durationSec <= 0L) return false
        startCountdown(durationSeconds = durationSec, label = label)
        return true
    }

    fun startStopwatch(label: String = "") {
        val resolvedLabel = label.ifBlank { svc().stopwatchDefaultLabel }
        val next: InternalTimerSnapshot
        val gen: Long
        synchronized(stateLock) {
            next = InternalTimerSnapshot(
                timerId = INTERNAL_STOPWATCH_EVENT_ID,
                active = true,
                label = resolvedLabel,
                isStopwatch = true,
                totalMs = 0L,
                currentMs = 0L,
                isRunning = true,
                finished = false,
                pomodoroPhase = PomodoroPhase.NONE,
            )
            activeTimers[INTERNAL_STOPWATCH_EVENT_ID] = next
            refreshStateFlowsLocked(preferredPrimaryId = INTERNAL_STOPWATCH_EVENT_ID)
            gen = ++tickerGeneration
        }
        publishSnapshot(next, autoExpand = true)
        launchTickerLocked(gen)
    }

    fun startPomodoro(
        focusMinutes: Int = 25,
        breakMinutes: Int = 5,
        cycles: Int = 4,
        autoDnd: Boolean = true,
    ) {
        val safeFocus = focusMinutes.coerceIn(1, 90)
        val safeBreak = breakMinutes.coerceIn(1, 30)
        val safeCycles = cycles.coerceIn(1, 8)
        val totalMs = safeFocus * 60_000L
        val next: InternalTimerSnapshot
        val gen: Long
        var dndShouldEnable: Boolean? = null
        synchronized(stateLock) {
            val prev = activeTimers[INTERNAL_POMODORO_EVENT_ID]
            next = InternalTimerSnapshot(
                timerId = INTERNAL_POMODORO_EVENT_ID,
                active = true,
                label = formatPomodoroLabel(
                    phase = PomodoroPhase.FOCUS,
                    cycle = 1,
                    totalCycles = safeCycles,
                    language = eventManager.preferences.value.appLanguage,
                ),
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
            activeTimers[INTERNAL_POMODORO_EVENT_ID] = next
            dndShouldEnable = when {
                autoDnd -> true
                prev?.pomodoroPhase == PomodoroPhase.FOCUS && prev.autoDndEnabled -> false
                else -> null
            }
            refreshStateFlowsLocked(preferredPrimaryId = INTERNAL_POMODORO_EVENT_ID)
            gen = ++tickerGeneration
        }
        dndShouldEnable?.let { onAutoDndChanged?.invoke(it) }
        publishSnapshot(next, autoExpand = true)
        launchTickerLocked(gen)
    }

    fun skipPomodoroPhase(timerId: String? = null) {
        val targetId = synchronized(stateLock) {
            resolveTargetIdLocked(timerId ?: INTERNAL_POMODORO_EVENT_ID)
                ?: resolveTargetIdLocked(null)
        } ?: return
        val cur = synchronized(stateLock) { activeTimers[targetId] } ?: return
        if (!cur.active || cur.pomodoroPhase == PomodoroPhase.NONE) return
        advancePomodoroOrFinish(targetId)
    }

    fun togglePauseResume(timerId: String? = null) {
        var nextSnap: InternalTimerSnapshot? = null
        var dndActiveChange: Boolean? = null
        var launchGen: Long? = null
        synchronized(stateLock) {
            val targetId = resolveTargetIdLocked(timerId) ?: return
            val cur = activeTimers[targetId] ?: return
            if (!cur.active || cur.finished) return
            val nextRunning = !cur.isRunning
            val updated = cur.copy(isRunning = nextRunning)
            activeTimers[targetId] = updated
            nextSnap = updated
            if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.autoDndEnabled) {
                dndActiveChange = nextRunning
            }
            refreshStateFlowsLocked(preferredPrimaryId = targetId)
            if (activeTimers.values.any { it.active && it.isRunning && !it.finished }) {
                launchGen = ++tickerGeneration
            } else {
                tickerGeneration++
                tickerJob?.cancel()
            }
        }
        dndActiveChange?.let { onAutoDndChanged?.invoke(it) }
        nextSnap?.let { publishSnapshot(it, autoExpand = false) }
        launchGen?.let { launchTickerLocked(it) }
    }

    fun renameTimer(timerId: String, newLabel: String): Boolean {
        val clean = newLabel.trim().take(36)
        if (clean.isBlank()) return false
        var updatedSnap: InternalTimerSnapshot? = null
        var renamedAny = false
        synchronized(stateLock) {
            val targetId = if (timerId in activeTimers) timerId else resolveTargetIdLocked(timerId)
            val cur = targetId?.let { activeTimers[it] }
            if (cur != null && cur.active) {
                val updated = cur.copy(label = clean)
                activeTimers[targetId] = updated
                refreshStateFlowsLocked(preferredPrimaryId = targetId)
                updatedSnap = updated
                renamedAny = true
            }
            val finishedCur = finishedSnapshots[timerId]
            if (finishedCur != null) {
                finishedSnapshots[timerId] = finishedCur.copy(label = clean)
                renamedAny = true
            }
        }
        updatedSnap?.let { publishSnapshot(it, autoExpand = false) }
        val existingEvent = eventManager.state.value.activeEvents
            .firstOrNull { it.id == timerId } as? IslandEvent.TimerEvent
        if (existingEvent != null) {
            val nextEventLabel = if (existingEvent.isFinishedAlert) {
                svc().timerFinishedLabel(clean)
            } else {
                clean
            }
            eventManager.upsertEvent(existingEvent.copy(label = nextEventLabel), autoExpandIfAllowed = false)
            renamedAny = true
        }
        return renamedAny
    }

    fun snoozeFinishedTimer(
        timerId: String,
        extraSeconds: Long = 300L,
        fallbackLabel: String = "",
    ): Boolean {
        if (extraSeconds <= 0L) return false
        val prevFinished = synchronized(stateLock) { finishedSnapshots.remove(timerId) }
        stopTimer(timerId)
        eventManager.removeEvent(timerId)
        val label = prevFinished?.label?.takeIf { it.isNotBlank() }
            ?: fallbackLabel.trim().takeIf { it.isNotBlank() }
            ?: svc().timerDefaultLabel
        startCountdown(extraSeconds.coerceIn(1L, 3600L), label = label)
        return true
    }

    fun silenceFinishedTimer(timerId: String) {
        synchronized(stateLock) { finishedSnapshots.remove(timerId) }
        stopTimer(timerId)
        eventManager.removeEvent(timerId)
    }

    fun addTimeSeconds(extraSeconds: Long, timerId: String? = null) {
        if (extraSeconds <= 0L) return
        val extraMs = extraSeconds * 1000L
        val updated = synchronized(stateLock) {
            val targetId = resolveTargetIdLocked(timerId) ?: return
            val cur = activeTimers[targetId] ?: return
            if (!cur.active || cur.isStopwatch || cur.finished) return
            cur.copy(
                totalMs = cur.totalMs + extraMs,
                currentMs = cur.currentMs + extraMs,
            ).also {
                activeTimers[targetId] = it
                refreshStateFlowsLocked(preferredPrimaryId = targetId)
            }
        }
        publishSnapshot(updated, autoExpand = false)
    }

    fun stopTimer(timerId: String) {
        var disableDnd = false
        var shouldLaunchTicker = false
        var nextGen = 0L
        synchronized(stateLock) {
            finishedSnapshots.remove(timerId)
            val removed = activeTimers.remove(timerId) ?: return
            if (removed.pomodoroPhase == PomodoroPhase.FOCUS && removed.autoDndEnabled && !hasActiveFocusDndLocked()) {
                disableDnd = true
            }
            refreshStateFlowsLocked(preferredPrimaryId = null)
            val shouldKeepTicking = activeTimers.values.any { it.active && it.isRunning && !it.finished }
            if (!shouldKeepTicking) {
                tickerGeneration++
                tickerJob?.cancel()
            } else if (tickerJob?.isActive != true) {
                nextGen = ++tickerGeneration
                shouldLaunchTicker = true
            }
        }
        if (disableDnd) onAutoDndChanged?.invoke(false)
        eventManager.removeEvent(timerId)
        if (shouldLaunchTicker) {
            launchTickerLocked(nextGen)
        }
    }

    fun stopAndClear(timerId: String? = null) {
        if (timerId != null) {
            stopTimer(timerId)
            return
        }
        val removedIds: List<String>
        var disableDnd = false
        synchronized(stateLock) {
            removedIds = (activeTimers.keys + finishedSnapshots.keys).distinct()
            disableDnd = hasActiveFocusDndLocked()
            activeTimers.clear()
            finishedSnapshots.clear()
            tickerGeneration++
            tickerJob?.cancel()
            _snapshot.value = InternalTimerSnapshot()
            _snapshots.value = emptyList()
        }
        if (disableDnd) onAutoDndChanged?.invoke(false)
        (removedIds + ALL_TIMER_SLOT_IDS).distinct().forEach { id ->
            eventManager.removeEvent(id)
        }
    }

    private fun allocateCountdownSlotIdLocked(): String {
        val currentIds = activeTimers.keys
        val candidate = COUNTDOWN_SLOT_IDS.firstOrNull { id ->
            id !in currentIds || activeTimers[id]?.finished == true
        }
        if (candidate != null) return candidate

        // At capacity (4 timers): replace oldest finished or oldest countdown
        return activeTimers.entries.firstOrNull { !it.value.active || it.value.finished }?.key
            ?: COUNTDOWN_SLOT_IDS.firstOrNull { it in currentIds }
            ?: INTERNAL_TIMER_EVENT_ID
    }

    private fun resolveTargetIdLocked(timerId: String?): String? {
        if (timerId != null && timerId in activeTimers) return timerId
        val snapId = _snapshot.value.timerId
        if (snapId in activeTimers) return snapId
        return activeTimers.keys.firstOrNull()
    }

    private fun hasActiveFocusDndLocked(): Boolean = activeTimers.values.any {
        it.active && !it.finished && it.pomodoroPhase == PomodoroPhase.FOCUS && it.autoDndEnabled
    }

    private fun refreshStateFlowsLocked(preferredPrimaryId: String?) {
        val list = activeTimers.values.toList()
        _snapshots.value = list
        val primary = preferredPrimaryId?.let { activeTimers[it] }
            ?: activeTimers[_snapshot.value.timerId]
            ?: list.firstOrNull()
            ?: InternalTimerSnapshot()
        _snapshot.value = primary
    }

    private fun advancePomodoroOrFinish(timerId: String): Boolean {
        var nextSnapToPublish: InternalTimerSnapshot? = null
        var dndChange: Boolean? = null
        var nextGen: Long? = null
        var finishedSource: InternalTimerSnapshot? = null
        var advanced = false

        synchronized(stateLock) {
            val cur = activeTimers[timerId] ?: return false
            if (!cur.active) return false
            if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.pomodoroCycle < cur.pomodoroTotalCycles) {
                if (cur.autoDndEnabled) dndChange = false
                val breakMs = cur.pomodoroBreakMinutes * 60_000L
                val nextSnap = cur.copy(
                    label = formatPomodoroLabel(
                        phase = PomodoroPhase.BREAK,
                        cycle = cur.pomodoroCycle,
                        totalCycles = cur.pomodoroTotalCycles,
                        language = eventManager.preferences.value.appLanguage,
                    ),
                    totalMs = breakMs,
                    currentMs = breakMs,
                    isRunning = true,
                    finished = false,
                    pomodoroPhase = PomodoroPhase.BREAK,
                )
                activeTimers[timerId] = nextSnap
                refreshStateFlowsLocked(preferredPrimaryId = timerId)
                nextGen = ++tickerGeneration
                nextSnapToPublish = nextSnap
                advanced = true
            } else if (cur.pomodoroPhase == PomodoroPhase.BREAK && cur.pomodoroCycle + 1 <= cur.pomodoroTotalCycles) {
                val nextCycle = cur.pomodoroCycle + 1
                val focusMs = cur.pomodoroFocusMinutes * 60_000L
                val nextSnap = cur.copy(
                    label = formatPomodoroLabel(
                        phase = PomodoroPhase.FOCUS,
                        cycle = nextCycle,
                        totalCycles = cur.pomodoroTotalCycles,
                        language = eventManager.preferences.value.appLanguage,
                    ),
                    totalMs = focusMs,
                    currentMs = focusMs,
                    isRunning = true,
                    finished = false,
                    pomodoroPhase = PomodoroPhase.FOCUS,
                    pomodoroCycle = nextCycle,
                )
                activeTimers[timerId] = nextSnap
                if (cur.autoDndEnabled) dndChange = true
                refreshStateFlowsLocked(preferredPrimaryId = timerId)
                nextGen = ++tickerGeneration
                nextSnapToPublish = nextSnap
                advanced = true
            } else {
                finishedSource = cur
                activeTimers.remove(timerId)
                if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.autoDndEnabled && !hasActiveFocusDndLocked()) {
                    dndChange = false
                }
                refreshStateFlowsLocked(preferredPrimaryId = null)
                nextGen = if (activeTimers.values.any { it.active && it.isRunning && !it.finished }) {
                    if (tickerJob?.isActive != true) ++tickerGeneration else null
                } else {
                    tickerGeneration++
                    tickerJob?.cancel()
                    null
                }
            }
        }

        dndChange?.let { onAutoDndChanged?.invoke(it) }
        if (advanced) {
            nextSnapToPublish?.let { publishSnapshot(it, autoExpand = true) }
            nextGen?.let { launchTickerLocked(it) }
        } else {
            finishedSource?.let { publishFinishedEvent(it) }
            nextGen?.let { launchTickerLocked(it) }
        }
        return advanced
    }

    private fun finishTimersFromTicker(timerIds: List<String>, expectedGen: Long): List<InternalTimerSnapshot> {
        val finishedList = mutableListOf<InternalTimerSnapshot>()
        var disableDnd = false
        synchronized(stateLock) {
            if (expectedGen != tickerGeneration) return emptyList()
            timerIds.forEach { id ->
                val cur = activeTimers.remove(id) ?: return@forEach
                if (!cur.active || cur.finished) return@forEach
                finishedList += cur
                if (cur.pomodoroPhase == PomodoroPhase.FOCUS && cur.autoDndEnabled) {
                    disableDnd = true
                }
            }
            if (disableDnd && hasActiveFocusDndLocked()) {
                disableDnd = false
            }
            refreshStateFlowsLocked(preferredPrimaryId = null)
        }
        if (disableDnd) onAutoDndChanged?.invoke(false)
        return finishedList
    }

    private val finishedSnapshots = LinkedHashMap<String, InternalTimerSnapshot>()

    private fun publishFinishedEvent(cur: InternalTimerSnapshot) {
        val strings = svc()
        synchronized(stateLock) {
            finishedSnapshots[cur.timerId] = cur
        }
        val finishedLabel = if (cur.pomodoroTotalCycles > 0) {
            strings.pomodoroCompletedLabel(cur.pomodoroTotalCycles)
        } else {
            strings.timerFinishedLabel(cur.label)
        }
        eventManager.upsertEvent(
            IslandEvent.TimerEvent(
                id = cur.timerId,
                label = finishedLabel,
                isStopwatch = false,
                totalMs = cur.totalMs,
                currentMs = 0L,
                isRunning = false,
                isFinishedAlert = true,
                isExternal = false,
                isPersistent = true,
            ),
            autoExpandIfAllowed = true,
        )
    }

    private fun launchTickerLocked(generation: Long) {
        val job = scope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            val lastPublishedSecById = mutableMapOf<String, Long>()
            while (isActive) {
                delay(500L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastTick).coerceAtLeast(0L)
                lastTick = now

                val updatedToPublish = mutableListOf<InternalTimerSnapshot>()
                val reachedZeroPomodoroIds = mutableListOf<String>()
                val reachedZeroSimpleIds = mutableListOf<String>()
                var anyRunningLeft = false

                synchronized(stateLock) {
                    if (generation != tickerGeneration) return@launch
                    val ids = activeTimers.keys.toList()
                    ids.forEach { id ->
                        val cur = activeTimers[id] ?: return@forEach
                        if (!cur.active || !cur.isRunning || cur.finished) return@forEach
                        anyRunningLeft = true

                        if (cur.isStopwatch) {
                            val nextMs = cur.currentMs + delta
                            val updated = cur.copy(currentMs = nextMs)
                            activeTimers[id] = updated
                            val sec = nextMs / 1000L
                            if (lastPublishedSecById[id] != sec) {
                                lastPublishedSecById[id] = sec
                                updatedToPublish += updated
                            }
                        } else {
                            val remaining = (cur.currentMs - delta).coerceAtLeast(0L)
                            if (remaining == 0L) {
                                if (cur.pomodoroPhase != PomodoroPhase.NONE) {
                                    reachedZeroPomodoroIds += id
                                } else {
                                    reachedZeroSimpleIds += id
                                }
                            } else {
                                val updated = cur.copy(currentMs = remaining)
                                activeTimers[id] = updated
                                val sec = remaining / 1000L
                                if (lastPublishedSecById[id] != sec) {
                                    lastPublishedSecById[id] = sec
                                    updatedToPublish += updated
                                }
                            }
                        }
                    }
                    if (!anyRunningLeft) return@launch
                    if (updatedToPublish.isNotEmpty()) {
                        refreshStateFlowsLocked(preferredPrimaryId = null)
                    }
                }

                updatedToPublish.forEach { publishSnapshot(it, autoExpand = false) }
                if (reachedZeroSimpleIds.isNotEmpty()) {
                    finishTimersFromTicker(reachedZeroSimpleIds, generation).forEach { finished ->
                        publishFinishedEvent(finished)
                    }
                }
                reachedZeroPomodoroIds.forEach { id ->
                    advancePomodoroOrFinish(id)
                }
                val stillRunning = synchronized(stateLock) {
                    activeTimers.values.any { it.active && it.isRunning && !it.finished }
                }
                if (!stillRunning) break
            }
        }
        synchronized(stateLock) {
            if (generation == tickerGeneration) {
                tickerJob?.cancel()
                tickerJob = job
            } else {
                job.cancel()
            }
        }
    }

    private fun publishSnapshot(cur: InternalTimerSnapshot, autoExpand: Boolean) {
        if (!cur.active) return
        eventManager.upsertEvent(
            IslandEvent.TimerEvent(
                id = cur.timerId,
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
        const val INTERNAL_TIMER_2_EVENT_ID = "internal_timer_2"
        const val INTERNAL_TIMER_3_EVENT_ID = "internal_timer_3"
        const val INTERNAL_POMODORO_EVENT_ID = "internal_timer_pomodoro"
        const val INTERNAL_STOPWATCH_EVENT_ID = "internal_timer_stopwatch"
        const val MAX_CONCURRENT_TIMERS = 4

        private val COUNTDOWN_SLOT_IDS = listOf(
            INTERNAL_TIMER_EVENT_ID,
            INTERNAL_TIMER_2_EVENT_ID,
            INTERNAL_TIMER_3_EVENT_ID,
        )
        private val ALL_TIMER_SLOT_IDS = COUNTDOWN_SLOT_IDS +
            listOf(INTERNAL_POMODORO_EVENT_ID, INTERNAL_STOPWATCH_EVENT_ID)

        fun isInternalTimerEventId(id: String): Boolean = id.startsWith("internal_timer_")

        fun formatPomodoroLabel(
            phase: PomodoroPhase,
            cycle: Int,
            totalCycles: Int,
            language: AppLanguage = AppLanguage.ENGLISH,
        ): String {
            val strings = AppStringsCatalog.forLanguage(language).service
            return when (phase) {
                PomodoroPhase.FOCUS -> strings.pomodoroFocusLabel(cycle, totalCycles)
                PomodoroPhase.BREAK -> strings.pomodoroBreakLabel(cycle, totalCycles)
                PomodoroPhase.NONE -> "Pomodoro"
            }
        }

        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }
    }
}
