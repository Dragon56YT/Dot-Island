package com.example

import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.GlyphSyncController
import com.example.core.system.InstalledAppsRepository
import com.example.core.system.InternalAudioRecorder
import com.example.core.system.InternalTimerEngine
import com.example.core.system.MediaAudioVisualizerMonitor
import com.example.core.system.MediaSessionMonitor
import com.example.core.system.NetworkSpeedMonitor
import com.example.core.system.PermissionsChecker
import com.example.core.system.SystemBroadcastMonitor
import com.example.core.system.SystemHardwareController
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.overlay.DotIslandAccessibilityService
import com.example.overlay.DotIslandOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class OverlayHostStatus {
    STOPPED,
    IDLE_HIDDEN,
    WAITING_ACCESSIBILITY_BIND,
    ACTIVE_ACCESSIBILITY,
    ACTIVE_STANDARD,
    ATTACH_ERROR,
}

class DotIslandApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var eventManager: IslandEventManager
        private set
    lateinit var mediaSessionMonitor: MediaSessionMonitor
        private set
    lateinit var audioVisualizerMonitor: MediaAudioVisualizerMonitor
        private set
    lateinit var systemBroadcastMonitor: SystemBroadcastMonitor
        private set
    lateinit var timerEngine: InternalTimerEngine
        private set
    lateinit var audioRecorder: InternalAudioRecorder
        private set
    lateinit var installedAppsRepository: InstalledAppsRepository
        private set
    lateinit var systemHardwareController: SystemHardwareController
        private set
    lateinit var networkSpeedMonitor: NetworkSpeedMonitor
        private set
    lateinit var glyphSyncController: GlyphSyncController
        private set

    private val _inlineReplyFocused = MutableStateFlow(false)
    val inlineReplyFocused: StateFlow<Boolean> = _inlineReplyFocused.asStateFlow()

    private val _hasLoadedPreferences = MutableStateFlow(false)
    val hasLoadedPreferences: StateFlow<Boolean> = _hasLoadedPreferences.asStateFlow()

    private val _overlayHostStatus = MutableStateFlow(OverlayHostStatus.STOPPED)
    val overlayHostStatus: StateFlow<OverlayHostStatus> = _overlayHostStatus.asStateFlow()

    private val _overlayHostError = MutableStateFlow<String?>(null)
    val overlayHostError: StateFlow<String?> = _overlayHostError.asStateFlow()

    @Volatile
    private var latestSyncedOverlayConfig: Pair<Boolean, OverlayRenderMode>? = null

    fun setInlineReplyFocused(focused: Boolean) {
        _inlineReplyFocused.value = focused
        eventManager.setAutoCollapseHold("inline_reply", focused)
    }

    fun updatePreferences(transform: (IslandPreferences) -> IslandPreferences) {
        appScope.launch {
            preferencesRepository.update(transform)
        }
    }

    fun submitVoiceQuickReply(eventId: String, transcript: String): Boolean {
        val kg = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val locked = eventManager.state.value.isDeviceLocked || (kg?.isKeyguardLocked == true)
        if (locked && eventManager.preferences.value.privacyMaskOnLockscreen) {
            eventManager.triggerFeedbackShake()
            eventManager.collapseToCompact()
            return false
        }
        val target = eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.id == eventId }
            ?: eventManager.state.value.recentNotifications.firstOrNull { it.id == eventId }
            ?: return false

        return eventManager.sendQuickReply(target, transcript) {
            val replyAction = target.replyAction ?: return@sendQuickReply false
            DotNotificationListenerService.sendRemoteInputReply(this, replyAction, transcript)
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        eventManager = IslandEventManager(this, preferencesRepository)
        systemHardwareController = SystemHardwareController(this, eventManager)
        audioVisualizerMonitor = MediaAudioVisualizerMonitor(this, eventManager)
        mediaSessionMonitor = MediaSessionMonitor(
            context = this,
            eventManager = eventManager,
            outputInfoProvider = { systemHardwareController.queryActiveMediaOutput() },
            onPlaybackActiveChanged = { isPlaying ->
                val curPrefs = eventManager.preferences.value
                val curState = eventManager.state.value
                val hiddenInApp = curPrefs.capsuleProfileFor(curState.foregroundPackage) == AppCapsuleProfile.HIDE_IN_APP
                val hiddenLock = curPrefs.hideOnLockscreen && curState.isDeviceLocked
                val needsFft = curPrefs.enableRealAudioVisualizer ||
                    curPrefs.visualizerStyle == VisualizerStyle.CAPSULE_PULSE_GLOW
                audioVisualizerMonitor.syncPlaybackState(
                    isPlaying = isPlaying && !curState.isCapsulePaused && !hiddenInApp && !hiddenLock,
                    isScreenInteractive = curState.isScreenInteractive,
                    enabledInPrefs = needsFft,
                )
            },
        )
        systemBroadcastMonitor = SystemBroadcastMonitor(
            context = this,
            eventManager = eventManager,
            onBluetoothBatteryChanged = { deviceName, batteryPercent ->
                if (batteryPercent != null) {
                    systemHardwareController.recordBluetoothBattery(deviceName, batteryPercent)
                } else {
                    systemHardwareController.clearBluetoothBattery(deviceName)
                }
            },
            onOptimalChargeAlert = { _ ->
                val currentPrefs = eventManager.preferences.value
                if (currentPrefs.islandEnabled && currentPrefs.enableGlyphSync) {
                    glyphSyncController.syncChargeAlarmPulse(currentPrefs.enableHaptics)
                    eventManager.triggerGlyphVisualPulse(1200L)
                }
            },
        )
        timerEngine = InternalTimerEngine(eventManager).apply {
            onAutoDndChanged = { active ->
                if (!active || eventManager.preferences.value.autoDndOnPomodoro) {
                    systemHardwareController.setPomodoroAutoDnd(active)
                }
            }
        }
        audioRecorder = InternalAudioRecorder(this, eventManager)
        installedAppsRepository = InstalledAppsRepository(this)
        networkSpeedMonitor = NetworkSpeedMonitor(this, eventManager)
        glyphSyncController = GlyphSyncController(this)

        eventManager.onGlyphEventHook = { event ->
            val currentPrefs = eventManager.preferences.value
            val currentState = eventManager.state.value
            if (currentPrefs.enableGlyphSync && currentPrefs.islandEnabled) {
                glyphSyncController.syncOnEvent(
                    event = event,
                    prefs = currentPrefs,
                    visualState = currentState,
                    onVisualPulse = { eventManager.triggerGlyphVisualPulse() },
                )
            }
        }

        systemBroadcastMonitor.start()
        systemHardwareController.start()

        appScope.launch {
            preferencesRepository.preferencesFlow
                .map { Triple(it.enableMediaModule, it.enableNetworkSpeedMonitor, it.enableAudioRecorderModule) }
                .distinctUntilChanged()
                .collect { (mediaEnabled, netEnabled, recEnabled) ->
                    if (mediaEnabled) {
                        mediaSessionMonitor.refreshIfPermitted()
                    } else {
                        mediaSessionMonitor.stop()
                    }
                    if (netEnabled) {
                        networkSpeedMonitor.start()
                    } else {
                        networkSpeedMonitor.stop()
                        eventManager.removeEvent(NetworkSpeedMonitor.LIVE_NETWORK_EVENT_ID)
                    }
                    if (!recEnabled && audioRecorder.snapshot.value.isRecording) {
                        audioRecorder.stopRecording()
                    }
                }
        }

        appScope.launch {
            eventManager.hasLoadedPreferences.collect { loaded ->
                if (loaded) {
                    _hasLoadedPreferences.value = true
                }
            }
        }

        appScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.islandEnabled to it.overlayRenderMode }
                .distinctUntilChanged()
                .collect { (enabled, mode) ->
                    syncOverlayHosts(enabled, mode)
                }
        }

        appScope.launch {
            combine(
                eventManager.state.map { state ->
                    val mediaPlaying = state.activeEvents.filterIsInstance<IslandEvent.MediaEvent>().any { it.isPlaying }
                    Triple(
                        mediaPlaying,
                        state.isScreenInteractive && !state.isCapsulePaused,
                        state.foregroundPackage to state.isDeviceLocked,
                    )
                }.distinctUntilChanged(),
                eventManager.preferences.map { prefs ->
                    Triple(
                        prefs.enableRealAudioVisualizer || prefs.visualizerStyle == VisualizerStyle.CAPSULE_PULSE_GLOW,
                        prefs.hideOnLockscreen,
                        prefs.appCapsuleProfiles,
                    )
                }.distinctUntilChanged(),
            ) { (mediaPlaying, activeWindow, pkgAndLock), (needsFft, hideOnLock, appProfiles) ->
                val (fgPkg, isLocked) = pkgAndLock
                val hiddenInApp = !fgPkg.isNullOrBlank() && appProfiles[fgPkg] == AppCapsuleProfile.HIDE_IN_APP
                val hiddenOnLock = hideOnLock && isLocked
                Triple(mediaPlaying && !hiddenInApp && !hiddenOnLock, activeWindow, needsFft)
            }.distinctUntilChanged().collect { (playing, interactive, enabled) ->
                audioVisualizerMonitor.syncPlaybackState(
                    isPlaying = playing,
                    isScreenInteractive = interactive,
                    enabledInPrefs = enabled,
                )
            }
        }

        // Glyph Real-Time Progress Bar & Essential VIP continuous rear LED pulse
        appScope.launch {
            combine(
                eventManager.state.map { state ->
                    val activeTimer = state.activeEvents.filterIsInstance<IslandEvent.TimerEvent>()
                        .firstOrNull { !it.isStopwatch && it.totalMs > 0L && it.isRunning }
                    val activeDownload = state.activeEvents.filterIsInstance<IslandEvent.SystemExtraEvent>()
                        .firstOrNull { it.progress != null }
                    val activeLive = state.activeEvents.filterIsInstance<IslandEvent.LiveActivityEvent>()
                        .firstOrNull { it.progress != null }
                    val rawProgressFraction = when {
                        activeTimer != null -> (activeTimer.currentMs.toFloat() / activeTimer.totalMs.toFloat()).coerceIn(0f, 1f)
                        activeDownload?.progress != null -> activeDownload.progress.coerceIn(0f, 1f)
                        activeLive?.progress != null -> activeLive.progress.coerceIn(0f, 1f)
                        else -> null
                    }
                    val essentialPkg = state.activeEvents
                        .filterIsInstance<IslandEvent.NotificationEvent>()
                        .firstOrNull { it.isEssential }
                        ?.packageName
                    val quantizedProgress = rawProgressFraction?.let { ((it * 64f).toInt() / 64f) }
                    Triple(state.hasEssentialNotification, essentialPkg, quantizedProgress)
                }.distinctUntilChanged(),
                eventManager.preferences.map { prefs ->
                    Triple(
                        prefs.islandEnabled && prefs.enableGlyphSync,
                        prefs.enableGlyphProgressBar,
                        Triple(prefs.glyphVipPattern, prefs.glyphVipIntensity, prefs.appGlyphPatterns),
                    )
                }.distinctUntilChanged(),
            ) { (hasEssential, essentialPkg, progressFraction), (glyphReady, glyphProgress, vipConfig) ->
                val essentialActive = glyphReady && hasEssential
                val (vipStyle, vipIntensity, appOverrides) = vipConfig
                val resolvedVipStyle = essentialPkg?.let { appOverrides[it] } ?: vipStyle
                val resolvedProgress = if (glyphReady && glyphProgress) progressFraction else null
                Triple(essentialActive, resolvedVipStyle to vipIntensity, resolvedProgress)
            }.distinctUntilChanged().collect { (essentialActive, vipSpec, progressFraction) ->
                glyphSyncController.setEssentialPulseActive(
                    active = essentialActive,
                    style = vipSpec.first,
                    intensity = vipSpec.second,
                )
                if (progressFraction != null) {
                    glyphSyncController.syncProgress(progressFraction)
                } else {
                    glyphSyncController.clearProgress()
                }
            }
        }
    }

    fun shouldUseAccessibilityHost(
        enabled: Boolean = eventManager.preferences.value.islandEnabled,
        mode: OverlayRenderMode = eventManager.preferences.value.overlayRenderMode,
    ): Boolean {
        if (!enabled || !DotIslandAccessibilityService.isRunning) return false
        if (mode == OverlayRenderMode.BELOW_STATUS_BAR) {
            return !PermissionsChecker.snapshot(this).overlayGranted
        }
        return true
    }

    fun shouldRunStandardOverlayService(): Boolean {
        val prefs = eventManager.preferences.value
        val synced = latestSyncedOverlayConfig
        val enabled = synced?.first ?: prefs.islandEnabled
        val mode = synced?.second ?: prefs.overlayRenderMode
        return enabled && !shouldUseAccessibilityHost(enabled, mode)
    }

    fun syncOverlayHosts(
        enabled: Boolean = eventManager.preferences.value.islandEnabled,
        mode: OverlayRenderMode = eventManager.preferences.value.overlayRenderMode,
    ) {
        latestSyncedOverlayConfig = enabled to mode
        val useAccessibility = shouldUseAccessibilityHost(enabled, mode)
        DotIslandAccessibilityService.instance?.setOverlayActive(useAccessibility)

        val intent = Intent(this, DotIslandOverlayService::class.java)
        val snap = PermissionsChecker.snapshot(this)
        if (enabled && !useAccessibility && snap.overlayGranted) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            }.onFailure { err ->
                android.util.Log.e("DotIslandApplication", "Failed to start DotIslandOverlayService", err)
                _overlayHostError.value = err.message ?: err::class.java.simpleName
                _overlayHostStatus.value = OverlayHostStatus.ATTACH_ERROR
                return
            }
        } else {
            runCatching { stopService(intent) }
        }
        refreshOverlayHostStatus(enabled = enabled, mode = mode, permissions = snap)
    }

    fun refreshOverlayHostStatus(
        enabled: Boolean = eventManager.preferences.value.islandEnabled,
        mode: OverlayRenderMode = eventManager.preferences.value.overlayRenderMode,
        permissions: com.example.core.system.PermissionStatusSnapshot = PermissionsChecker.snapshot(this),
    ) {
        if (!enabled || !permissions.anyOverlayReady) {
            _overlayHostError.value = null
            _overlayHostStatus.value = OverlayHostStatus.STOPPED
            return
        }

        val state = eventManager.state.value
        val prefs = eventManager.preferences.value
        val isIdle = state.activeEvents.isEmpty() && state.stage == IslandStage.COMPACT

        val accInstance = DotIslandAccessibilityService.instance
        if (shouldUseAccessibilityHost(enabled, mode) && accInstance != null) {
            val err = accInstance.lastAttachError()
            when {
                accInstance.isOverlayAttached() -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = OverlayHostStatus.ACTIVE_ACCESSIBILITY
                }
                prefs.hideWhenIdle && isIdle -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = OverlayHostStatus.IDLE_HIDDEN
                }
                err != null -> {
                    _overlayHostError.value = err
                    _overlayHostStatus.value = OverlayHostStatus.ATTACH_ERROR
                }
                else -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = OverlayHostStatus.ACTIVE_ACCESSIBILITY
                }
            }
            return
        }

        val stdInstance = DotIslandOverlayService.instance
        if (permissions.overlayGranted && (mode == OverlayRenderMode.BELOW_STATUS_BAR || !DotIslandAccessibilityService.isRunning)) {
            val err = stdInstance?.lastAttachError()
            when {
                stdInstance?.isOverlayAttached() == true -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = OverlayHostStatus.ACTIVE_STANDARD
                }
                prefs.hideWhenIdle && isIdle -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = OverlayHostStatus.IDLE_HIDDEN
                }
                err != null -> {
                    _overlayHostError.value = err
                    _overlayHostStatus.value = OverlayHostStatus.ATTACH_ERROR
                }
                else -> {
                    _overlayHostError.value = null
                    _overlayHostStatus.value = if (
                        mode == OverlayRenderMode.AUTO_HYBRID &&
                        permissions.accessibilityGranted &&
                        !DotIslandAccessibilityService.isRunning
                    ) {
                        OverlayHostStatus.WAITING_ACCESSIBILITY_BIND
                    } else {
                        OverlayHostStatus.STOPPED
                    }
                }
            }
            return
        }

        if (permissions.accessibilityGranted && !DotIslandAccessibilityService.isRunning) {
            _overlayHostError.value = null
            _overlayHostStatus.value = OverlayHostStatus.WAITING_ACCESSIBILITY_BIND
            return
        }

        _overlayHostError.value = null
        _overlayHostStatus.value = OverlayHostStatus.STOPPED
    }

    fun reportOverlayHostAttachError(message: String) {
        _overlayHostError.value = message
        _overlayHostStatus.value = OverlayHostStatus.ATTACH_ERROR
    }

    fun syncOverlayService(enabled: Boolean) {
        syncOverlayHosts(enabled = enabled, mode = eventManager.preferences.value.overlayRenderMode)
    }

    fun restartOverlayService() {
        val prefs = eventManager.preferences.value
        if (!prefs.islandEnabled) {
            syncOverlayHosts(enabled = false, mode = prefs.overlayRenderMode)
            return
        }
        if (shouldUseAccessibilityHost(prefs.islandEnabled, prefs.overlayRenderMode)) {
            runCatching { stopService(Intent(this, DotIslandOverlayService::class.java)) }
            DotIslandAccessibilityService.instance?.reattachOverlay()
            refreshOverlayHostStatus()
            return
        }
        val intent = Intent(this, DotIslandOverlayService::class.java)
        if (PermissionsChecker.snapshot(this).overlayGranted) {
            intent.action = DotIslandOverlayService.ACTION_REATTACH_OVERLAY
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            }.onFailure { err ->
                _overlayHostError.value = err.message ?: err::class.java.simpleName
                _overlayHostStatus.value = OverlayHostStatus.ATTACH_ERROR
            }
        } else {
            runCatching { stopService(intent) }
            refreshOverlayHostStatus()
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        runCatching { systemBroadcastMonitor.stop() }
        runCatching { mediaSessionMonitor.stop() }
        runCatching { audioVisualizerMonitor.stop() }
        runCatching { systemHardwareController.stop() }
        runCatching { networkSpeedMonitor.stop() }
        runCatching { glyphSyncController.release() }
        runCatching { timerEngine.stopAndClear() }
        runCatching { audioRecorder.stopRecording() }
        runCatching { audioRecorder.stopPlayback() }
        runCatching { eventManager.release() }
        runCatching {
            (appScope.coroutineContext[kotlinx.coroutines.Job])?.cancel()
        }
    }
}
