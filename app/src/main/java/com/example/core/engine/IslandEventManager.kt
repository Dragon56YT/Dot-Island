package com.example.core.engine

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.example.MainActivity
import com.example.core.system.DotNotificationListenerService
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.QueueBehaviorMode
import com.example.domain.model.AdjustmentHudKind
import com.example.domain.model.AdjustmentHudState
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.CallState
import com.example.domain.model.ClipVaultItem
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.MediaHistoryEntry
import com.example.domain.model.NetworkSpeedSnapshot
import com.example.domain.model.ProgressSegmentSpec
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TimedLyricLine
import com.example.domain.model.TurnDirection
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.i18n.IslandStrings
import com.example.ui.i18n.ServiceStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class IslandEventManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val keyguardManager by lazy {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }

    private val _preferences = MutableStateFlow(IslandPreferences())
    val preferences: StateFlow<IslandPreferences> = _preferences.asStateFlow()

    private val _hasLoadedPreferences = MutableStateFlow(false)
    val hasLoadedPreferences: StateFlow<Boolean> = _hasLoadedPreferences.asStateFlow()

    private val _state = MutableStateFlow(IslandState())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val _audioVisualizerBandsFlow = MutableStateFlow<List<Float>>(emptyList())
    val audioVisualizerBandsFlow: StateFlow<List<Float>> = _audioVisualizerBandsFlow.asStateFlow()

    private val transientExpiryJobs = ConcurrentHashMap<String, Job>()
    private val activeAutoCollapseHolds = ConcurrentHashMap.newKeySet<String>()
    private var autoCollapseJob: Job? = null
    private var demoTickerJob: Job? = null
    private var hudClearJob: Job? = null
    private var glyphPulseJob: Job? = null
    private var pauseTimerJob: Job? = null
    private var clipUndoJob: Job? = null
    private var lastAutoExpandAtMs: Long = -10_000L

    var onGlyphAlertHook: ((IslandEventCategory) -> Unit)? = null
    var onGlyphEventHook: ((IslandEvent) -> Unit)? = null

    private var lastPriorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY
    private var lastMultiEventMode: MultiEventMode = MultiEventMode.SHOW_COUNT_BADGE
    private var lastQueueBehaviorMode: QueueBehaviorMode = QueueBehaviorMode.LATEST_FIRST
    private var lastIslandEnabled: Boolean? = null

    private fun currentIslandStrings(): IslandStrings =
        AppStringsCatalog.forLanguage(_preferences.value.appLanguage).island

    private fun currentServiceStrings(): ServiceStrings =
        AppStringsCatalog.forLanguage(_preferences.value.appLanguage).service

    init {
        scope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _preferences.value = prefs
                _hasLoadedPreferences.value = true
                val priorityChanged = prefs.priorityOrder != lastPriorityOrder
                val modeChanged = prefs.multiEventMode != lastMultiEventMode
                val queueChanged = prefs.queueBehaviorMode != lastQueueBehaviorMode
                if (priorityChanged) {
                    lastPriorityOrder = prefs.priorityOrder
                    reSortEvents(prefs.priorityOrder, alignSelectionToTop = true)
                } else if (modeChanged || queueChanged) {
                    if (prefs.multiEventMode == MultiEventMode.PRIORITY_STACK ||
                        prefs.queueBehaviorMode == QueueBehaviorMode.CUSTOM_FALLBACK
                    ) {
                        reSortEvents(prefs.priorityOrder, alignSelectionToTop = true)
                    }
                }
                lastMultiEventMode = prefs.multiEventMode
                lastQueueBehaviorMode = prefs.queueBehaviorMode
                purgeBlockedNotifications(prefs)
                purgeDisabledModuleEvents(prefs)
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
        suppressAlertPulse: Boolean = false,
    ) {
        val prefs = _preferences.value
        if (!event.isDemo && !prefs.isPluginModuleEnabled(event.category)) {
            return
        }
        val previousPrimaryId = _state.value.primaryEvent?.id
        val existingEvent = _state.value.activeEvents.firstOrNull { it.id == event.id }
        val wasPresent = existingEvent != null

        val contentUpdatedOnExisting = when {
            existingEvent is IslandEvent.NotificationEvent && event is IslandEvent.NotificationEvent ->
                existingEvent.message != event.message ||
                    existingEvent.sender != event.sender ||
                    existingEvent.burstCount != event.burstCount
            existingEvent is IslandEvent.LiveActivityEvent && event is IslandEvent.LiveActivityEvent ->
                existingEvent.primaryMetric != event.primaryMetric ||
                    existingEvent.statusBadge != event.statusBadge ||
                    existingEvent.subtitle != event.subtitle
            existingEvent is IslandEvent.SystemExtraEvent && event is IslandEvent.SystemExtraEvent ->
                existingEvent.title != event.title || existingEvent.subtitle != event.subtitle
            existingEvent is IslandEvent.TimerEvent && event is IslandEvent.TimerEvent ->
                existingEvent.isPersistent && !event.isPersistent
            existingEvent is IslandEvent.BatteryEvent && event is IslandEvent.BatteryEvent ->
                existingEvent.isCharging != event.isCharging || (!existingEvent.isFull && event.isFull)
            existingEvent is IslandEvent.BluetoothEvent && event is IslandEvent.BluetoothEvent ->
                existingEvent.isConnected != event.isConnected
            else -> false
        }
        val callPromoted = existingEvent is IslandEvent.CallEvent &&
            event is IslandEvent.CallEvent &&
            existingEvent.callState != event.callState

        // Preserve original arrival timestamp during routine 1s progress/distance ticks
        val shouldRefreshTimestamp = !wasPresent ||
            contentUpdatedOnExisting ||
            callPromoted ||
            (event.isDemo && autoExpandIfAllowed)
        val normalizedEvent = if (wasPresent && !shouldRefreshTimestamp) {
            preserveTimestamp(event, existingEvent!!.timestampMs)
        } else {
            event
        }

        val isIncomingAlert = when {
            normalizedEvent.category == IslandEventCategory.CALL ->
                !wasPresent || callPromoted || (normalizedEvent.isDemo && autoExpandIfAllowed)
            !wasPresent -> autoExpandIfAllowed || _state.value.selectedEventId == null
            normalizedEvent.isDemo && autoExpandIfAllowed -> true
            !normalizedEvent.isPersistent && contentUpdatedOnExisting && autoExpandIfAllowed -> true
            else -> false
        }

        _state.update { current ->
            val existingIdx = current.activeEvents.indexOfFirst { it.id == normalizedEvent.id }
            val filtered = if (existingIdx >= 0) {
                current.activeEvents.filterNot { it.id == normalizedEvent.id }
            } else {
                current.activeEvents
            }
            val sorted = sortByPriority(filtered + normalizedEvent, prefs.priorityOrder)
            val capped = enforceMaxActiveEvents(sorted, protectId = normalizedEvent.id)

            val topEvent = capped.firstOrNull()
            val currentSelectedEvent = capped.firstOrNull { it.id == current.selectedEventId }
            val pinnedEvent = current.userPinnedEventId?.let { pinnedId -> capped.firstOrNull { it.id == pinnedId } }
            val selectedIsActiveCall = currentSelectedEvent?.category == IslandEventCategory.CALL

            val incomingPriority = priorityIndex(normalizedEvent.category, prefs.priorityOrder)
            val currentPriority = currentSelectedEvent?.let { priorityIndex(it.category, prefs.priorityOrder) } ?: Int.MAX_VALUE

            val nextSelectedId = when {
                currentSelectedEvent == null -> topEvent?.id
                normalizedEvent.category == IslandEventCategory.CALL && isIncomingAlert -> normalizedEvent.id
                selectedIsActiveCall -> currentSelectedEvent.id
                prefs.multiEventMode == MultiEventMode.PRIORITY_STACK ||
                    prefs.queueBehaviorMode == QueueBehaviorMode.CUSTOM_FALLBACK -> {
                    when {
                        pinnedEvent != null && current.stage != IslandStage.COMPACT -> pinnedEvent.id
                        incomingPriority <= currentPriority && isIncomingAlert -> normalizedEvent.id
                        else -> topEvent?.id
                    }
                }
                prefs.queueBehaviorMode == QueueBehaviorMode.PIN_PERSISTENT -> {
                    val selectedIsPinnedPersistent = currentSelectedEvent.category == IslandEventCategory.MEDIA ||
                        currentSelectedEvent.category == IslandEventCategory.NAVIGATION
                    when {
                        pinnedEvent != null && current.stage != IslandStage.COMPACT -> pinnedEvent.id
                        selectedIsPinnedPersistent && !(normalizedEvent.isDemo && autoExpandIfAllowed) -> currentSelectedEvent.id
                        isIncomingAlert -> normalizedEvent.id
                        else -> currentSelectedEvent.id
                    }
                }
                isIncomingAlert -> normalizedEvent.id
                else -> currentSelectedEvent.id
            }

            val nextPinnedId = if (normalizedEvent.category == IslandEventCategory.CALL && isIncomingAlert) {
                null
            } else {
                pinnedEvent?.id
            }

            val nextHistory = if (normalizedEvent is IslandEvent.NotificationEvent) {
                recordRecentNotification(current.recentNotifications, normalizedEvent)
            } else {
                current.recentNotifications
            }

            val nextMediaHistory = if (normalizedEvent is IslandEvent.MediaEvent && !normalizedEvent.isDemo) {
                recordMediaHistory(current.mediaHistory, normalizedEvent)
            } else {
                current.mediaHistory
            }

            current.copy(
                activeEvents = capped,
                selectedEventId = nextSelectedId,
                userPinnedEventId = nextPinnedId,
                recentNotifications = nextHistory,
                mediaHistory = nextMediaHistory,
            )
        }

        // Schedule auto-expiry for non-persistent events with interaction awareness
        transientExpiryJobs.remove(normalizedEvent.id)?.cancel()
        if (!normalizedEvent.isPersistent) {
            val ttlSec = (transientTimeoutSec ?: prefs.notificationDurationSec).coerceAtLeast(2)
            transientExpiryJobs[normalizedEvent.id] = scope.launch {
                delay(ttlSec * 1000L)
                // Do not yank an event out from under the user's finger while actively viewing/reading it
                while (isActive) {
                    val cur = _state.value
                    val activelyReadingThis = cur.primaryEvent?.id == normalizedEvent.id &&
                        (cur.stage == IslandStage.INTERACTIVE_EXPANDED || cur.stage == IslandStage.FULL_PANEL)
                    if (!activelyReadingThis) break
                    delay(1000L)
                }
                if (isActive) {
                    removeEvent(normalizedEvent.id, fromAutoExpiry = true)
                }
            }
        }

        // Anti-flap auto-expansion logic (respects lockscreen notification privacy)
        val lockedNow = isLockscreenActive()
        val blockedByLockscreenPrivacy = lockedNow &&
            prefs.privacyMaskOnLockscreen &&
            normalizedEvent.category == IslandEventCategory.NOTIFICATION
        val blockedByPause = _state.value.isCapsulePaused &&
            normalizedEvent.category != IslandEventCategory.CALL
        val now = SystemClock.elapsedRealtime()
        val becamePrimary = _state.value.primaryEvent?.id == normalizedEvent.id &&
            (previousPrimaryId != normalizedEvent.id || isIncomingAlert)
        if (autoExpandIfAllowed && prefs.autoExpandOnEvent && becamePrimary && !blockedByLockscreenPrivacy && !blockedByPause) {
            val currentStage = _state.value.stage
            if (currentStage == IslandStage.COMPACT &&
                (now - lastAutoExpandAtMs > 850L || normalizedEvent.category == IslandEventCategory.CALL || normalizedEvent.isDemo)
            ) {
                lastAutoExpandAtMs = now
                setStage(IslandStage.AUTO_EXPANDED, scheduleCollapse = true)
            } else if (currentStage == IslandStage.AUTO_EXPANDED) {
                scheduleAutoCollapse()
            }
        }

        if (!suppressAlertPulse && isIncomingAlert && prefs.enableGlyphSync && prefs.islandEnabled) {
            onGlyphAlertHook?.invoke(normalizedEvent.category)
            onGlyphEventHook?.invoke(normalizedEvent)
        }

        if (normalizedEvent.isDemo) {
            ensureDemoTickerRunning()
        }
    }

    fun removeEvent(eventId: String, fromAutoExpiry: Boolean = false) {
        transientExpiryJobs.remove(eventId)?.cancel()
        var shouldRefreshCollapse = false
        _state.update { current ->
            if (current.activeEvents.none { it.id == eventId }) return@update current
            val wasPrimary = current.primaryEvent?.id == eventId
            val remaining = current.activeEvents.filterNot { it.id == eventId }
            val nextPinned = if (current.userPinnedEventId == eventId) null else current.userPinnedEventId
            val nextSelected = if (current.selectedEventId == eventId || current.selectedEventId == null) {
                remaining.firstOrNull()?.id
            } else {
                current.selectedEventId
            }

            val nextFallback = remaining.firstOrNull()
            val nextStage = when {
                remaining.isEmpty() && current.stage != IslandStage.FULL_PANEL -> IslandStage.COMPACT
                fromAutoExpiry && wasPrimary && current.stage == IslandStage.AUTO_EXPANDED -> {
                    // Collapse cleanly instead of briefly flashing a persistent background event (Music/Nav)
                    if (nextFallback != null && !nextFallback.isPersistent) {
                        shouldRefreshCollapse = true
                        IslandStage.AUTO_EXPANDED
                    } else {
                        IslandStage.COMPACT
                    }
                }
                else -> current.stage
            }
            if (nextStage == IslandStage.COMPACT && current.stage != IslandStage.COMPACT) {
                autoCollapseJob?.cancel()
            }
            current.copy(
                activeEvents = remaining,
                selectedEventId = nextSelected,
                userPinnedEventId = if (nextStage == IslandStage.COMPACT) null else nextPinned,
                stage = nextStage,
            )
        }
        if (shouldRefreshCollapse) {
            scheduleAutoCollapse()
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
        val trackedPrefixes = listOf("notif_", "call_", "nav_", "ext_timer_", "sys_", "live_")
        val staleIds = _state.value.activeEvents.mapNotNull { ev ->
            if (ev.isDemo) return@mapNotNull null
            if (ev is IslandEvent.NotificationEvent && ev.isLocallySuppressed) return@mapNotNull null
            val prefix = trackedPrefixes.firstOrNull { ev.id.startsWith(it) } ?: return@mapNotNull null
            // Keep internal system events like sys_ringer / sys_dnd / sys_usb / sys_flashlight
            if (prefix == "sys_" && ev.id in SYSTEM_INTERNAL_IDS) return@mapNotNull null
            if (prefix == "live_") {
                val liveKey = (ev as? IslandEvent.LiveActivityEvent)?.sbnKey
                return@mapNotNull if (liveKey != null && liveKey !in activeSbnKeys) ev.id else null
            }
            val key = ev.id.removePrefix(prefix)
            if (key !in activeSbnKeys) ev.id else null
        }
        staleIds.forEach { removeEvent(it) }
    }

    fun dismissRecentNotification(eventId: String) {
        _state.update { current ->
            current.copy(recentNotifications = current.recentNotifications.filterNot { it.id == eventId })
        }
    }

    fun clearRecentNotifications() {
        _state.update { it.copy(recentNotifications = emptyList()) }
    }

    fun recordClipVaultItem(
        text: String,
        sourceLabel: String = "",
        isOtp: Boolean = false,
        isQuickNote: Boolean = false,
    ) {
        val clean = text.trim().take(240)
        if (clean.isBlank()) return
        if (!_preferences.value.enableClipVault) return
        val item = ClipVaultItem(
            id = "clip_${System.currentTimeMillis()}_${clean.hashCode()}",
            text = clean,
            sourceLabel = sourceLabel.ifBlank { currentServiceStrings().clipboardLabel },
            isOtp = isOtp,
            isQuickNote = isQuickNote,
        )
        _state.update { current ->
            val deduped = current.clipVault.filterNot { it.text == clean }
            current.copy(clipVault = (listOf(item) + deduped).take(MAX_CLIP_VAULT_ITEMS))
        }
    }

    fun removeClipVaultItem(clipId: String) {
        _state.update { current ->
            current.copy(clipVault = current.clipVault.filterNot { it.id == clipId })
        }
    }

    fun clearClipVault() {
        clipUndoJob?.cancel()
        clipUndoJob = null
        _state.update { it.copy(clipVault = emptyList(), pendingClipVaultUndo = emptyList()) }
    }

    fun scheduleClearClipVault(undoWindowMs: Long = CLIP_VAULT_UNDO_WINDOW_MS) {
        val currentItems = _state.value.clipVault
        if (currentItems.isEmpty()) return
        clipUndoJob?.cancel()
        _state.update {
            it.copy(
                clipVault = emptyList(),
                pendingClipVaultUndo = currentItems,
            )
        }
        clipUndoJob = scope.launch {
            delay(undoWindowMs.coerceAtLeast(1000L))
            _state.update { it.copy(pendingClipVaultUndo = emptyList()) }
            clipUndoJob = null
        }
    }

    fun undoClearClipVault() {
        clipUndoJob?.cancel()
        clipUndoJob = null
        _state.update { current ->
            val pending = current.pendingClipVaultUndo
            if (pending.isEmpty()) {
                current
            } else {
                val merged = (current.clipVault + pending)
                    .distinctBy { it.id }
                    .take(MAX_CLIP_VAULT_ITEMS)
                current.copy(
                    clipVault = merged,
                    pendingClipVaultUndo = emptyList(),
                )
            }
        }
    }

    fun pauseCapsuleTemporarily(durationMinutes: Int) {
        val safeMinutes = durationMinutes.coerceIn(1, 240)
        val durationMs = safeMinutes * 60_000L
        pauseTimerJob?.cancel()
        autoCollapseJob?.cancel()
        activeAutoCollapseHolds.clear()
        val untilMs = System.currentTimeMillis() + durationMs
        _state.update {
            it.copy(
                capsulePausedUntilMs = untilMs,
                stage = IslandStage.COMPACT,
                userPinnedEventId = null,
                isExpandedPinned = false,
            )
        }
        pauseTimerJob = scope.launch {
            delay(durationMs)
            _state.update { state ->
                if (state.capsulePausedUntilMs == untilMs) {
                    state.copy(capsulePausedUntilMs = 0L)
                } else {
                    state
                }
            }
            pauseTimerJob = null
        }
    }

    fun resumeCapsulePause() {
        pauseTimerJob?.cancel()
        pauseTimerJob = null
        _state.update { it.copy(capsulePausedUntilMs = 0L) }
    }

    private fun purgeBlockedNotifications(prefs: IslandPreferences) {
        val blockedIds = _state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .filter {
                !it.isDemo && (
                    prefs.notificationRuleFor(it.packageName) == AppNotificationRule.BLOCKED ||
                        DotNotificationListenerService.matchesKeywordFilter(
                            it.sender,
                            it.message,
                            prefs.notificationKeywordFilters,
                        )
                    )
            }
            .map { it.id }
        blockedIds.forEach { removeEvent(it) }
        _state.update { current ->
            current.copy(
                recentNotifications = current.recentNotifications.filterNot {
                    !it.isDemo && prefs.notificationRuleFor(it.packageName) == AppNotificationRule.BLOCKED
                },
            )
        }
    }

    private fun purgeDisabledModuleEvents(prefs: IslandPreferences) {
        val disabledIds = _state.value.activeEvents
            .filter { !it.isDemo && !prefs.isPluginModuleEnabled(it.category) }
            .map { it.id }
        disabledIds.forEach { removeEvent(it) }
    }

    fun updateForegroundPackage(packageName: String?) {
        val clean = packageName?.trim()?.takeIf { it.isNotBlank() }
        if (_state.value.foregroundPackage != clean) {
            _state.update { it.copy(foregroundPackage = clean) }
        }
    }

    fun updateCutoutTelemetry(telemetry: CutoutTelemetry) {
        if (_state.value.cutoutTelemetry != telemetry) {
            _state.update { it.copy(cutoutTelemetry = telemetry) }
        }
    }

    fun setFullscreenMediaOrGame(isFullscreen: Boolean) {
        if (_state.value.isFullscreenMediaOrGame != isFullscreen) {
            _state.update { it.copy(isFullscreenMediaOrGame = isFullscreen) }
        }
    }

    fun upsertShelfItem(
        text: String,
        sourceLabel: String = currentServiceStrings().shelfVaultSource,
        autoExpand: Boolean = true,
    ) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val extractedUrl = Regex("""https?://[^\s<>"]+""").find(clean)?.value
        val cleanSource = sourceLabel.trim().ifBlank { currentServiceStrings().shelfVaultSource }
        if (_preferences.value.enableClipVault) {
            recordClipVaultItem(
                text = clean,
                sourceLabel = cleanSource,
                isOtp = Regex("""^\d{4,8}$""").matches(clean),
                isQuickNote = true,
            )
        }
        if (!_preferences.value.enableShareShelf) return
        val displayTitle = clean.lineSequence().firstOrNull().orEmpty().take(48)
            .ifBlank { currentServiceStrings().shelfDefaultTitle }
        upsertShelfItem(
            title = displayTitle,
            subtitle = cleanSource,
            fullTextOrUrl = extractedUrl ?: clean,
            autoExpand = autoExpand,
        )
    }

    fun upsertShelfItem(
        title: String,
        subtitle: String,
        fullTextOrUrl: String,
        autoExpand: Boolean = true,
    ) {
        val shelfEvent = IslandEvent.SystemExtraEvent(
            id = SHELF_EVENT_ID,
            kind = SystemExtraKind.SHELF,
            title = title.ifBlank { currentServiceStrings().shelfDefaultTitle },
            subtitle = subtitle.ifBlank { fullTextOrUrl.take(96) },
            actionUrl = fullTextOrUrl,
            isPersistent = true,
        )
        upsertEvent(shelfEvent, autoExpandIfAllowed = autoExpand)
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

    fun updateLastTimerMetadata(durationSeconds: Long, label: String) {
        val safeSec = durationSeconds.coerceAtLeast(0L)
        val cleanLabel = label.trim()
        _state.update { it.copy(lastTimerDurationSec = safeSec, lastTimerLabel = cleanLabel) }
    }

    fun updateTorchState(
        isOn: Boolean,
        strengthLevel: Int = _state.value.torchStrengthLevel,
        maxStrengthLevel: Int = _state.value.torchMaxStrengthLevel,
        isSosActive: Boolean = _state.value.isTorchSosActive,
    ) {
        _state.update {
            it.copy(
                isTorchOn = isOn,
                torchStrengthLevel = strengthLevel.coerceAtLeast(1),
                torchMaxStrengthLevel = maxStrengthLevel.coerceAtLeast(1),
                isTorchSosActive = isSosActive,
            )
        }
    }

    fun updateNetworkSpeed(snapshot: NetworkSpeedSnapshot) {
        if (_state.value.networkSpeed == snapshot) return
        _state.update { it.copy(networkSpeed = snapshot) }
    }

    fun updateAudioVisualizerBands(bands: List<Float>) {
        if (_audioVisualizerBandsFlow.value != bands) {
            _audioVisualizerBandsFlow.value = bands
        }
        if (bands.isEmpty() && _state.value.audioVisualizerBands.isNotEmpty()) {
            _state.update { it.copy(audioVisualizerBands = emptyList()) }
        }
    }

    fun updateAudioProfileState(ringerMode: Int, isDndActive: Boolean) {
        _state.update { it.copy(audioRingerMode = ringerMode, isDndActive = isDndActive) }
    }

    fun showAdjustmentHud(kind: AdjustmentHudKind, levelPercent: Int, label: String) {
        hudClearJob?.cancel()
        _state.update {
            it.copy(
                adjustmentHud = AdjustmentHudState(
                    kind = kind,
                    levelPercent = levelPercent.coerceIn(0, 100),
                    label = label,
                ),
            )
        }
        hudClearJob = scope.launch {
            delay(1500L)
            _state.update { it.copy(adjustmentHud = null) }
        }
    }

    fun triggerFeedbackShake() {
        _state.update { it.copy(feedbackShakeNonce = it.feedbackShakeNonce + 1) }
    }

    fun triggerGlyphVisualPulse(durationMs: Long = 900L) {
        glyphPulseJob?.cancel()
        _state.update { it.copy(isGlyphSyncPulsing = true) }
        glyphPulseJob = scope.launch {
            delay(durationMs.coerceIn(300L, 2500L))
            _state.update { it.copy(isGlyphSyncPulsing = false) }
        }
    }

    fun sendQuickReply(
        event: IslandEvent.NotificationEvent,
        text: String,
        sendRealReply: () -> Boolean,
    ): Boolean {
        if (isLockscreenActive() && _preferences.value.privacyMaskOnLockscreen) {
            triggerFeedbackShake()
            collapseToCompact()
            return false
        }
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            triggerFeedbackShake()
            return false
        }
        val sentOk = if (event.isDemo) true else sendRealReply()
        if (!sentOk) {
            triggerFeedbackShake()
            return false
        }
        val previewLabel = currentIslandStrings().replyYouPrefix(cleanText)
        _state.update { current ->
            current.copy(
                activeEvents = current.activeEvents.map { ev ->
                    if (ev is IslandEvent.NotificationEvent && ev.id == event.id) {
                        ev.copy(replySentPreview = previewLabel)
                    } else {
                        ev
                    }
                },
                recentNotifications = current.recentNotifications.map { rec ->
                    if (rec.id == event.id) rec.copy(replySentPreview = previewLabel) else rec
                },
            )
        }
        scope.launch {
            delay(1600L)
            if (!event.isDemo && event.sbnKey != null) {
                DotNotificationListenerService.dismissSystemNotification(event.sbnKey)
            }
            removeEvent(event.id)
        }
        return true
    }

    private fun isLockscreenActive(): Boolean {
        val liveLocked = runCatching { keyguardManager?.isKeyguardLocked ?: false }.getOrDefault(false)
        if (liveLocked && !_state.value.isDeviceLocked) {
            _state.update { it.copy(isDeviceLocked = true) }
        }
        return _state.value.isDeviceLocked || liveLocked
    }

    fun setScreenInteractive(interactive: Boolean) {
        if (!interactive) {
            onDeviceLockTransition(screenInteractive = false, deviceLocked = _state.value.isDeviceLocked)
        } else {
            val liveLocked = runCatching { keyguardManager?.isKeyguardLocked ?: false }.getOrDefault(_state.value.isDeviceLocked)
            _state.update { it.copy(isScreenInteractive = true, isDeviceLocked = liveLocked) }
        }
    }

    fun setScreenAndLockState(screenInteractive: Boolean, deviceLocked: Boolean) {
        if (!screenInteractive) {
            onDeviceLockTransition(screenInteractive = false, deviceLocked = deviceLocked)
            return
        }
        val wasLocked = _state.value.isDeviceLocked
        if (deviceLocked && !wasLocked) {
            onDeviceLockTransition(screenInteractive = true, deviceLocked = true)
        } else {
            _state.update {
                it.copy(
                    isScreenInteractive = true,
                    isDeviceLocked = deviceLocked,
                )
            }
        }
    }

    fun onDeviceLockTransition(screenInteractive: Boolean, deviceLocked: Boolean) {
        autoCollapseJob?.cancel()
        activeAutoCollapseHolds.clear()
        _state.update { current ->
            val activeCall = current.activeEvents.firstOrNull { it.category == IslandEventCategory.CALL }
            val alignedSelection = when {
                activeCall != null -> activeCall.id
                _preferences.value.multiEventMode == MultiEventMode.PRIORITY_STACK ->
                    current.activeEvents.firstOrNull()?.id
                else -> current.selectedEventId
            }
            current.copy(
                stage = IslandStage.COMPACT,
                userPinnedEventId = null,
                isExpandedPinned = false,
                selectedEventId = alignedSelection,
                isScreenInteractive = screenInteractive,
                isDeviceLocked = deviceLocked,
            )
        }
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
        _state.update { current ->
            current.copy(
                recentNotifications = current.recentNotifications.filterNot { it.packageName == packageName },
            )
        }
    }

    fun seekDemoMedia(fraction: Float) {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_media" } as? IslandEvent.MediaEvent ?: return
        if (current.durationMs <= 0L) return
        val newPos = (current.durationMs * fraction.coerceIn(0f, 1f)).toLong()
        upsertEvent(current.copy(positionMs = newPos), autoExpandIfAllowed = false)
    }

    fun selectEvent(eventId: String, pinByUser: Boolean = true) {
        _state.update { current ->
            if (current.activeEvents.any { it.id == eventId }) {
                current.copy(
                    selectedEventId = eventId,
                    userPinnedEventId = if (pinByUser) eventId else current.userPinnedEventId,
                )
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
        selectEvent(next.id, pinByUser = true)
    }

    fun cyclePreviousEvent() {
        val events = _state.value.activeEvents
        if (events.size <= 1) return
        val currentId = _state.value.primaryEvent?.id
        val idx = events.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val prev = events[(idx - 1 + events.size) % events.size]
        selectEvent(prev.id, pinByUser = true)
    }

    fun expandOneStep() {
        val lockedPrivate = isLockscreenActive() && _preferences.value.privacyMaskOnLockscreen
        when (_state.value.stage) {
            IslandStage.COMPACT -> {
                val primary = _state.value.primaryEvent
                if (lockedPrivate && (primary == null || primary.category == IslandEventCategory.NOTIFICATION)) {
                    return
                }
                if (_state.value.activeEvents.isEmpty()) {
                    setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
                } else {
                    setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                }
            }
            IslandStage.AUTO_EXPANDED -> {
                val primary = _state.value.primaryEvent
                if (lockedPrivate && primary?.category == IslandEventCategory.NOTIFICATION) {
                    collapseToCompact()
                } else {
                    setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                }
            }
            IslandStage.INTERACTIVE_EXPANDED -> {
                if (!lockedPrivate) {
                    setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
                }
            }
            IslandStage.FULL_PANEL -> Unit
        }
    }

    fun onIslandTap() {
        val current = _state.value
        val prefs = _preferences.value
        val lockedPrivate = isLockscreenActive() && prefs.privacyMaskOnLockscreen
        when (current.stage) {
            IslandStage.COMPACT -> {
                if (lockedPrivate) {
                    val primary = current.primaryEvent
                    if (primary == null || primary.category == IslandEventCategory.NOTIFICATION) {
                        return
                    }
                    when (prefs.tapAction) {
                        IslandTapAction.OPEN_FULL_PANEL ->
                            setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                        IslandTapAction.EXPAND_INTERACTIVE ->
                            setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                        IslandTapAction.OPEN_SOURCE_APP ->
                            launchEventIntent(primary)
                    }
                    return
                }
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
                if (lockedPrivate && current.primaryEvent?.category == IslandEventCategory.NOTIFICATION) {
                    setStage(IslandStage.COMPACT, scheduleCollapse = false)
                } else {
                    setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                }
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
        val lockedPrivate = isLockscreenActive() && prefs.privacyMaskOnLockscreen
        when (prefs.longPressAction) {
            IslandLongPressAction.OPEN_FULL_PANEL -> {
                if (lockedPrivate) {
                    if (current.stage != IslandStage.COMPACT) {
                        setStage(IslandStage.COMPACT, scheduleCollapse = false)
                    } else {
                        val primary = current.primaryEvent
                        if (primary != null && primary.category != IslandEventCategory.NOTIFICATION) {
                            setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
                        }
                    }
                    return
                }
                val target = if (current.stage == IslandStage.FULL_PANEL) IslandStage.COMPACT else IslandStage.FULL_PANEL
                setStage(target, scheduleCollapse = false)
            }
            IslandLongPressAction.DISMISS_EVENT -> {
                current.primaryEvent?.let { ev ->
                    if (!ev.isPersistent || ev.isDemo) {
                        if (ev is IslandEvent.NotificationEvent && ev.sbnKey != null) {
                            DotNotificationListenerService.dismissSystemNotification(ev.sbnKey)
                        }
                        removeEvent(ev.id)
                    } else {
                        setStage(IslandStage.COMPACT, scheduleCollapse = false)
                    }
                }
            }
            IslandLongPressAction.OPEN_DOT_ISLAND_APP -> {
                if (lockedPrivate) return
                openDotIslandApp()
                setStage(IslandStage.COMPACT, scheduleCollapse = false)
            }
        }
    }

    fun setAutoCollapseHold(reason: String, held: Boolean) {
        val changed = if (held) activeAutoCollapseHolds.add(reason) else activeAutoCollapseHolds.remove(reason)
        if (!changed) return
        if (activeAutoCollapseHolds.isNotEmpty()) {
            autoCollapseJob?.cancel()
        } else {
            val st = _state.value
            if (!st.isExpandedPinned && (st.stage == IslandStage.AUTO_EXPANDED || st.stage == IslandStage.INTERACTIVE_EXPANDED)) {
                scheduleAutoCollapse()
            }
        }
    }

    fun setExpandedPinned(pinned: Boolean) {
        _state.update { it.copy(isExpandedPinned = pinned) }
        if (pinned) {
            autoCollapseJob?.cancel()
        } else {
            val st = _state.value
            if (activeAutoCollapseHolds.isEmpty() &&
                (st.stage == IslandStage.AUTO_EXPANDED || st.stage == IslandStage.INTERACTIVE_EXPANDED)
            ) {
                scheduleAutoCollapse()
            }
        }
    }

    fun notifyUserInteraction() {
        val st = _state.value
        if (st.stage == IslandStage.AUTO_EXPANDED || st.stage == IslandStage.INTERACTIVE_EXPANDED) {
            scheduleAutoCollapse()
        }
    }

    fun setStage(stage: IslandStage, scheduleCollapse: Boolean = stage == IslandStage.AUTO_EXPANDED || stage == IslandStage.INTERACTIVE_EXPANDED) {
        autoCollapseJob?.cancel()
        if (stage == IslandStage.COMPACT) {
            activeAutoCollapseHolds.clear()
        }
        _state.update { current ->
            val clearPin = stage == IslandStage.COMPACT
            val activeCall = current.activeEvents.firstOrNull { it.category == IslandEventCategory.CALL }
            val alignedSelection = when {
                clearPin && activeCall != null -> activeCall.id
                clearPin && _preferences.value.multiEventMode == MultiEventMode.PRIORITY_STACK ->
                    current.activeEvents.firstOrNull()?.id
                else -> current.selectedEventId
            }
            current.copy(
                stage = stage,
                userPinnedEventId = if (clearPin) null else current.userPinnedEventId,
                isExpandedPinned = if (clearPin || stage == IslandStage.FULL_PANEL) false else current.isExpandedPinned,
                selectedEventId = alignedSelection,
            )
        }
        if (scheduleCollapse) {
            scheduleAutoCollapse()
        }
    }

    fun collapseToCompact() {
        setStage(IslandStage.COMPACT, scheduleCollapse = false)
    }

    fun launchEventIntent(event: IslandEvent?) {
        if (event is IslandEvent.NotificationEvent &&
            isLockscreenActive() &&
            _preferences.value.privacyMaskOnLockscreen
        ) {
            collapseToCompact()
            return
        }
        var launched = false
        val pendingIntent = event?.contentIntent
        if (pendingIntent != null) {
            launched = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val bgStartMode = if (Build.VERSION.SDK_INT >= 36) {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                    } else {
                        @Suppress("DEPRECATION")
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    }
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(bgStartMode)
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
                is IslandEvent.LiveActivityEvent -> event.packageName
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
        if (event is IslandEvent.NotificationEvent) {
            if (launched) {
                if (event.sbnKey != null) {
                    DotNotificationListenerService.dismissSystemNotification(event.sbnKey)
                }
                dismissRecentNotification(event.id)
                removeEvent(event.id)
            } else {
                triggerFeedbackShake()
            }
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
        if (_state.value.isExpandedPinned || activeAutoCollapseHolds.isNotEmpty()) {
            return
        }
        val collapseSec = _preferences.value.autoCollapseSec.coerceIn(3, 25)
        autoCollapseJob = scope.launch {
            delay(collapseSec * 1000L)
            val currentState = _state.value
            if (!currentState.isExpandedPinned &&
                activeAutoCollapseHolds.isEmpty() &&
                (currentState.stage == IslandStage.AUTO_EXPANDED || currentState.stage == IslandStage.INTERACTIVE_EXPANDED)
            ) {
                setStage(IslandStage.COMPACT, scheduleCollapse = false)
            }
        }
    }

    private fun reSortEvents(order: List<IslandEventCategory>, alignSelectionToTop: Boolean) {
        _state.update { current ->
            val sorted = sortByPriority(current.activeEvents, order)
            val activeCall = sorted.firstOrNull { it.category == IslandEventCategory.CALL }
            val nextSelected = when {
                activeCall != null -> activeCall.id
                alignSelectionToTop && current.userPinnedEventId == null -> sorted.firstOrNull()?.id
                else -> current.selectedEventId
            }
            current.copy(
                activeEvents = sorted,
                selectedEventId = nextSelected,
            )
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

    private fun preserveTimestamp(event: IslandEvent, timestampMs: Long): IslandEvent = when (event) {
        is IslandEvent.CallEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.NavigationEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.MediaEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.NotificationEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.TimerEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.RecordingEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.BluetoothEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.BatteryEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.LiveActivityEvent -> event.copy(timestampMs = timestampMs)
        is IslandEvent.SystemExtraEvent -> event.copy(timestampMs = timestampMs)
    }

    private fun recordRecentNotification(
        existing: List<IslandEvent.NotificationEvent>,
        incoming: IslandEvent.NotificationEvent,
    ): List<IslandEvent.NotificationEvent> {
        val withoutDup = existing.filterNot { it.id == incoming.id }
        return (listOf(incoming) + withoutDup).take(MAX_RECENT_NOTIFICATIONS)
    }

    fun recordMediaHistory(incoming: IslandEvent.MediaEvent) {
        _state.update { current ->
            current.copy(mediaHistory = recordMediaHistory(current.mediaHistory, incoming))
        }
    }

    private fun recordMediaHistory(
        existing: List<MediaHistoryEntry>,
        incoming: IslandEvent.MediaEvent,
    ): List<MediaHistoryEntry> {
        val cleanTitle = incoming.title.trim()
        if (cleanTitle.isBlank()) return existing
        val cleanArtist = incoming.artist.trim()
        val withoutDup = existing.filterNot { item ->
            item.title.equals(cleanTitle, ignoreCase = true) &&
                item.artist.equals(cleanArtist, ignoreCase = true) &&
                item.packageName == incoming.packageName
        }
        val entry = MediaHistoryEntry(
            id = incoming.id.ifBlank { "media_hist_${System.currentTimeMillis()}" },
            title = cleanTitle,
            artist = cleanArtist,
            album = incoming.album.trim(),
            packageName = incoming.packageName,
            timestampMs = System.currentTimeMillis(),
        )
        return (listOf(entry) + withoutDup).take(MAX_MEDIA_HISTORY)
    }

    // --- Visual Demo Mode Sandbox (Clearly tagged isDemo = true) ---

    fun triggerDemoScenario(scenario: DemoScenario) {
        val svc = currentServiceStrings()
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
                    lyricsLine = when (_preferences.value.appLanguage) {
                        com.example.ui.i18n.AppLanguage.SPANISH ->
                            "♪ Luz pura en matriz OLED — señal sincronizada ♪"
                        com.example.ui.i18n.AppLanguage.PORTUGUESE_BR ->
                            "♪ Luz pura na matriz OLED — sinal em sincronia ♪"
                        com.example.ui.i18n.AppLanguage.FRENCH ->
                            "♪ Lumière pure sur matrice OLED — signal synchronisé ♪"
                        com.example.ui.i18n.AppLanguage.GERMAN ->
                            "♪ Reines Licht auf der OLED-Matrix — Signal im Takt ♪"
                        com.example.ui.i18n.AppLanguage.ITALIAN ->
                            "♪ Luce pura su matrice OLED — segnale sincronizzato ♪"
                        com.example.ui.i18n.AppLanguage.ENGLISH ->
                            "♪ Pure light across the OLED matrix — signal in sync ♪"
                    },
                    lyricsLines = listOf(
                        TimedLyricLine(0L, "Subtle pulses align with the glass frame"),
                        TimedLyricLine(65_000L, "♪ Pure light across the OLED matrix — signal in sync ♪"),
                        TimedLyricLine(95_000L, "Every glyph counts down into monochrome motion"),
                        TimedLyricLine(130_000L, "Minimal rhythm suspended above the punch-hole"),
                    ),
                    fullLyricsText = "Subtle pulses align with the glass frame\n♪ Pure light across the OLED matrix — signal in sync ♪\nEvery glyph counts down into monochrome motion\nMinimal rhythm suspended above the punch-hole",
                    hasSyncedLyrics = true,
                    isFavorite = false,
                    queueTitle = "Nothing Sessions",
                    queueCount = 12,
                    isDemo = true,
                ),
            )
            DemoScenario.CALL -> upsertEvent(
                IslandEvent.CallEvent(
                    id = "demo_call",
                    callerName = "Carl Pei",
                    subtitle = svc.demoCallSubtitle,
                    callState = CallState.RINGING,
                    startedAtElapsedMs = SystemClock.elapsedRealtime(),
                    appName = svc.demoPhoneAppName,
                    isDemo = true,
                ),
            )
            DemoScenario.NAVIGATION -> upsertEvent(
                IslandEvent.NavigationEvent(
                    id = "demo_nav",
                    instruction = svc.demoNavInstruction,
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
                    appName = svc.demoNotifAppName,
                    sender = "Elena Martín",
                    message = svc.demoNotifMessage,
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
                    label = svc.demoRecLabel,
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
                    title = svc.demoPomodoroTitle,
                    subtitle = svc.demoPomodoroSub,
                    progress = 0.65f,
                    isPersistent = true,
                    isDemo = true,
                ),
            )
            DemoScenario.DOWNLOAD -> upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "demo_download",
                    kind = SystemExtraKind.NETWORK_SPEED,
                    title = svc.demoDownloadTitle,
                    subtitle = "Wi-Fi 6 • ↑ 1.2 MB/s",
                    progress = 0.72f,
                    isPersistent = true,
                    isDemo = true,
                ),
            )
            DemoScenario.SPORTS -> upsertEvent(
                IslandEvent.LiveActivityEvent(
                    id = "demo_live_sports",
                    kind = LiveActivityKind.SPORTS,
                    title = "Real Madrid 2 - 1 Barça",
                    subtitle = "68' • LaLiga EA Sports • Santiago Bernabéu",
                    primaryMetric = "2-1",
                    secondaryTag = "68'",
                    teamAName = "RMA",
                    teamAScore = "2",
                    teamBName = "FCB",
                    teamBScore = "1",
                    statusBadge = svc.demoSportsBadge,
                    appName = "Sofascore",
                    packageName = context.packageName,
                    isPersistent = true,
                    isDemo = true,
                ),
            )
            DemoScenario.DELIVERY -> upsertEvent(
                IslandEvent.LiveActivityEvent(
                    id = "demo_live_delivery",
                    kind = LiveActivityKind.DELIVERY,
                    title = svc.demoDeliveryTitle,
                    subtitle = svc.demoDeliverySub,
                    primaryMetric = "18:35",
                    secondaryTag = svc.demoDeliveryTag,
                    progress = 0.78f,
                    progressSegments = listOf(
                        ProgressSegmentSpec(0.35f),
                        ProgressSegmentSpec(0.35f),
                        ProgressSegmentSpec(0.30f),
                    ),
                    progressPoints = listOf(0.35f, 0.70f, 1.0f),
                    statusBadge = svc.demoDeliveryBadge,
                    appName = "Amazon",
                    packageName = context.packageName,
                    isPersistent = true,
                    isDemo = true,
                ),
            )
            DemoScenario.FLIGHT -> upsertEvent(
                IslandEvent.LiveActivityEvent(
                    id = "demo_live_flight",
                    kind = LiveActivityKind.FLIGHT,
                    title = "IB3162 • MAD → LHR",
                    subtitle = svc.demoFlightSub,
                    primaryMetric = svc.demoFlightMetric,
                    secondaryTag = svc.demoFlightBadge,
                    progress = 0.55f,
                    statusBadge = svc.demoFlightBadge,
                    appName = "Iberia",
                    packageName = context.packageName,
                    isPersistent = true,
                    isDemo = true,
                ),
            )
        }
    }

    fun toggleDemoMediaPlayback() {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_media" } as? IslandEvent.MediaEvent ?: return
        upsertEvent(current.copy(isPlaying = !current.isPlaying), autoExpandIfAllowed = false)
    }

    fun toggleDemoMediaFavorite() {
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_media" } as? IslandEvent.MediaEvent ?: return
        upsertEvent(current.copy(isFavorite = !current.isFavorite), autoExpandIfAllowed = false)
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
                subtitle = currentServiceStrings().demoCallActiveSub,
                startedAtElapsedMs = SystemClock.elapsedRealtime(),
            ),
            autoExpandIfAllowed = false,
        )
    }

    fun addTimeToDemoTimer(extraSeconds: Long) {
        if (extraSeconds <= 0L) return
        val current = _state.value.activeEvents.firstOrNull { it.id == "demo_timer" } as? IslandEvent.TimerEvent ?: return
        val extraMs = extraSeconds * 1000L
        upsertEvent(
            current.copy(
                totalMs = current.totalMs + extraMs,
                currentMs = current.currentMs + extraMs,
            ),
            autoExpandIfAllowed = false,
        )
    }

    fun clearDemoEvents() {
        demoTickerJob?.cancel()
        demoTickerJob = null
        val demoIds = _state.value.activeEvents.filter { it.isDemo }.map { it.id }
        demoIds.forEach { removeEvent(it) }
        _state.update { current ->
            current.copy(recentNotifications = current.recentNotifications.filterNot { it.isDemo })
        }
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

    fun release() {
        autoCollapseJob?.cancel()
        autoCollapseJob = null
        demoTickerJob?.cancel()
        demoTickerJob = null
        hudClearJob?.cancel()
        hudClearJob = null
        glyphPulseJob?.cancel()
        glyphPulseJob = null
        pauseTimerJob?.cancel()
        pauseTimerJob = null
        clipUndoJob?.cancel()
        clipUndoJob = null
        transientExpiryJobs.values.forEach { it.cancel() }
        transientExpiryJobs.clear()
        (scope.coroutineContext[Job])?.cancel()
    }

    companion object {
        const val MAX_ACTIVE_EVENTS = 12
        const val MAX_RECENT_NOTIFICATIONS = 8
        const val MAX_MEDIA_HISTORY = 8
        const val MAX_CLIP_VAULT_ITEMS = 5
        const val CLIP_VAULT_UNDO_WINDOW_MS = 4000L
        const val SHELF_EVENT_ID = "sys_share_shelf"
        private val SYSTEM_INTERNAL_IDS = setOf("sys_ringer", "sys_dnd", "sys_usb", "sys_flashlight")
    }
}

enum class DemoScenario(val label: String, val tag: String) {
    MUSIC("Music", "MEDIA"),
    CALL("Call", "CALL"),
    NAVIGATION("Navigation", "NAV"),
    NOTIFICATION("Message", "NOTIF"),
    BLUETOOTH("Ear (a)", "BT"),
    CHARGING("50W Charge", "PWR"),
    TIMER("Timer", "TIME"),
    RECORDING("Recording", "REC"),
    POMODORO("Pomodoro", "FOCUS"),
    DOWNLOAD("Download", "NET"),
    SPORTS("Match", "LIVE"),
    DELIVERY("Delivery", "PKG"),
    FLIGHT("Flight", "FLY"),
}
