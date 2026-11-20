package com.example

import android.app.Application
import android.content.Intent
import android.os.Build
import com.example.core.engine.IslandEventManager
import com.example.core.system.GlyphSyncController
import com.example.core.system.InstalledAppsRepository
import com.example.core.system.InternalAudioRecorder
import com.example.core.system.InternalTimerEngine
import com.example.core.system.MediaSessionMonitor
import com.example.core.system.NetworkSpeedMonitor
import com.example.core.system.PermissionsChecker
import com.example.core.system.SystemBroadcastMonitor
import com.example.core.system.SystemHardwareController
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.PreferencesRepository
import com.example.overlay.DotIslandAccessibilityService
import com.example.overlay.DotIslandOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DotIslandApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var eventManager: IslandEventManager
        private set
    lateinit var mediaSessionMonitor: MediaSessionMonitor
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

    fun setInlineReplyFocused(focused: Boolean) {
        _inlineReplyFocused.value = focused
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        eventManager = IslandEventManager(this, preferencesRepository)
        mediaSessionMonitor = MediaSessionMonitor(this, eventManager)
        systemBroadcastMonitor = SystemBroadcastMonitor(this, eventManager)
        timerEngine = InternalTimerEngine(eventManager)
        audioRecorder = InternalAudioRecorder(this, eventManager)
        installedAppsRepository = InstalledAppsRepository(this)
        systemHardwareController = SystemHardwareController(this, eventManager)
        networkSpeedMonitor = NetworkSpeedMonitor(this, eventManager)
        glyphSyncController = GlyphSyncController(this)

        eventManager.onGlyphAlertHook = { category ->
            val currentPrefs = eventManager.preferences.value
            val currentState = eventManager.state.value
            if (currentPrefs.enableGlyphSync && currentPrefs.islandEnabled) {
                glyphSyncController.syncOnEvent(
                    category = category,
                    hapticsEnabled = currentPrefs.enableHaptics,
                    visualState = currentState,
                    onVisualPulse = { eventManager.triggerGlyphVisualPulse() },
                )
            }
        }

        systemBroadcastMonitor.start()
        mediaSessionMonitor.start()
        systemHardwareController.start()
        networkSpeedMonitor.start()

        appScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.islandEnabled to it.overlayRenderMode }
                .distinctUntilChanged()
                .collect { (enabled, mode) ->
                    syncOverlayHosts(enabled, mode)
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
        return prefs.islandEnabled && !shouldUseAccessibilityHost(prefs.islandEnabled, prefs.overlayRenderMode)
    }

    fun syncOverlayHosts(
        enabled: Boolean = eventManager.preferences.value.islandEnabled,
        mode: OverlayRenderMode = eventManager.preferences.value.overlayRenderMode,
    ) {
        val useAccessibility = shouldUseAccessibilityHost(enabled, mode)
        DotIslandAccessibilityService.instance?.setOverlayActive(useAccessibility)

        val intent = Intent(this, DotIslandOverlayService::class.java)
        if (enabled && !useAccessibility && PermissionsChecker.snapshot(this).overlayGranted) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            }
        } else {
            runCatching { stopService(intent) }
        }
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
            }
        } else {
            runCatching { stopService(intent) }
        }
    }
}
