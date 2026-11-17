package com.example

import android.app.Application
import android.content.Intent
import android.os.Build
import com.example.core.engine.IslandEventManager
import com.example.core.system.InstalledAppsRepository
import com.example.core.system.InternalAudioRecorder
import com.example.core.system.InternalTimerEngine
import com.example.core.system.MediaSessionMonitor
import com.example.core.system.PermissionsChecker
import com.example.core.system.SystemBroadcastMonitor
import com.example.core.system.SystemHardwareController
import com.example.data.prefs.PreferencesRepository
import com.example.overlay.DotIslandOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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

        systemBroadcastMonitor.start()
        mediaSessionMonitor.start()
        systemHardwareController.start()

        appScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.islandEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    syncOverlayService(enabled)
                }
        }
    }

    fun syncOverlayService(enabled: Boolean) {
        val intent = Intent(this, DotIslandOverlayService::class.java)
        if (enabled && PermissionsChecker.snapshot(this).overlayGranted) {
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

    fun restartOverlayService() {
        val intent = Intent(this, DotIslandOverlayService::class.java)
        if (eventManager.preferences.value.islandEnabled && PermissionsChecker.snapshot(this).overlayGranted) {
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
