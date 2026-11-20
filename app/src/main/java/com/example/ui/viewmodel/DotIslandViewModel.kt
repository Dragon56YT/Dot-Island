package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DotIslandApplication
import com.example.core.engine.DemoScenario
import com.example.core.system.InstalledAppInfo
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.QueueBehaviorMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.overlay.IslandActionDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class DotIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DotIslandApplication
    private val prefsRepo = app.preferencesRepository
    private val eventManager = app.eventManager

    val actionDispatcher = IslandActionDispatcher(app)

    val preferences: StateFlow<IslandPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, IslandPreferences())

    val islandState: StateFlow<IslandState> = eventManager.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, IslandState())

    val timerSnapshot: StateFlow<InternalTimerSnapshot> = app.timerEngine.snapshot
        .stateIn(viewModelScope, SharingStarted.Eagerly, InternalTimerSnapshot())

    val recorderSnapshot: StateFlow<RecorderSnapshot> = app.audioRecorder.snapshot
        .stateIn(viewModelScope, SharingStarted.Eagerly, RecorderSnapshot())

    private val _permissions = MutableStateFlow(PermissionsChecker.snapshot(app))
    val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    val isGlyphHardwareAvailable: Boolean =
        app.glyphSyncController.isNothingGlyphRuntimeSupported()

    init {
        refreshApps()
    }

    fun refreshPermissions() {
        val snap = PermissionsChecker.snapshot(app)
        _permissions.value = snap
        app.mediaSessionMonitor.refreshIfPermitted()
        if (preferences.value.islandEnabled && snap.anyOverlayReady) {
            app.syncOverlayService(true)
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _installedApps.value = app.installedAppsRepository.loadLaunchableApps()
            _appsLoading.value = false
        }
    }

    fun completeOnboarding(enableIslandImmediately: Boolean) {
        viewModelScope.launch {
            val canOverlay = PermissionsChecker.snapshot(app).anyOverlayReady
            val active = enableIslandImmediately && canOverlay
            prefsRepo.update {
                it.copy(
                    onboardingCompleted = true,
                    islandEnabled = active,
                )
            }
            app.syncOverlayService(active)
        }
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val canOverlay = PermissionsChecker.snapshot(app).anyOverlayReady
            val effective = enabled && canOverlay
            prefsRepo.update { it.copy(islandEnabled = effective) }
            app.syncOverlayService(effective)
        }
    }

    fun restartOverlayService() {
        val snap = PermissionsChecker.snapshot(app)
        _permissions.value = snap
        app.restartOverlayService()
    }

    // --- Appearance Updates ---
    fun updateCompactWidth(dp: Float) = updatePrefs { it.copy(compactWidthDp = dp) }
    fun updateCompactHeight(dp: Float) = updatePrefs { it.copy(compactHeightDp = dp) }
    fun updateVerticalOffset(dp: Float) = updatePrefs { it.copy(verticalOffsetDp = dp) }
    fun updateHorizontalOffset(dp: Float) = updatePrefs { it.copy(horizontalOffsetDp = dp) }
    fun updateCornerRadius(dp: Float) = updatePrefs { it.copy(cornerRadiusDp = dp) }
    fun updateTransparency(alpha: Float) = updatePrefs { it.copy(transparencyAlpha = alpha) }
    fun updateAccentColor(id: String) = updatePrefs { it.copy(accentColorId = id) }
    fun setShowCameraCutout(show: Boolean) = updatePrefs { it.copy(showCameraCutoutHole = show) }
    fun setExpandBelowCamera(expand: Boolean) = updatePrefs { it.copy(expandBelowCamera = expand) }
    fun setEnableSplitPill(enabled: Boolean) = updatePrefs { it.copy(enableSplitPill = enabled) }
    fun setEnableAlbumArtTinting(enabled: Boolean) = updatePrefs { it.copy(enableAlbumArtTinting = enabled) }
    fun setEnableMarqueeText(enabled: Boolean) = updatePrefs { it.copy(enableMarqueeText = enabled) }
    fun setEnableBounceFeedback(enabled: Boolean) = updatePrefs { it.copy(enableBounceFeedback = enabled) }
    fun applyAppearancePreset(presetId: String) = updatePrefs { prefs ->
        when (presetId) {
            "stealth" -> prefs.copy(
                compactWidthDp = 116f,
                compactHeightDp = 32f,
                cornerRadiusDp = 22f,
                transparencyAlpha = 0.98f,
                showCameraCutoutHole = false,
                expandBelowCamera = true,
                accentColorId = "pure_white",
            )
            "glass" -> prefs.copy(
                compactWidthDp = 152f,
                compactHeightDp = 38f,
                cornerRadiusDp = 26f,
                transparencyAlpha = 0.80f,
                showCameraCutoutHole = true,
                expandBelowCamera = true,
                accentColorId = "nothing_red",
            )
            "cyber" -> prefs.copy(
                compactWidthDp = 148f,
                compactHeightDp = 36f,
                cornerRadiusDp = 20f,
                transparencyAlpha = 0.90f,
                showCameraCutoutHole = true,
                expandBelowCamera = true,
                accentColorId = "matrix_cyan",
            )
            "emerald" -> prefs.copy(
                compactWidthDp = 142f,
                compactHeightDp = 36f,
                cornerRadiusDp = 24f,
                transparencyAlpha = 0.92f,
                showCameraCutoutHole = true,
                expandBelowCamera = true,
                accentColorId = "emerald_pulse",
            )
            else -> prefs.copy(
                compactWidthDp = 136f,
                compactHeightDp = 36f,
                verticalOffsetDp = 0f,
                horizontalOffsetDp = 0f,
                cornerRadiusDp = 24f,
                transparencyAlpha = 0.94f,
                showCameraCutoutHole = true,
                expandBelowCamera = true,
                accentColorId = "nothing_red",
            )
        }
    }
    fun resetAppearance() {
        viewModelScope.launch { prefsRepo.resetAppearanceDefaults() }
    }

    // --- Animation Updates ---
    fun updateAnimationProfile(profile: AnimationProfile) = updatePrefs { it.copy(animationProfile = profile) }
    fun updateAnimationSpeed(speed: Float) = updatePrefs { it.copy(animationSpeed = speed) }
    fun updateAnimationIntensity(intensity: Float) = updatePrefs { it.copy(animationIntensity = intensity) }
    fun setDotMatrixEffects(enabled: Boolean) = updatePrefs { it.copy(enableDotMatrixEffects = enabled) }
    fun setMicroInteractions(enabled: Boolean) = updatePrefs { it.copy(enableMicroInteractions = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = updatePrefs { it.copy(enableHaptics = enabled) }

    // --- Behavior & v0.2 Feature Updates ---
    fun setAutoExpand(enabled: Boolean) = updatePrefs { it.copy(autoExpandOnEvent = enabled) }
    fun setNotificationDuration(sec: Int) = updatePrefs { it.copy(notificationDurationSec = sec) }
    fun setAutoCollapse(sec: Int) = updatePrefs { it.copy(autoCollapseSec = sec) }
    fun setTapAction(action: IslandTapAction) = updatePrefs { it.copy(tapAction = action) }
    fun setLongPressAction(action: IslandLongPressAction) = updatePrefs { it.copy(longPressAction = action) }
    fun setMultiEventMode(mode: MultiEventMode) = updatePrefs { it.copy(multiEventMode = mode) }
    fun setQueueBehaviorMode(mode: QueueBehaviorMode) = updatePrefs { prefs ->
        val syncedMulti = if (mode == QueueBehaviorMode.CUSTOM_FALLBACK) {
            MultiEventMode.PRIORITY_STACK
        } else if (prefs.multiEventMode == MultiEventMode.PRIORITY_STACK) {
            MultiEventMode.SHOW_COUNT_BADGE
        } else {
            prefs.multiEventMode
        }
        prefs.copy(queueBehaviorMode = mode, multiEventMode = syncedMulti)
    }
    fun setNotificationSuppressionMode(mode: NotificationSuppressionMode) =
        updatePrefs { it.copy(notificationSuppressionMode = mode) }
    fun setHideLandscape(hide: Boolean) = updatePrefs { it.copy(hideInLandscapeFullscreen = hide) }
    fun setHideWhenIdle(hide: Boolean) = updatePrefs { it.copy(hideWhenIdle = hide) }
    fun setPrivacyMaskNotifications(mask: Boolean) = updatePrefs { it.copy(privacyMaskNotifications = mask) }
    fun setPrivacyMaskOnLockscreen(mask: Boolean) = updatePrefs { it.copy(privacyMaskOnLockscreen = mask) }
    fun setHideOnLockscreen(hide: Boolean) = updatePrefs { it.copy(hideOnLockscreen = hide) }
    fun setShowSystemModeAlerts(show: Boolean) = updatePrefs { it.copy(showSystemModeAlerts = show) }
    fun setOverlayRenderMode(mode: OverlayRenderMode) = updatePrefs { it.copy(overlayRenderMode = mode) }
    fun setEnableQuickReplies(enabled: Boolean) = updatePrefs { it.copy(enableQuickReplies = enabled) }
    fun updateQuickReplyPresets(presets: List<String>) = updatePrefs {
        val cleaned = presets.map { s -> s.trim() }.filter { s -> s.isNotBlank() }.distinct().take(3)
        it.copy(quickReplyPresets = if (cleaned.isEmpty()) StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES else cleaned)
    }
    fun setEdgeSwipeControl(mode: EdgeSwipeControlMode) = updatePrefs { it.copy(edgeSwipeControl = mode) }
    fun toggleStandbyShortcut(shortcutId: String) = updatePrefs { prefs ->
        val current = prefs.standbyShortcuts.toMutableList()
        if (shortcutId in current) {
            if (current.size > 1) {
                current.remove(shortcutId)
            }
        } else {
            if (current.size >= 4) {
                current.removeAt(0)
            }
            current.add(shortcutId)
        }
        prefs.copy(standbyShortcuts = current)
    }
    fun setEnableGlyphSync(enabled: Boolean) = updatePrefs { it.copy(enableGlyphSync = enabled) }
    fun testGlyphSyncPulse() {
        val currentPrefs = preferences.value
        app.glyphSyncController.syncOnEvent(
            category = IslandEventCategory.NOTIFICATION,
            hapticsEnabled = currentPrefs.enableHaptics,
            visualState = islandState.value,
            onVisualPulse = { eventManager.triggerGlyphVisualPulse() },
        )
    }
    fun setEnableNetworkSpeedMonitor(enabled: Boolean) = updatePrefs { it.copy(enableNetworkSpeedMonitor = enabled) }

    fun movePriorityUp(category: IslandEventCategory) = updatePrefs { prefs ->
        if (category == IslandEventCategory.CALL) return@updatePrefs prefs
        val list = prefs.priorityOrder.toMutableList()
        val idx = list.indexOf(category)
        val minIndex = if (list.firstOrNull() == IslandEventCategory.CALL) 1 else 0
        if (idx > minIndex) {
            list.removeAt(idx)
            list.add(idx - 1, category)
        }
        prefs.copy(priorityOrder = list)
    }

    fun movePriorityDown(category: IslandEventCategory) = updatePrefs { prefs ->
        if (category == IslandEventCategory.CALL) return@updatePrefs prefs
        val list = prefs.priorityOrder.toMutableList()
        val idx = list.indexOf(category)
        if (idx in 0 until list.lastIndex) {
            list.removeAt(idx)
            list.add(idx + 1, category)
        }
        prefs.copy(priorityOrder = list)
    }

    fun toggleAppNotification(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAppNotificationEnabled(packageName, enabled)
        }
    }

    fun setAppNotificationRule(packageName: String, rule: AppNotificationRule) {
        viewModelScope.launch {
            prefsRepo.setAppNotificationRule(packageName, rule)
        }
    }

    fun clearBlockedApps() {
        updatePrefs {
            it.copy(
                blockedNotificationPackages = emptySet(),
                appNotificationRules = emptyMap(),
            )
        }
    }

    // --- Tools & Demo Mode ---
    fun startCountdown(seconds: Long, label: String) = app.timerEngine.startCountdown(seconds, label)
    fun startStopwatch() = app.timerEngine.startStopwatch()
    fun toggleTimerPause() = app.timerEngine.togglePauseResume()
    fun addTimerMinute() = app.timerEngine.addTimeSeconds(60L)
    fun stopTimer() = app.timerEngine.stopAndClear()

    fun triggerMusicPlusNotifDemo() {
        eventManager.triggerDemoScenario(DemoScenario.MUSIC)
        eventManager.triggerDemoScenario(DemoScenario.NOTIFICATION)
    }

    fun startRecording(): Boolean = app.audioRecorder.startRecording()
    fun toggleRecordingPause() = app.audioRecorder.togglePauseResume()
    fun stopRecording() = app.audioRecorder.stopRecording()
    fun toggleRecordingPlayback(file: File) = app.audioRecorder.togglePlayback(file)
    fun deleteRecording(file: File) = app.audioRecorder.deleteRecording(file)

    fun triggerDemo(scenario: DemoScenario) = eventManager.triggerDemoScenario(scenario)
    fun clearDemoEvents() = eventManager.clearDemoEvents()
    fun setPreviewStage(stage: IslandStage) = eventManager.setStage(stage, scheduleCollapse = false)

    private fun updatePrefs(transform: (IslandPreferences) -> IslandPreferences) {
        viewModelScope.launch { prefsRepo.update(transform) }
    }
}
