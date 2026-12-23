package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.DotIslandApplication
import com.example.OverlayHostStatus
import com.example.core.engine.DemoScenario
import com.example.core.system.DeviceCutoutCalibrator
import com.example.core.system.DiagnosticsFormatter
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InstalledAppInfo
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.NothingDevicePreset
import com.example.core.system.OtaDownloadState
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.core.system.RecorderSnapshot
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.AppearanceQuickBundle
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.FullPanelToolCatalog
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NothingThemePreset
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.OnboardingSetupPreset
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.QueueBehaviorMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.overlay.IslandActionDispatcher
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

data class UiSnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

data class IslandGeometrySnapshot(
    val capsuleDensity: CapsuleDensity,
    val compactWidthDp: Float,
    val compactHeightDp: Float,
    val verticalOffsetDp: Float,
    val horizontalOffsetDp: Float,
    val cornerRadiusDp: Float,
    val transparencyAlpha: Float,
    val accentColorId: String,
    val showCameraCutoutHole: Boolean,
    val expandBelowCamera: Boolean,
    val enableLiquidMetaball: Boolean,
    val deviceProfileId: String,
) {
    companion object {
        fun fromPrefs(prefs: IslandPreferences): IslandGeometrySnapshot = IslandGeometrySnapshot(
            capsuleDensity = prefs.capsuleDensity,
            compactWidthDp = prefs.compactWidthDp,
            compactHeightDp = prefs.compactHeightDp,
            verticalOffsetDp = prefs.verticalOffsetDp,
            horizontalOffsetDp = prefs.horizontalOffsetDp,
            cornerRadiusDp = prefs.cornerRadiusDp,
            transparencyAlpha = prefs.transparencyAlpha,
            accentColorId = prefs.accentColorId,
            showCameraCutoutHole = prefs.showCameraCutoutHole,
            expandBelowCamera = prefs.expandBelowCamera,
            enableLiquidMetaball = prefs.enableLiquidMetaball,
            deviceProfileId = prefs.deviceProfileId,
        )
    }

    fun applyTo(prefs: IslandPreferences): IslandPreferences = prefs.copy(
        capsuleDensity = capsuleDensity,
        compactWidthDp = compactWidthDp,
        compactHeightDp = compactHeightDp,
        verticalOffsetDp = verticalOffsetDp,
        horizontalOffsetDp = horizontalOffsetDp,
        cornerRadiusDp = cornerRadiusDp,
        transparencyAlpha = transparencyAlpha,
        accentColorId = accentColorId,
        showCameraCutoutHole = showCameraCutoutHole,
        expandBelowCamera = expandBelowCamera,
        enableLiquidMetaball = enableLiquidMetaball,
        deviceProfileId = deviceProfileId,
    )
}

class DotIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DotIslandApplication
    private val prefsRepo = app.preferencesRepository
    private val eventManager = app.eventManager

    val actionDispatcher = IslandActionDispatcher(app)

    // Immediate in-memory override during rapid slider drags and preset taps to keep preview 60fps
    // while coalescing DataStore disk commits and preserving FIFO ordering.
    private val _optimisticPrefs = MutableStateFlow<IslandPreferences?>(null)
    private var sliderCommitJob: Job? = null
    private var optimisticVersion = 0L
    private var pendingSliderApplier: ((IslandPreferences) -> IslandPreferences)? = null
    private val prefsWriteMutex = Mutex()

    val preferences: StateFlow<IslandPreferences> = combine(
        prefsRepo.preferencesFlow,
        _optimisticPrefs,
    ) { persisted, optimistic ->
        optimistic ?: persisted
    }.stateIn(viewModelScope, SharingStarted.Eagerly, IslandPreferences())

    val islandState: StateFlow<IslandState> = eventManager.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, IslandState())

    val audioVisualizerBandsFlow: StateFlow<List<Float>> = eventManager.audioVisualizerBandsFlow

    // Isolated live preview stage inside the app UI — never hijacks the real system overlay
    private val _previewStage = MutableStateFlow(IslandStage.COMPACT)
    val previewStage: StateFlow<IslandStage> = _previewStage.asStateFlow()

    val timerSnapshot: StateFlow<InternalTimerSnapshot> = app.timerEngine.snapshot
        .stateIn(viewModelScope, SharingStarted.Eagerly, InternalTimerSnapshot())

    val timerSnapshots: StateFlow<List<InternalTimerSnapshot>> = app.timerEngine.snapshots
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _pendingDeletedRecordingPaths = MutableStateFlow<Set<String>>(emptySet())
    private val recordingDeleteJobs = mutableMapOf<String, Job>()

    val recorderSnapshot: StateFlow<RecorderSnapshot> = combine(
        app.audioRecorder.snapshot,
        _pendingDeletedRecordingPaths,
    ) { snapshot, pendingDeleted ->
        if (pendingDeleted.isEmpty()) {
            snapshot
        } else {
            snapshot.copy(
                savedFiles = snapshot.savedFiles.filterNot { it.file.absolutePath in pendingDeleted },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RecorderSnapshot())

    private val _snackbarEvents = MutableSharedFlow<UiSnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<UiSnackbarEvent> = _snackbarEvents.asSharedFlow()

    val overlayHostStatus: StateFlow<OverlayHostStatus> = app.overlayHostStatus
    val overlayHostError: StateFlow<String?> = app.overlayHostError

    private val _permissions = MutableStateFlow(PermissionsChecker.snapshot(app))
    val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _updateCheckLoading = MutableStateFlow(false)
    val updateCheckLoading: StateFlow<Boolean> = _updateCheckLoading.asStateFlow()

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateCheckResult: StateFlow<UpdateCheckResult?> = _updateCheckResult.asStateFlow()

    private val _otaDownloadState = MutableStateFlow<OtaDownloadState>(OtaDownloadState.Idle)
    val otaDownloadState: StateFlow<OtaDownloadState> = _otaDownloadState.asStateFlow()

    private val _showStartupOtaPrompt = MutableStateFlow(false)
    val showStartupOtaPrompt: StateFlow<Boolean> = _showStartupOtaPrompt.asStateFlow()

    private val _showPostUpdateFeedbackDialog = MutableStateFlow(false)
    val showPostUpdateFeedbackDialog: StateFlow<Boolean> = _showPostUpdateFeedbackDialog.asStateFlow()

    private val geometryUndoStack = ArrayDeque<IslandGeometrySnapshot>()
    private val _canUndoGeometry = MutableStateFlow(false)
    val canUndoGeometry: StateFlow<Boolean> = _canUndoGeometry.asStateFlow()
    private var lastSliderSnapshotAtMs: Long = 0L

    private val _configTransferStatus = MutableStateFlow<String?>(null)
    val configTransferStatus: StateFlow<String?> = _configTransferStatus.asStateFlow()

    private var activateOnPermissionReady: Boolean = false
    private var startupOtaChecked: Boolean = false
    private var otaDownloadJob: Job? = null

    val isGlyphHardwareAvailable: Boolean =
        app.glyphSyncController.isNothingGlyphRuntimeSupported()

    init {
        viewModelScope.launch {
            val loaded = prefsRepo.preferencesFlow.first()
            val shouldShowWelcome = loaded.onboardingCompleted && (
                !loaded.hasShownWelcomeFeedbackPrompt ||
                    (loaded.lastFeedbackPromptVersionCode < BuildConfig.VERSION_CODE &&
                        shouldShowPostUpdateFeedback(app, loaded, BuildConfig.VERSION_CODE))
                )
            if (shouldShowWelcome) {
                _showPostUpdateFeedbackDialog.value = true
            } else if (loaded.onboardingCompleted &&
                loaded.lastSeenAppVersionCode < BuildConfig.VERSION_CODE
            ) {
                prefsRepo.update { current ->
                    current.copy(
                        lastSeenAppVersionCode = maxOf(current.lastSeenAppVersionCode, BuildConfig.VERSION_CODE),
                    )
                }
            }
            if (!startupOtaChecked && loaded.onboardingCompleted && loaded.autoCheckUpdates) {
                startupOtaChecked = true
                checkForAppUpdate(isAutoStartup = true)
            }
            delay(200L)
            refreshApps()
        }
    }

    fun requestActivationAfterPermissions() {
        activateOnPermissionReady = true
    }

    fun refreshPermissions() {
        val snap = PermissionsChecker.snapshot(app)
        _permissions.value = snap
        app.mediaSessionMonitor.refreshIfPermitted()
        app.systemHardwareController.refreshAudioProfileState()
        viewModelScope.launch {
            val currentPrefs = if (app.hasLoadedPreferences.value) {
                eventManager.preferences.value
            } else {
                prefsRepo.preferencesFlow.first()
            }
            if (activateOnPermissionReady && snap.anyOverlayReady && !currentPrefs.islandEnabled) {
                activateOnPermissionReady = false
                prefsRepo.update { it.copy(islandEnabled = true) }
                app.syncOverlayService(true)
            } else if (currentPrefs.islandEnabled && snap.anyOverlayReady) {
                activateOnPermissionReady = false
                app.syncOverlayService(true)
            } else {
                app.refreshOverlayHostStatus(
                    enabled = currentPrefs.islandEnabled,
                    mode = currentPrefs.overlayRenderMode,
                    permissions = snap,
                )
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _installedApps.value = app.installedAppsRepository.loadLaunchableApps()
            _appsLoading.value = false
        }
    }

    fun applyOnboardingSetupPreset(preset: OnboardingSetupPreset) {
        updatePrefs { it.withOnboardingPreset(preset) }
    }

    fun completeOnboarding(
        enableIslandImmediately: Boolean,
        preset: OnboardingSetupPreset? = null,
    ) {
        viewModelScope.launch {
            val canOverlay = PermissionsChecker.snapshot(app).anyOverlayReady
            val active = enableIslandImmediately && canOverlay
            activateOnPermissionReady = false
            var showWelcomeAfterOnboarding = false
            prefsRepo.update { current ->
                showWelcomeAfterOnboarding = !current.hasShownWelcomeFeedbackPrompt
                val withPreset = preset?.let { current.withOnboardingPreset(it) } ?: current
                withPreset.copy(
                    onboardingCompleted = true,
                    islandEnabled = active,
                    lastSeenAppVersionCode = maxOf(withPreset.lastSeenAppVersionCode, BuildConfig.VERSION_CODE),
                )
            }
            if (showWelcomeAfterOnboarding) {
                _showPostUpdateFeedbackDialog.value = true
            }
            app.syncOverlayService(active)
        }
    }

    fun dismissPostUpdateFeedbackDialog() {
        _showPostUpdateFeedbackDialog.value = false
        updatePrefs {
            it.copy(
                hasShownWelcomeFeedbackPrompt = true,
                lastSeenAppVersionCode = maxOf(it.lastSeenAppVersionCode, BuildConfig.VERSION_CODE),
                lastFeedbackPromptVersionCode = maxOf(it.lastFeedbackPromptVersionCode, BuildConfig.VERSION_CODE),
            )
        }
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val canOverlay = PermissionsChecker.snapshot(app).anyOverlayReady
            val effective = enabled && canOverlay
            activateOnPermissionReady = enabled && !canOverlay
            prefsRepo.update { it.copy(islandEnabled = effective) }
            app.syncOverlayService(effective)
        }
    }

    fun restartOverlayService() {
        val snap = PermissionsChecker.snapshot(app)
        _permissions.value = snap
        viewModelScope.launch {
            val currentPrefs = if (app.hasLoadedPreferences.value) {
                eventManager.preferences.value
            } else {
                prefsRepo.preferencesFlow.first()
            }
            if (!currentPrefs.islandEnabled && snap.anyOverlayReady) {
                activateOnPermissionReady = false
                prefsRepo.update { it.copy(islandEnabled = true) }
                app.syncOverlayService(true)
            } else {
                app.restartOverlayService()
            }
        }
    }

    // --- Language Selection ---
    fun setAppLanguage(language: AppLanguage) = updatePrefs { prefs ->
        val swappedQuickReplies = when (prefs.quickReplyPresets) {
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES,
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES_ES,
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES_PT,
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES_FR,
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES_DE,
            StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES_IT -> StandbyShortcutCatalog.defaultQuickReplies(language)
            else -> prefs.quickReplyPresets
        }
        prefs.copy(
            appLanguage = language,
            quickReplyPresets = swappedQuickReplies,
        )
    }

    fun emitSnackbar(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _snackbarEvents.tryEmit(UiSnackbarEvent(message = message, actionLabel = actionLabel, onAction = onAction))
    }

    // --- Appearance & Visual Personalization ---
    fun updateCapsuleDensity(density: CapsuleDensity) {
        pushGeometrySnapshotIfChanged(preferences.value)
        updatePrefs { it.copy(capsuleDensity = density) }
    }
    fun updateCompactWidth(dp: Float) = updateGeometrySliderPref { it.copy(compactWidthDp = dp) }
    fun updateCompactHeight(dp: Float) = updateGeometrySliderPref { it.copy(compactHeightDp = dp) }
    fun updateVerticalOffset(dp: Float) = updateGeometrySliderPref { it.copy(verticalOffsetDp = dp) }
    fun updateHorizontalOffset(dp: Float) = updateGeometrySliderPref { it.copy(horizontalOffsetDp = dp) }
    fun updateCornerRadius(dp: Float) = updateGeometrySliderPref { it.copy(cornerRadiusDp = dp) }
    fun updateTransparency(alpha: Float) = updateGeometrySliderPref { it.copy(transparencyAlpha = alpha) }
    fun updateAccentColor(id: String) = updatePrefs { it.copy(accentColorId = id) }
    fun setShowCameraCutout(show: Boolean) {
        pushGeometrySnapshotIfChanged(preferences.value)
        updatePrefs { it.copy(showCameraCutoutHole = show) }
    }
    fun setExpandBelowCamera(expand: Boolean) {
        pushGeometrySnapshotIfChanged(preferences.value)
        updatePrefs { it.copy(expandBelowCamera = expand) }
    }
    fun setEnableSplitPill(enabled: Boolean) = updatePrefs { it.copy(enableSplitPill = enabled) }
    fun setEnableLiquidMetaball(enabled: Boolean) = updatePrefs { it.copy(enableLiquidMetaball = enabled) }
    fun setEnableRealAudioVisualizer(enabled: Boolean) = updatePrefs { it.copy(enableRealAudioVisualizer = enabled) }
    fun setEnableAlbumArtTinting(enabled: Boolean) = updatePrefs { it.copy(enableAlbumArtTinting = enabled) }
    fun setEnableMarqueeText(enabled: Boolean) = updatePrefs { it.copy(enableMarqueeText = enabled) }
    fun setEnableBounceFeedback(enabled: Boolean) = updatePrefs { it.copy(enableBounceFeedback = enabled) }
    fun setEnableAodMinimalMode(enabled: Boolean) = updatePrefs { it.copy(enableAodMinimalMode = enabled) }
    fun setEnableAodBurnInShift(enabled: Boolean) = updatePrefs { it.copy(enableAodBurnInShift = enabled) }
    fun setVisualizerStyle(style: VisualizerStyle) = updatePrefs { it.copy(visualizerStyle = style) }
    fun setEnableEdgeVipGlow(enabled: Boolean) = updatePrefs { it.copy(enableEdgeVipGlow = enabled) }
    fun setEnableOutdoorHighContrast(enabled: Boolean) = updatePrefs { it.copy(enableOutdoorHighContrast = enabled) }

    fun applyDevicePreset(preset: NothingDevicePreset) {
        pushGeometrySnapshotIfChanged(preferences.value)
        updatePrefs { prefs ->
            prefs.copy(
                deviceProfileId = preset.id,
                compactWidthDp = preset.defaultWidthDp,
                compactHeightDp = preset.defaultHeightDp,
                verticalOffsetDp = preset.defaultVerticalOffsetDp,
                horizontalOffsetDp = preset.defaultHorizontalOffsetDp,
                cornerRadiusDp = preset.defaultCornerRadiusDp,
                showCameraCutoutHole = preset.showCutoutGap,
            )
        }
    }

    fun autoCalibrateCutoutFromHardware(): Boolean {
        pushGeometrySnapshotIfChanged(preferences.value)
        val suggestion = DeviceCutoutCalibrator.suggestCalibration(
            cutout = islandState.value.cutoutTelemetry,
            requestedPresetId = "auto",
        )
        updatePrefs { prefs ->
            prefs.copy(
                deviceProfileId = suggestion.preset.id,
                compactWidthDp = suggestion.compactWidthDp,
                compactHeightDp = suggestion.compactHeightDp,
                verticalOffsetDp = suggestion.verticalOffsetDp,
                horizontalOffsetDp = suggestion.horizontalOffsetDp,
                cornerRadiusDp = suggestion.preset.defaultCornerRadiusDp,
                showCameraCutoutHole = suggestion.showCameraCutoutHole,
            )
        }
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage)
        emitSnackbar(strings.system.calibrationSyncedMsg)
        return suggestion.measuredFromHardware
    }

    fun applyThemePreset(preset: NothingThemePreset) {
        pushGeometrySnapshotIfChanged(preferences.value)
        updatePrefs { prefs ->
            prefs.copy(
                capsuleDensity = preset.density,
                compactWidthDp = 136f,
                compactHeightDp = 36f,
                cornerRadiusDp = preset.cornerRadiusDp,
                transparencyAlpha = preset.transparencyAlpha,
                accentColorId = preset.accentColorId,
                showCameraCutoutHole = preset.showCameraCutoutHole,
                expandBelowCamera = true,
                enableLiquidMetaball = preset.enableLiquidMetaball,
            )
        }
    }

    fun applyAppearancePreset(presetId: String) {
        applyThemePreset(NothingThemePreset.fromId(presetId))
    }

    fun applyAppearanceQuickBundle(bundle: AppearanceQuickBundle) {
        pushGeometrySnapshotIfChanged(preferences.value)
        val lang = preferences.value.appLanguage
        updatePrefs { it.withQuickBundle(bundle) }
        val strings = AppStringsCatalog.forLanguage(lang)
        emitSnackbar(strings.appearance.bundleAppliedFeedback(bundle.title(lang)))
    }

    fun resetAppearance() {
        val current = _optimisticPrefs.value ?: preferences.value
        pushGeometrySnapshotIfChanged(current)
        val lang = current.appLanguage
        sliderCommitJob?.cancel()
        pendingSliderApplier = null
        val gen = ++optimisticVersion
        _optimisticPrefs.value = null
        viewModelScope.launch {
            prefsWriteMutex.withLock {
                prefsRepo.resetAppearanceDefaults()
                if (optimisticVersion == gen) {
                    _optimisticPrefs.value = null
                }
            }
        }
        emitSnackbar(AppStringsCatalog.forLanguage(lang).appearance.resetFeedback)
    }

    fun undoLastGeometryAdjustment(): Boolean {
        val previous = geometryUndoStack.removeLastOrNull() ?: return false
        _canUndoGeometry.value = geometryUndoStack.isNotEmpty()
        lastSliderSnapshotAtMs = 0L
        updatePrefs { previous.applyTo(it) }
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage)
        emitSnackbar(strings.appearance.undoAppliedFeedback)
        return true
    }

    private fun pushGeometrySnapshotIfChanged(sourcePrefs: IslandPreferences) {
        val snap = IslandGeometrySnapshot.fromPrefs(sourcePrefs)
        if (geometryUndoStack.lastOrNull() == snap) return
        if (geometryUndoStack.size >= 15) {
            geometryUndoStack.removeFirst()
        }
        geometryUndoStack.addLast(snap)
        _canUndoGeometry.value = true
    }

    private fun updateGeometrySliderPref(transform: (IslandPreferences) -> IslandPreferences) {
        val now = SystemClock.elapsedRealtime()
        val current = _optimisticPrefs.value ?: preferences.value
        if (pendingSliderApplier == null && (lastSliderSnapshotAtMs == 0L || (now - lastSliderSnapshotAtMs) > 600L)) {
            pushGeometrySnapshotIfChanged(current)
        }
        lastSliderSnapshotAtMs = now
        updateSliderPref(transform)
    }

    // --- Animation Updates ---
    fun updateAnimationProfile(profile: AnimationProfile) = updatePrefs { it.copy(animationProfile = profile) }
    fun updateAnimationSpeed(speed: Float) = updateSliderPref { it.copy(animationSpeed = speed) }
    fun updateAnimationIntensity(intensity: Float) = updateSliderPref { it.copy(animationIntensity = intensity) }
    fun setDotMatrixEffects(enabled: Boolean) = updatePrefs { it.copy(enableDotMatrixEffects = enabled) }
    fun setMicroInteractions(enabled: Boolean) = updatePrefs { it.copy(enableMicroInteractions = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = updatePrefs { it.copy(enableHaptics = enabled) }

    // --- Behavior, Landscape & Smart Feature Updates ---
    fun setAutoExpand(enabled: Boolean) = updatePrefs { it.copy(autoExpandOnEvent = enabled) }
    fun setNotificationDuration(sec: Int) = updatePrefs { it.copy(notificationDurationSec = sec) }
    fun setAutoCollapse(sec: Int) = updatePrefs { it.copy(autoCollapseSec = sec) }
    fun setTapAction(action: IslandTapAction) = updatePrefs { it.copy(tapAction = action) }
    fun setLongPressAction(action: IslandLongPressAction) = updatePrefs { it.copy(longPressAction = action) }
    fun setCompactDoubleTapAction(action: CompactDoubleTapAction) = updatePrefs { it.copy(compactDoubleTapAction = action) }
    fun setCompactHorizontalSwipeAction(action: CompactSwipeAction) = updatePrefs { it.copy(compactHorizontalSwipeAction = action) }
    fun setDismissSwipeBehavior(behavior: DismissSwipeBehavior) = updatePrefs { it.copy(dismissSwipeBehavior = behavior) }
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
    fun setLandscapeBehavior(behavior: LandscapeBehavior) = updatePrefs {
        it.copy(landscapeBehavior = behavior)
    }
    fun setHideWhenStatusBarHidden(hide: Boolean) = updatePrefs { it.copy(hideWhenStatusBarHidden = hide) }
    fun setHideWhenIdle(hide: Boolean) = updatePrefs { it.copy(hideWhenIdle = hide) }
    fun setPrivacyMaskNotifications(mask: Boolean) = updatePrefs { it.copy(privacyMaskNotifications = mask) }
    fun setPrivacyMaskOnLockscreen(mask: Boolean) = updatePrefs { it.copy(privacyMaskOnLockscreen = mask) }
    fun setHideOnLockscreen(hide: Boolean) = updatePrefs { it.copy(hideOnLockscreen = hide) }
    fun setShowSystemModeAlerts(show: Boolean) = updatePrefs { it.copy(showSystemModeAlerts = show) }
    fun setOverlayRenderMode(mode: OverlayRenderMode) = updatePrefs { it.copy(overlayRenderMode = mode) }
    fun setEnableQuickReplies(enabled: Boolean) = updatePrefs { it.copy(enableQuickReplies = enabled) }
    fun setEnableVoiceQuickReply(enabled: Boolean) = updatePrefs { it.copy(enableVoiceQuickReply = enabled) }
    fun setEnableOtpDetector(enabled: Boolean) = updatePrefs { it.copy(enableOtpDetector = enabled) }
    fun setEnableSmartNotifGrouping(enabled: Boolean) = updatePrefs { it.copy(enableSmartNotifGrouping = enabled) }
    fun setAutoDndOnPomodoro(enabled: Boolean) = updatePrefs { it.copy(autoDndOnPomodoro = enabled) }
    fun setShowBluetoothAudioBattery(enabled: Boolean) = updatePrefs { it.copy(showBluetoothAudioBattery = enabled) }

    fun updateQuickReplyPresets(presets: List<String>) = updatePrefs {
        val cleaned = presets.map { s -> s.trim() }.filter { s -> s.isNotBlank() }.distinct().take(3)
        it.copy(
            quickReplyPresets = if (cleaned.isEmpty()) {
                StandbyShortcutCatalog.defaultQuickReplies(it.appLanguage)
            } else {
                cleaned
            },
        )
    }
    fun setEdgeSwipeControl(mode: EdgeSwipeControlMode) = updatePrefs { it.copy(edgeSwipeControl = mode) }

    fun toggleStandbyShortcut(shortcutId: String) = updatePrefs { prefs ->
        val current = normalizeStandbySlots(prefs.standbyShortcuts).toMutableList()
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

    fun setStandbyShortcutAtSlot(slotIndex: Int, shortcutId: String) = updatePrefs { prefs ->
        val cleanId = shortcutId.trim()
        if (cleanId.isBlank()) return@updatePrefs prefs
        val slots = normalizeStandbySlots(prefs.standbyShortcuts).toMutableList()
        while (slots.size < 4) {
            val fill = StandbyShortcutCatalog.ALL_BUILT_IN_TOOLS.firstOrNull { it !in slots }
                ?: StandbyShortcutCatalog.DEFAULT_SHORTCUTS.first()
            slots.add(fill)
        }
        val idx = slotIndex.coerceIn(0, slots.lastIndex)
        val existingIdx = slots.indexOf(cleanId)
        if (existingIdx in slots.indices && existingIdx != idx) {
            val previous = slots[idx]
            slots[idx] = cleanId
            slots[existingIdx] = previous
        } else {
            slots[idx] = cleanId
        }
        prefs.copy(standbyShortcuts = slots.distinct().take(4))
    }

    fun moveStandbyShortcut(fromIndex: Int, toIndex: Int) = updatePrefs { prefs ->
        val slots = normalizeStandbySlots(prefs.standbyShortcuts).toMutableList()
        while (slots.size < 4) {
            val fill = StandbyShortcutCatalog.ALL_BUILT_IN_TOOLS.firstOrNull { it !in slots }
                ?: StandbyShortcutCatalog.DEFAULT_SHORTCUTS.first()
            slots.add(fill)
        }
        if (fromIndex !in slots.indices || toIndex !in slots.indices || fromIndex == toIndex) {
            return@updatePrefs prefs
        }
        val temp = slots[fromIndex]
        slots[fromIndex] = slots[toIndex]
        slots[toIndex] = temp
        prefs.copy(standbyShortcuts = slots)
    }

    fun resetStandbyShortcuts() = updatePrefs { prefs ->
        prefs.copy(standbyShortcuts = StandbyShortcutCatalog.DEFAULT_SHORTCUTS)
    }

    private fun normalizeStandbySlots(raw: List<String>): List<String> {
        val distinct = raw.map { it.trim() }.filter { it.isNotBlank() }.distinct().toMutableList()
        if (distinct.isEmpty()) return StandbyShortcutCatalog.DEFAULT_SHORTCUTS
        return distinct.take(4)
    }

    fun setEnableGlyphSync(enabled: Boolean) = updatePrefs { it.copy(enableGlyphSync = enabled) }
    fun setEnableGlyphProgressBar(enabled: Boolean) = updatePrefs { it.copy(enableGlyphProgressBar = enabled) }
    fun setGlyphCallPattern(pattern: GlyphPatternStyle) = updatePrefs { it.copy(glyphCallPattern = pattern) }
    fun setGlyphCallIntensity(intensity: Float) = updateSliderPref {
        it.copy(glyphCallIntensity = intensity.coerceIn(0.25f, 1.0f))
    }
    fun setGlyphVipPattern(pattern: GlyphPatternStyle) = updatePrefs { it.copy(glyphVipPattern = pattern) }
    fun setGlyphVipIntensity(intensity: Float) = updateSliderPref {
        it.copy(glyphVipIntensity = intensity.coerceIn(0.25f, 1.0f))
    }
    fun setGlyphDeliveryPattern(pattern: GlyphPatternStyle) = updatePrefs { it.copy(glyphDeliveryPattern = pattern) }
    fun setGlyphDeliveryIntensity(intensity: Float) = updateSliderPref {
        it.copy(glyphDeliveryIntensity = intensity.coerceIn(0.25f, 1.0f))
    }
    fun setAppGlyphPattern(packageName: String, pattern: GlyphPatternStyle?) = updatePrefs { prefs ->
        val next = prefs.appGlyphPatterns.toMutableMap()
        if (pattern == null) {
            next.remove(packageName)
        } else {
            next[packageName] = pattern
        }
        prefs.copy(appGlyphPatterns = next)
    }

    // --- Full Panel Studio Customization ---
    fun setFullPanelShowHeaderCount(show: Boolean) = updatePrefs { it.copy(fullPanelShowHeaderCount = show) }
    fun setFullPanelShowSubTabs(show: Boolean) = updatePrefs { it.copy(fullPanelShowSubTabs = show) }
    fun setFullPanelShowEventSwitcher(show: Boolean) = updatePrefs { it.copy(fullPanelShowEventSwitcher = show) }
    fun setFullPanelShowPauseBar(show: Boolean) = updatePrefs { it.copy(fullPanelShowPauseBar = show) }
    fun setFullPanelShowTimerPresets(show: Boolean) = updatePrefs { it.copy(fullPanelShowTimerPresets = show) }
    fun setFullPanelShowQuickTools(show: Boolean) = updatePrefs { it.copy(fullPanelShowQuickTools = show) }

    fun toggleFullPanelTimerPresetSec(seconds: Int) = updatePrefs { prefs ->
        val current = prefs.fullPanelTimerPresetsSec.toMutableList()
        if (seconds in current) {
            if (current.size > 1) current.remove(seconds)
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(seconds.coerceIn(60, 10800))
        }
        prefs.copy(fullPanelTimerPresetsSec = current.sorted())
    }

    fun toggleFullPanelQuickTool(toolId: String) = updatePrefs { prefs ->
        if (toolId !in FullPanelToolCatalog.ALL_TOOLS) return@updatePrefs prefs
        val current = prefs.fullPanelQuickTools.toMutableList()
        if (toolId in current) {
            if (current.size > 1) current.remove(toolId)
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(toolId)
        }
        prefs.copy(fullPanelQuickTools = current)
    }

    fun moveFullPanelQuickTool(fromIndex: Int, toIndex: Int) = updatePrefs { prefs ->
        val list = prefs.fullPanelQuickTools.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
            return@updatePrefs prefs
        }
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        prefs.copy(fullPanelQuickTools = list)
    }

    fun resetFullPanelDefaults() = updatePrefs { prefs ->
        prefs.copy(
            fullPanelShowHeaderCount = true,
            fullPanelShowSubTabs = true,
            fullPanelShowEventSwitcher = true,
            fullPanelShowPauseBar = true,
            fullPanelShowTimerPresets = true,
            fullPanelShowQuickTools = true,
            fullPanelTimerPresetsSec = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
            fullPanelQuickTools = FullPanelToolCatalog.DEFAULT_TOOLS,
        )
    }

    fun toggleEssentialPackage(packageName: String) = updatePrefs { prefs ->
        val next = if (packageName in prefs.essentialPackages) {
            prefs.essentialPackages - packageName
        } else {
            prefs.essentialPackages + packageName
        }
        prefs.copy(essentialPackages = next)
    }
    fun addEssentialSender(sender: String) {
        val clean = sender.trim()
        if (clean.isBlank()) return
        updatePrefs { prefs ->
            prefs.copy(essentialSenders = (prefs.essentialSenders + clean).distinctBy { it.lowercase() }.take(8))
        }
    }
    fun removeEssentialSender(sender: String) = updatePrefs { prefs ->
        prefs.copy(essentialSenders = prefs.essentialSenders.filterNot { it.equals(sender, ignoreCase = true) })
    }
    fun setEnableOptimalChargeAlarm(enabled: Boolean) = updatePrefs { it.copy(enableOptimalChargeAlarm = enabled) }
    fun setOptimalChargeTargetPercent(percent: Int) = updatePrefs {
        it.copy(optimalChargeTargetPercent = percent.coerceIn(70, 100))
    }
    fun setEnableClipVault(enabled: Boolean) = updatePrefs { it.copy(enableClipVault = enabled) }
    fun setEnableBurstAntiSpam(enabled: Boolean) = updatePrefs { it.copy(enableBurstAntiSpam = enabled) }
    fun setEnableLiveActivities(enabled: Boolean) = updatePrefs { it.copy(enableLiveActivities = enabled) }
    fun testGlyphPatternPreview(
        style: GlyphPatternStyle = preferences.value.glyphVipPattern,
        intensity: Float = preferences.value.glyphVipIntensity,
    ) {
        val currentPrefs = preferences.value
        app.glyphSyncController.triggerGlyphPattern(
            style = style,
            intensity = intensity,
            hapticsEnabled = currentPrefs.enableHaptics,
            onVisualPulse = { eventManager.triggerGlyphVisualPulse() },
        )
    }
    fun testGlyphSyncPulse() {
        val currentPrefs = preferences.value
        testGlyphPatternPreview(
            style = currentPrefs.glyphVipPattern,
            intensity = currentPrefs.glyphVipIntensity,
        )
    }
    fun setEnableNetworkSpeedMonitor(enabled: Boolean) = updatePrefs { it.copy(enableNetworkSpeedMonitor = enabled) }
    fun setCallsModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableCallsModule = enabled) }
    fun setNavigationModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableNavigationModule = enabled) }
    fun setMediaModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableMediaModule = enabled) }
    fun setTimersModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableTimersModule = enabled) }
    fun setAudioRecorderModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableAudioRecorderModule = enabled) }
    fun setBatteryBluetoothModuleEnabled(enabled: Boolean) = updatePrefs { it.copy(enableBatteryBluetoothModule = enabled) }
    fun setEnableContextSmartGestures(enabled: Boolean) = updatePrefs { it.copy(enableContextSmartGestures = enabled) }
    fun setEnableSmartFullscreenSuppression(enabled: Boolean) = updatePrefs { it.copy(enableSmartFullscreenSuppression = enabled) }
    fun setEnableShareShelf(enabled: Boolean) = updatePrefs { it.copy(enableShareShelf = enabled) }

    // --- OTA Update Controls ---
    fun updateRepoSlug(slug: String) = updatePrefs { it.copy(updateRepoSlug = slug.trim().ifBlank { "Dragon56YT/Dot-Island" }) }
    fun setAutoCheckUpdates(enabled: Boolean) = updatePrefs { it.copy(autoCheckUpdates = enabled) }
    fun updateGithubToken(token: String) = updatePrefs { it.copy(githubUpdateToken = token.trim()) }

    fun dismissUpdateForLater(version: String) {
        _showStartupOtaPrompt.value = false
        updatePrefs { it.copy(dismissedUpdateVersion = version.trim()) }
    }

    fun dismissStartupPromptOnly() {
        _showStartupOtaPrompt.value = false
    }

    fun resetOtaDownloadState() {
        otaDownloadJob?.cancel()
        _otaDownloadState.value = OtaDownloadState.Idle
    }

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
        setAppNotificationRule(
            packageName = packageName,
            rule = if (enabled) AppNotificationRule.FOLLOW_GLOBAL else AppNotificationRule.BLOCKED,
        )
    }

    fun setAppNotificationRule(packageName: String, rule: AppNotificationRule) {
        updatePrefs { prefs ->
            val nextRules = prefs.appNotificationRules.toMutableMap()
            if (rule == AppNotificationRule.FOLLOW_GLOBAL) {
                nextRules.remove(packageName)
            } else {
                nextRules[packageName] = rule
            }
            val nextBlocked = if (rule == AppNotificationRule.BLOCKED) {
                prefs.blockedNotificationPackages + packageName
            } else {
                prefs.blockedNotificationPackages - packageName
            }
            prefs.copy(
                blockedNotificationPackages = nextBlocked,
                appNotificationRules = nextRules,
            )
        }
    }

    fun addNotificationKeywordFilter(keyword: String) {
        val clean = keyword.trim().lowercase()
        if (clean.isBlank()) return
        updatePrefs { prefs ->
            prefs.copy(notificationKeywordFilters = (prefs.notificationKeywordFilters + clean).distinct().take(20))
        }
    }

    fun removeNotificationKeywordFilter(keyword: String) {
        updatePrefs { prefs ->
            prefs.copy(notificationKeywordFilters = prefs.notificationKeywordFilters.filterNot { it.equals(keyword, ignoreCase = true) })
        }
    }

    fun setAppCapsuleProfile(packageName: String, profile: AppCapsuleProfile) {
        updatePrefs { prefs ->
            val next = prefs.appCapsuleProfiles.toMutableMap()
            if (profile == AppCapsuleProfile.FOLLOW_GLOBAL) {
                next.remove(packageName)
            } else {
                next[packageName] = profile
            }
            prefs.copy(appCapsuleProfiles = next)
        }
    }

    fun clearBlockedApps() {
        updatePrefs {
            it.copy(
                blockedNotificationPackages = emptySet(),
                appNotificationRules = emptyMap(),
                appCapsuleProfiles = emptyMap(),
                notificationKeywordFilters = emptyList(),
            )
        }
    }

    // --- Easy Backup / Update Support ---
    fun buildExportConfigJson(): String = PreferencesRepository.exportConfigJson(preferences.value)

    fun notifyConfigExported(copiedToClipboard: Boolean = false) {
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage).system
        val msg = if (copiedToClipboard) strings.statusExportedCopied else strings.backupSavedMsg
        _configTransferStatus.value = msg
        emitSnackbar(msg)
    }

    fun importConfigJson(rawJson: String): Boolean {
        val current = preferences.value
        val parsed = PreferencesRepository.importConfigJson(rawJson, current)
        return if (parsed != null) {
            sliderCommitJob?.cancel()
            pendingSliderApplier = null
            val target = parsed.copy(onboardingCompleted = true)
            val gen = ++optimisticVersion
            _optimisticPrefs.value = target
            viewModelScope.launch {
                prefsWriteMutex.withLock {
                    prefsRepo.update { target }
                    if (optimisticVersion == gen) {
                        _optimisticPrefs.value = null
                    }
                }
            }
            val strings = AppStringsCatalog.forLanguage(target.appLanguage)
            _configTransferStatus.value = strings.system.statusImportSuccess
            emitSnackbar(strings.system.backupImportedMsg)
            true
        } else {
            val strings = AppStringsCatalog.forLanguage(current.appLanguage)
            _configTransferStatus.value = strings.system.statusImportInvalid
            emitSnackbar(strings.system.statusImportInvalid)
            false
        }
    }

    fun setConfigTransferStatus(message: String?) {
        _configTransferStatus.value = message
    }

    fun buildDiagnosticsReport(): String = DiagnosticsFormatter.format(
        context = app,
        prefs = preferences.value,
        permissions = permissions.value,
        cutoutTelemetry = islandState.value.cutoutTelemetry,
        hostStatus = overlayHostStatus.value,
        hostError = overlayHostError.value,
        activeEventsCount = islandState.value.activeEvents.size,
        glyphHardwareSupported = isGlyphHardwareAvailable,
    )

    fun notifyDiagnosticsCopied() {
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage)
        emitSnackbar(strings.system.diagnosticsCopiedMsg)
    }

    fun checkForAppUpdate(isAutoStartup: Boolean = false) {
        if (_updateCheckLoading.value) return
        viewModelScope.launch {
            val currentPrefs = preferences.value
            _updateCheckLoading.value = true
            val result = GitHubUpdateChecker.checkLatestRelease(
                repoSlug = currentPrefs.updateRepoSlug,
                currentVersionName = BuildConfig.VERSION_NAME,
                githubToken = currentPrefs.githubUpdateToken,
                language = currentPrefs.appLanguage,
            )
            _updateCheckResult.value = result
            _updateCheckLoading.value = false

            if (result is UpdateCheckResult.UpdateAvailable) {
                val isDismissed = currentPrefs.dismissedUpdateVersion.equals(result.latestVersion, ignoreCase = true)
                if (!isAutoStartup || !isDismissed) {
                    _showStartupOtaPrompt.value = true
                }
            }
        }
    }

    fun startOtaInstall(update: UpdateCheckResult.UpdateAvailable) {
        otaDownloadJob?.cancel()
        otaDownloadJob = viewModelScope.launch {
            val currentLanguage = preferences.value.appLanguage
            _otaDownloadState.value = OtaDownloadState.Downloading(0, 0L, update.assetSizeBytes)
            val resultState = GitHubUpdateChecker.downloadAndVerifyApk(
                context = app,
                update = update,
                githubToken = preferences.value.githubUpdateToken,
                language = currentLanguage,
                onProgress = { pct, bytesRead, total ->
                    _otaDownloadState.value = if (pct >= 100) {
                        OtaDownloadState.Verifying
                    } else {
                        OtaDownloadState.Downloading(pct, bytesRead, total)
                    }
                },
            )
            _otaDownloadState.value = resultState
            if (resultState is OtaDownloadState.ReadyToInstall) {
                GitHubUpdateChecker.launchApkInstaller(app, resultState.apkFile)
            }
        }
    }

    fun retryInstallDownloadedApk(apkFile: File) {
        val expectedSha = (_updateCheckResult.value as? UpdateCheckResult.UpdateAvailable)?.expectedApkSha256
            ?: (_otaDownloadState.value as? OtaDownloadState.PermissionRequired)?.apkFileSha256
        val verified = GitHubUpdateChecker.verifyDownloadedApk(
            context = app,
            apkFile = apkFile,
            fallbackVersionName = BuildConfig.VERSION_NAME,
            language = preferences.value.appLanguage,
            expectedFileSha256 = expectedSha,
        )
        _otaDownloadState.value = verified
        if (verified is OtaDownloadState.ReadyToInstall) {
            GitHubUpdateChecker.launchApkInstaller(app, verified.apkFile)
        }
    }

    fun forceInstallDownloadedApk(apkFile: File): Boolean =
        GitHubUpdateChecker.launchApkInstaller(app, apkFile)

    fun saveDownloadedApkToDownloads(apkFile: File, versionName: String): Boolean {
        val savedName = GitHubUpdateChecker.saveApkToDownloads(app, apkFile, versionName)
        return if (savedName != null) {
            val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage).ota
            emitSnackbar(strings.apkSavedToDownloadsMsg(savedName))
            true
        } else {
            GitHubUpdateChecker.shareApkFile(app, apkFile, versionName)
        }
    }

    fun backupJsonAndSaveApkToDownloads(apkFile: File, versionName: String): Boolean {
        val lang = preferences.value.appLanguage
        val otaStrings = AppStringsCatalog.forLanguage(lang).ota
        val jsonName = GitHubUpdateChecker.saveJsonBackupToDownloads(
            context = app,
            jsonContent = buildExportConfigJson(),
            versionName = BuildConfig.VERSION_NAME,
        )
        val apkName = GitHubUpdateChecker.saveApkToDownloads(app, apkFile, versionName)
        return if (jsonName != null && apkName != null) {
            val msg = otaStrings.backupAndApkSavedMsg(jsonName, apkName)
            _configTransferStatus.value = msg
            emitSnackbar(msg)
            true
        } else if (apkName != null) {
            val msg = otaStrings.apkSavedToDownloadsMsg(apkName)
            emitSnackbar(msg)
            true
        } else {
            if (jsonName != null) {
                val backupMsg = AppStringsCatalog.forLanguage(lang).system.backupSavedMsg
                _configTransferStatus.value = backupMsg
                emitSnackbar(backupMsg)
            }
            GitHubUpdateChecker.shareApkFile(app, apkFile, versionName)
        }
    }

    fun uninstallCurrentApp(): Boolean =
        GitHubUpdateChecker.launchAppUninstall(app)

    fun shareDownloadedApk(apkFile: File, versionName: String): Boolean =
        GitHubUpdateChecker.shareApkFile(app, apkFile, versionName)

    // --- Tools, Pomodoro & Demo Mode ---
    fun startCountdown(seconds: Long, label: String) = app.timerEngine.startCountdown(seconds, label)
    fun repeatLastTimer(): Boolean = app.timerEngine.repeatLastCountdown()
    fun startStopwatch() = app.timerEngine.startStopwatch()
    fun startPomodoro(focusMin: Int = 25, breakMin: Int = 5, cycles: Int = 4) {
        app.timerEngine.startPomodoro(
            focusMinutes = focusMin,
            breakMinutes = breakMin,
            cycles = cycles,
            autoDnd = preferences.value.autoDndOnPomodoro,
        )
    }
    fun skipPomodoroPhase(timerId: String? = null) = app.timerEngine.skipPomodoroPhase(timerId)
    fun toggleTimerPause(timerId: String? = null) = app.timerEngine.togglePauseResume(timerId)
    fun addTimerMinute(timerId: String? = null) = app.timerEngine.addTimeSeconds(60L, timerId)
    fun stopTimer(timerId: String? = null) = app.timerEngine.stopAndClear(timerId)

    fun toggleFlashlight() = app.systemHardwareController.toggleFlashlight()
    fun setTorchStrengthLevel(level: Int) = app.systemHardwareController.setTorchStrengthLevel(level)
    fun toggleTorchSos() = app.systemHardwareController.toggleTorchSos()
    fun addQuickClipNote(text: String) = actionDispatcher.onAddQuickClipNote(text)
    fun copyClipItem(item: com.example.domain.model.ClipVaultItem) = actionDispatcher.onCopyClipItem(item)
    fun deleteClipItem(clipId: String) = actionDispatcher.onDeleteClipItem(clipId)
    fun clearClipVault() {
        val count = islandState.value.clipVault.size
        if (count == 0) return
        eventManager.scheduleClearClipVault()
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage)
        emitSnackbar(
            message = strings.island.clipVaultPendingUndo(count),
            actionLabel = strings.lab.undoActionLabel,
            onAction = { eventManager.undoClearClipVault() },
        )
    }
    fun undoClearClipVault() = eventManager.undoClearClipVault()

    fun pauseCapsule(minutes: Int) = eventManager.pauseCapsuleTemporarily(minutes)
    fun resumeCapsule() = eventManager.resumeCapsulePause()

    fun selectRingerProfile(mode: Int) {
        app.systemHardwareController.setRingerProfile(mode)
    }
    fun toggleDnd() {
        app.systemHardwareController.toggleDnd()
    }

    fun triggerMusicPlusNotifDemo() {
        eventManager.triggerDemoScenario(DemoScenario.MUSIC)
        eventManager.triggerDemoScenario(DemoScenario.NOTIFICATION)
    }

    fun startRecording(): Boolean = app.audioRecorder.startRecording()
    fun toggleRecordingPause() = app.audioRecorder.togglePauseResume()
    fun stopRecording() = app.audioRecorder.stopRecording()
    fun toggleRecordingPlayback(file: File) = app.audioRecorder.togglePlayback(file)
    fun shareRecording(file: File): Boolean = app.audioRecorder.shareRecording(file)
    fun deleteRecording(file: File) = app.audioRecorder.deleteRecording(file)

    fun scheduleDeleteRecording(file: File) {
        val path = file.absolutePath
        if (recordingDeleteJobs.containsKey(path)) return
        if (app.audioRecorder.snapshot.value.playingFilePath == path) {
            app.audioRecorder.stopPlayback()
        }
        _pendingDeletedRecordingPaths.value = _pendingDeletedRecordingPaths.value + path
        val strings = AppStringsCatalog.forLanguage(preferences.value.appLanguage)
        recordingDeleteJobs[path] = viewModelScope.launch {
            delay(4000L)
            recordingDeleteJobs.remove(path)
            _pendingDeletedRecordingPaths.value = _pendingDeletedRecordingPaths.value - path
            app.audioRecorder.deleteRecording(file)
        }
        emitSnackbar(
            message = strings.lab.recDeletedUndoPrompt(file.name),
            actionLabel = strings.lab.undoActionLabel,
            onAction = { undoDeleteRecording(path) },
        )
    }

    fun undoDeleteRecording(filePath: String) {
        recordingDeleteJobs.remove(filePath)?.cancel()
        _pendingDeletedRecordingPaths.value = _pendingDeletedRecordingPaths.value - filePath
    }

    fun triggerDemo(scenario: DemoScenario) = eventManager.triggerDemoScenario(scenario)
    fun clearDemoEvents() = eventManager.clearDemoEvents()

    fun setPreviewStage(stage: IslandStage) {
        _previewStage.value = stage
    }

    private fun updateSliderPref(transform: (IslandPreferences) -> IslandPreferences) {
        val current = _optimisticPrefs.value ?: preferences.value
        val next = transform(current)
        val prevApplier = pendingSliderApplier
        val composedApplier: (IslandPreferences) -> IslandPreferences = if (prevApplier == null) {
            transform
        } else {
            { p -> transform(prevApplier(p)) }
        }
        pendingSliderApplier = composedApplier
        val gen = ++optimisticVersion
        _optimisticPrefs.value = next
        sliderCommitJob?.cancel()
        sliderCommitJob = viewModelScope.launch {
            delay(90L)
            val applierToCommit = pendingSliderApplier ?: return@launch
            pendingSliderApplier = null
            prefsWriteMutex.withLock {
                prefsRepo.update(applierToCommit)
                if (optimisticVersion == gen) {
                    _optimisticPrefs.value = null
                }
            }
        }
    }

    private fun updatePrefs(transform: (IslandPreferences) -> IslandPreferences) {
        val pendingSlider = pendingSliderApplier
        pendingSliderApplier = null
        sliderCommitJob?.cancel()
        val combinedTransform: (IslandPreferences) -> IslandPreferences = if (pendingSlider != null) {
            { p -> transform(pendingSlider(p)) }
        } else {
            transform
        }
        val optimisticBase = _optimisticPrefs.value
        val next = if (optimisticBase != null) {
            transform(optimisticBase)
        } else {
            combinedTransform(preferences.value)
        }
        val gen = ++optimisticVersion
        _optimisticPrefs.value = next
        viewModelScope.launch {
            prefsWriteMutex.withLock {
                prefsRepo.update(combinedTransform)
                if (optimisticVersion == gen) {
                    _optimisticPrefs.value = null
                }
            }
        }
    }

    companion object {
        fun shouldShowPostUpdateFeedback(
            context: Context,
            prefs: IslandPreferences,
            currentVersionCode: Int,
        ): Boolean {
            if (!prefs.onboardingCompleted) return false
            if (prefs.lastFeedbackPromptVersionCode >= currentVersionCode) return false
            if (prefs.lastSeenAppVersionCode in 1 until currentVersionCode) return true
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0L),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
            }.getOrNull() ?: return false
            return pkgInfo.firstInstallTime > 0L && pkgInfo.lastUpdateTime > pkgInfo.firstInstallTime + 60_000L
        }
    }
}
