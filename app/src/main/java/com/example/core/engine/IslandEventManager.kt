package com.example.core.engine

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.example.MainActivity
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TurnDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IslandEventManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _preferences = MutableStateFlow(IslandPreferences())
    val preferences: StateFlow<IslandPreferences> = _preferences.asStateFlow()

    private val _state = MutableStateFlow(IslandState())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val transientExpiryJobs = mutableMapOf<String, Job>()
    private var autoCollapseJob: Job? = null
    private var demoTickerJob: Job? = null
    private var lastAutoExpandAtMs: Long = -10_000L

    private var lastPriorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY
    private var lastIslandEnabled: Boolean? = null

    init {
        scope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _preferences.value = prefs
                if (prefs.priorityOrder != lastPriorityOrder) {
                    lastPriorityOrder = prefs.priorityOrder
                    reSortEvents(prefs.priorityOrder)
                }
                if (prefs.blockedNotificationPackages.isNotEmpty()) {
                    purgeBlockedNotifications(prefs.blockedNotificationPackages)
                }
                if (lastIslandEnabled == true && !prefs.islandEnabled && _state.value.stage != IslandStage.COMPACT) {
                    collapseToCompact()
                }
                lastIslandEnabled = prefs.islandEnabled
            }
        }
    }

    fun upsertEvent(
        event: IslandEvent,
        autoExpandIfAllowed: Boolean = true,
        transientTimeoutSec: Int? = null,
    ) {
        val prefs = _preferences.value
        val previousPrimaryId = _state.value.primaryEvent?.id
        val wasPresent = _state.value.activeEvents.any { it.id == event.id }

        _state.update { current ->
            val existingIdx = current.activeEvents.indexOfFirst { it.id == event.id }
            val updatedList = if (existingIdx >= 0 && current.activeEvents[existingIdx].category == event.category) {
                // In-place update preserves sort stability and avoids re-sorting on every 1s media/timer tick
                current.activeEvents.toMutableList().apply { set(existingIdx, event) }
            } else {
                val filtered = if (existingIdx >= 0) current.activeEvents.filterNot { it.id == event.id } else current.activeEvents
                val sorted = sortByPriority(filtered + event, prefs.priorityOrder)
                enforceMaxActiveEvents(sorted, protectId = event.id)
            }

            val currentSelectedEvent = updatedList.firstOrNull { it.id == current.selectedEventId }
            val topEvent = updatedList.firstOrNull()
            val newEventOutranksSelected = if (!wasPresent && topEvent != null && currentSelectedEvent != null) {
                priorityIndex(topEvent.category, prefs.priorityOrder) <
                    priorityIndex(currentSelectedEvent.category, prefs.priorityOrder)
            } else {
                false
            }
            val nextSelectedId = when {
                currentSelectedEvent == null -> topEvent?.id
                newEventOutranksSelected -> topEvent?.id
                else -> current.selectedEventId
            }
            current.copy(
                activeEvents = updatedList,
                selectedEventId = nextSelectedId,
            )
        }

        // Schedule auto-expiry for non-persistent events
        transientExpiryJobs[event.id]?.cancel()
        if (!event.isPersistent) {
            val ttlSec = transientTimeoutSec ?: prefs.notificationDurationSec
            transientExpiryJobs[event.id] = scope.launch {
                delay(ttlSec * 1000L)
                removeEvent(event.id)
            }
        } else {
            transientExpiryJobs.remove(event.id)
        }

        // Anti-flap auto-expansion logic
        val now = SystemClock.elapsedRealtime()
        val isNewOrPriorityUpgrade = !wasPresent || (_state.value.primaryEvent?.id == event.id && previousPrimaryId != event.id)
        if (autoExpandIfAllowed && prefs.autoExpandOnEvent && isNewOrPriorityUpgrade) {
            val currentStage = _state.value.stage
            if (currentStage == IslandStage.COMPACT && (now - lastAutoExpandAtMs > 900L || event.category == IslandEventCategory.CALL)) {
                lastAutoExpandAtMs = now
                setStage(IslandStage.AUTO_EXPANDED, scheduleCollapse = true)
            } else if (currentStage == IslandStage.AUTO_EXPANDED) {
                scheduleAutoCollapse()
            }
        }

        if (event.isDemo) {
            ensureDemoTickerRunning()
        }
    }

    fun removeEvent(eventId: String) {
        transientExpiryJobs.remove(eventId)?.cancel()
        _state.update { current ->
            if (current.activeEvents.none { it.id == eventId }) return@update current
            val remaining = current.activeEvents.filterNot { it.id == eventId }
            val nextSelected = if (current.selectedEventId == eventId) {
                remaining.firstOrNull()?.id
            } else {
                current.selectedEventId
            }
            val nextStage = if (remaining.isEmpty() && current.stage != IslandStage.FULL_PANEL) {
                IslandStage.COMPACT
            } else {
                current.stage
            }
            current.copy(
                activeEvents = remaining,
                selectedEventId = nextSelected,
                stage = nextStage,
            )
        }
        if (!hasTickableDemoEvent(_state.value.activeEvents)) {
            demoTickerJob?.cancel()
            demoTickerJob = null
        }
    }

    fun removeEventsByPrefix(prefix: String) {
        val ids = _state.value.activeEvents.filter { it.id.startsWith(prefix) }.map { it.id }
        ids.forEach { removeEvent(it) }
    }

    fun reconcileActiveNotifications(activeSbnKeys: Set<String>) {
        val trackedPrefixes = listOf("notif_", "call_", "nav_", "ext_timer_", "sys_")
        val staleIds = _state.value.activeEvents.mapNotNull { ev ->
            if (ev.isDemo) return@mapNotNull null
            val prefix = trackedPrefixes.firstOrNull { ev.id.startsWith(it) } ?: return@mapNotNull null
            // Keep internal system events like sys_ringer / sys_dnd / sys_usb / sys_flashlight
            if (prefix == "sys_" && ev.id in SYSTEM_INTERNAL_IDS) return@mapNotNull null
            val key = ev.id.removePrefix(prefix)
            if (key !in activeSbnKeys) ev.id else null
        }
        staleIds.forEach { removeEvent(it) }
    }

    private fun purgeBlockedNotifications(blockedPackages: Set<String>) {
        val blockedIds = _state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .filter { !it.isDemo && it.packageName in blockedPackages }
            .map { it.id }
        blockedIds.forEach { removeEvent(it) }
    }

    private fun enforceMaxActiveEvents(sorted: List<IslandEvent>, protectId: String): List<IslandEvent> {
        if (sorted.size <= MAX_ACTIVE_EVENTS) return sorted
        val mutable = sorted.toMutableList()
        while (mutable.size > MAX_ACTIVE_EVENTS) {
            val victimIdx = mutable.indexOfLast { !it.isPersistent && it.id != protectId }
                .takeIf { it >= 0 }
                ?: mutable.indexOfLast { it.id != protectId }
                .takeIf { it >= 0 }
                ?: break
            val victim = mutable.removeAt(victimIdx)
            transientExpiryJobs.remove(victim.id)?.cancel()
        }
        return mutable
    }

    fun updateBatteryMeta(level: Int, isCharging: Boolean) {
        _state.update { it.copy(batteryLevel = level, isCharging = isCharging) }
    }

    fun updateTorchState(isOn: Boolean) {
        _state.update { it.copy(isTorchOn = isOn) }
    }

    fun setScreenInteractive(interactive: Boolean) {
        _state.update { it.copy(isScreenInteractive = interactive) }
    }

    fun muteNotificationPackage(packageName: String) {
        if (packageName.isBlank() || packageName == context.packageName) return
        scope.launch {
            preferencesRepository.setAppNotificationEnabled(packageName, enabled = false)
        }
        val toRemove = _state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .filter { it.packageName == packageName }
            .map { it.id }
        toRemove.forEach { removeEvent(it) }
    }

    fun seekDemoMedia(fraction: Float) {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_media" } as? IslandEvent.MediaEvent ?: return
        if (current.durationMs <= 0L) return
        val newPos = (current.durationMs * fraction.coerceIn(0f, 1f)).toLong()
        upsertEvent(current.copy(positionMs = newPos), autoExpandIfAllowed = false)
    }

    fun selectEvent(eventId: String) {
        _state.update { current ->
            if (current.activeEvents.any { it.id == eventId }) {
                current.copy(selectedEventId = eventId)
            } else {
                current
            }
        }
        if (_state.value.stage == IslandStage.AUTO_EXPANDED || _state.value.stage == IslandStage.INTERACTIVE_EXPANDED) {
            scheduleAutoCollapse()
        }
    }

    fun cycleNextEvent() {
        val events = _state.value.activeEvents
        if (events.size <= 1) return
        val currentId = _state.value.primaryEvent?.id
        val idx = events.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = events[(idx + 1) % events.size]
        selectEvent(next.id)
    }

    fun cyclePreviousEvent() {
        val events = _state.value.activeEvents
        if (events.size <= 1) return
        val currentId = _state.value.primaryEvent?.id
        val idx = events.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val prev = events[(idx - 1 + events.size) % events.size]
        selectEvent(prev.id)
    }

    fun expandOneStep() {
        when (_state.value.stage) {
            IslandStage.COMPACT -> {
                if (_state.value.activeEvents.isEmpty()) {
                    setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
                } else {
                    setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                }
            }
            IslandStage.AUTO_EXPANDED -> setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
            IslandStage.INTERACTIVE_EXPANDED -> setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
            IslandStage.FULL_PANEL -> Unit
        }
    }

    fun onIslandTap() {
        val current = _state.value
        val prefs = _preferences.value
        when (current.stage) {
            IslandStage.COMPACT -> {
                if (current.activeEvents.isEmpty()) {
                    setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
                } else {
                    when (prefs.tapAction) {
                        IslandTapAction.EXPAND_INTERACTIVE -> setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                        IslandTapAction.OPEN_FULL_PANEL -> setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
                        IslandTapAction.OPEN_SOURCE_APP -> launchEventIntent(current.primaryEvent)
                    }
                }
            }
            IslandStage.AUTO_EXPANDED -> {
                setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
            }
            IslandStage.INTERACTIVE_EXPANDED -> {
                setStage(IslandStage.COMPACT, scheduleCollapse = false)
            }
            IslandStage.FULL_PANEL -> {
                setStage(IslandStage.COMPACT, scheduleCollapse = false)
            }
        }
    }

    fun onIslandLongPress() {
        val current = _state.value
        val prefs = _preferences.value
        when (prefs.longPressAction) {
            IslandLongPressAction.OPEN_FULL_PANEL -> {
                val target = if (current.stage == IslandStage.FULL_PANEL) IslandStage.COMPACT else IslandStage.FULL_PANEL
                setStage(target, scheduleCollapse = false)
            }
            IslandLongPressAction.DISMISS_EVENT -> {
                current.primaryEvent?.let { ev ->
                    if (!ev.isPersistent || ev.isDemo) {
                        removeEvent(ev.id)
                    } else {
                        setStage(IslandStage.COMPACT, scheduleCollapse = false)
                    }
                }
            }
            IslandLongPressAction.OPEN_DOT_ISLAND_APP -> {
                openDotIslandApp()
                setStage(IslandStage.COMPACT, scheduleCollapse = false)
            }
        }
    }

    fun setStage(stage: IslandStage, scheduleCollapse: Boolean = stage == IslandStage.AUTO_EXPANDED || stage == IslandStage.INTERACTIVE_EXPANDED) {
        autoCollapseJob?.cancel()
        _state.update { it.copy(stage = stage) }
        if (scheduleCollapse) {
            scheduleAutoCollapse()
        }
    }

    fun collapseToCompact() {
        setStage(IslandStage.COMPACT, scheduleCollapse = false)
    }

    fun launchEventIntent(event: IslandEvent?) {
        var launched = false
        val pendingIntent = event?.contentIntent
        if (pendingIntent != null) {
            launched = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                        )
                    pendingIntent.send(context, 0, null, null, null, null, options.toBundle())
                } else {
                    pendingIntent.send()
                }
            }.isSuccess
        }

        if (!launched) {
            val sourcePackage = when (event) {
                is IslandEvent.MediaEvent -> event.packageName
                is IslandEvent.NotificationEvent -> event.packageName
                is IslandEvent.CallEvent -> event.packageName
                is IslandEvent.NavigationEvent -> event.packageName
                is IslandEvent.TimerEvent -> event.packageName
                else -> null
            }
            if (!sourcePackage.isNullOrBlank() && sourcePackage != context.packageName) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(sourcePackage)?.apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                }
                if (launchIntent != null) {
                    launched = runCatching { context.startActivity(launchIntent) }.isSuccess
                }
            }
        }

        if (!launched && (event == null || event.isDemo)) {
            openDotIslandApp()
        }
        collapseToCompact()
    }

    fun openDotIslandApp() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun scheduleAutoCollapse() {
        autoCollapseJob?.cancel()
        val collapseSec = _preferences.value.autoCollapseSec.coerceIn(3, 25)
        autoCollapseJob = scope.launch {
            delay(collapseSec * 1000L)
            val currentStage = _state.value.stage
            if (currentStage == IslandStage.AUTO_EXPANDED || currentStage == IslandStage.INTERACTIVE_EXPANDED) {
                _state.update { it.copy(stage = IslandStage.COMPACT) }
            }
        }
    }

    private fun reSortEvents(order: List<IslandEventCategory>) {
        _state.update { current ->
            current.copy(activeEvents = sortByPriority(current.activeEvents, order))
        }
    }

    private fun priorityIndex(category: IslandEventCategory, order: List<IslandEventCategory>): Int {
        val idx = order.indexOf(category)
        return if (idx >= 0) idx else Int.MAX_VALUE
    }

    private fun sortByPriority(events: List<IslandEvent>, order: List<IslandEventCategory>): List<IslandEvent> {
        return events.sortedWith(
            compareBy<IslandEvent> { priorityIndex(it.category, order) }
                .thenByDescending { it.timestampMs }
        )
    }

    // --- Visual Demo Mode Sandbox (Clearly tagged isDemo = true) ---

    fun triggerDemoScenario(scenario: DemoScenario) {
        when (scenario) {
            DemoScenario.MUSIC -> upsertEvent(
                IslandEvent.MediaEvent(
                    id = "demo_media",
                    title = "Glyph Resonance (OS 5)",
                    artist = "Nothing Audio Lab",
                    album = "Phone (3a) Sessions",
                    isPlaying = true,
                    positionMs = 74_000L,
                    durationMs = 212_000L,
                    packageName = context.packageName,
                    isDemo = true,
                ),
            )
            DemoScenario.CALL -> upsertEvent(
                IslandEvent.CallEvent(
                    id = "demo_call",
                    callerName = "Carl Pei",
                    subtitle = "Llamada entrante • HD Voice",
                    callState = CallState.RINGING,
                    startedAtElapsedMs = SystemClock.elapsedRealtime(),
                    appName = "Teléfono",
                    isDemo = true,
                ),
            )
            DemoScenario.NAVIGATION -> upsertEvent(
                IslandEvent.NavigationEvent(
                    id = "demo_nav",
                    instruction = "Gira a la derecha en Gran Vía",
                    distanceText = "180 m",
                    etaText = "12 min • 4.2 km",
                    turnDirection = TurnDirection.RIGHT,
                    appName = "Maps",
                    isDemo = true,
                ),
            )
            DemoScenario.NOTIFICATION -> upsertEvent(
                IslandEvent.NotificationEvent(
                    id = "demo_notif",
                    packageName = context.packageName,
                    appName = "Mensajes",
                    sender = "Elena Martín",
                    message = "¿Probamos las animaciones Ultra de Dot Island?",
                    isMessaging = true,
                    isDemo = true,
                ),
            )
            DemoScenario.BLUETOOTH -> upsertEvent(
                IslandEvent.BluetoothEvent(
                    id = "demo_bt",
                    deviceName = "Nothing Ear (a)",
                    deviceKind = BluetoothDeviceKind.EARBUDS,
                    isConnected = true,
                    batteryPercent = 88,
                    isDemo = true,
                ),
            )
            DemoScenario.CHARGING -> upsertEvent(
                IslandEvent.BatteryEvent(
                    id = "demo_battery",
                    levelPercent = 84,
                    isCharging = true,
                    isFastCharging = true,
                    isFull = false,
                    temperatureC = 31.5f,
                    isDemo = true,
                ),
            )
            DemoScenario.TIMER -> upsertEvent(
                IslandEvent.TimerEvent(
                    id = "demo_timer",
                    label = "Focus 15m",
                    isStopwatch = false,
                    totalMs = 900_000L,
                    currentMs = 428_000L,
                    isRunning = true,
                    isDemo = true,
                ),
            )
            DemoScenario.RECORDING -> upsertEvent(
                IslandEvent.RecordingEvent(
                    id = "demo_rec",
                    label = "Nota de voz",
                    elapsedMs = 24_000L,
                    isRecording = true,
                    isPaused = false,
                    amplitude = 0.72f,
                    isDemo = true,
                ),
            )
            DemoScenario.POMODORO -> upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "demo_extra",
                    kind = SystemExtraKind.FOCUS_POMODORO,
                    title = "Sesión Deep Work",
                    subtitle = "Bloque 2/4 • Sin distracciones",
                    progress = 0.65f,
                    isDemo = true,
                ),
            )
        }
    }

    fun toggleDemoMediaPlayback() {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_media" } as? IslandEvent.MediaEvent ?: return
        upsertEvent(current.copy(isPlaying = !current.isPlaying), autoExpandIfAllowed = false)
    }

    fun toggleDemoRecordingPause() {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_rec" } as? IslandEvent.RecordingEvent ?: return
        upsertEvent(current.copy(isPaused = !current.isPaused), autoExpandIfAllowed = false)
    }

    fun answerDemoCall() {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_call" } as? IslandEvent.CallEvent ?: return
        upsertEvent(
            current.copy(
                callState = CallState.ACTIVE,
                subtitle = "En curso • 00:01",
                startedAtElapsedMs = SystemClock.elapsedRealtime(),
            ),
            autoExpandIfAllowed = false,
        )
    }

    fun clearDemoEvents() {
        demoTickerJob?.cancel()
        demoTickerJob = null
        val demoIds = _state.value.activeEvents.filter { it.isDemo }.map { it.id }
        demoIds.forEach { removeEvent(it) }
    }

    private fun hasTickableDemoEvent(events: List<IslandEvent>): Boolean = events.any { ev ->
        (ev.id == "demo_timer" && ev is IslandEvent.TimerEvent && ev.isRunning) ||
            (ev.id == "demo_rec" && ev is IslandEvent.RecordingEvent && !ev.isPaused) ||
            (ev.id == "demo_media" && ev is IslandEvent.MediaEvent && ev.isPlaying)
    }

    private fun ensureDemoTickerRunning() {
        if (!hasTickableDemoEvent(_state.value.activeEvents)) {
            demoTickerJob?.cancel()
            demoTickerJob = null
            return
        }
        if (demoTickerJob?.isActive == true) return
        demoTickerJob = scope.launch {
            var tickCount = 0
            while (true) {
                delay(1000L)
                if (!_state.value.isScreenInteractive) continue
                tickCount++
                val currentEvents = _state.value.activeEvents
                if (!hasTickableDemoEvent(currentEvents)) break

                var timerFinished = false
                _state.update { state ->
                    val updatedList = state.activeEvents.mapNotNull { ev ->
                        when {
                            ev.id == "demo_timer" && ev is IslandEvent.TimerEvent && ev.isRunning -> {
                                val nextMs = (ev.currentMs - 1000L).coerceAtLeast(0L)
                                if (nextMs == 0L) {
                                    timerFinished = true
                                    null
                                } else {
                                    ev.copy(currentMs = nextMs)
                                }
                            }
                            ev.id == "demo_rec" && ev is IslandEvent.RecordingEvent && !ev.isPaused -> {
                                val nextAmp = if (tickCount % 2 == 0) 0.84f else 0.48f
                                ev.copy(elapsedMs = ev.elapsedMs + 1000L, amplitude = nextAmp)
                            }
                            ev.id == "demo_media" && ev is IslandEvent.MediaEvent && ev.isPlaying -> {
                                val nextPos = if (ev.durationMs > 0L) {
                                    (ev.positionMs + 1000L).let { if (it >= ev.durationMs) 0L else it }
                                } else {
                                    ev.positionMs + 1000L
                                }
                                ev.copy(positionMs = nextPos)
                            }
                            else -> ev
                        }
                    }
                    val nextSelected = if (timerFinished && state.selectedEventId == "demo_timer") {
                        updatedList.firstOrNull()?.id
                    } else {
                        state.selectedEventId
                    }
                    val nextStage = if (updatedList.isEmpty() && state.stage != IslandStage.FULL_PANEL) {
                        IslandStage.COMPACT
                    } else {
                        state.stage
                    }
                    state.copy(
                        activeEvents = updatedList,
                        selectedEventId = nextSelected,
                        stage = nextStage,
                    )
                }
            }
            demoTickerJob = null
        }
    }

    companion object {
        const val MAX_ACTIVE_EVENTS = 12
        private val SYSTEM_INTERNAL_IDS = setOf("sys_ringer", "sys_dnd", "sys_usb", "sys_flashlight")
    }
}

enum class DemoScenario(val label: String, val tag: String) {
    MUSIC("Música", "MEDIA"),
    CALL("Llamada", "CALL"),
    NAVIGATION("Navegación", "NAV"),
    NOTIFICATION("Mensaje", "NOTIF"),
    BLUETOOTH("Ear (a)", "BT"),
    CHARGING("Carga 50W", "PWR"),
    TIMER("Timer", "TIME"),
    RECORDING("Grabación", "REC"),
    POMODORO("Pomodoro", "FOCUS"),
}
