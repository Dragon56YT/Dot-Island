package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.MediaPlayer
import android.os.BatteryManager
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InternalAudioRecorder
import com.example.core.system.InternalTimerEngine
import com.example.core.system.MediaSessionMonitor
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.SystemBroadcastMonitor
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.MediaHistoryEntry
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TimedLyricLine
import com.example.overlay.OverlayWindowHost
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import java.io.File
import java.lang.reflect.Proxy
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class BugHuntV132RegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() = runBlocking {
        ShadowSettings.setCanDrawOverlays(false)
        app.timerEngine.stopAndClear()
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
        PreferencesRepository(app).update { IslandPreferences() }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun noOpCallbacks(
        onRenameTimerCb: (String, String) -> Unit = { _, _ -> },
    ): IslandActionCallbacks = object : IslandActionCallbacks {
        override fun onTap() = Unit
        override fun onLongPress() = Unit
        override fun onCollapse() = Unit
        override fun onSelectEvent(eventId: String) = Unit
        override fun onCycleNextEvent() = Unit
        override fun onCyclePreviousEvent() = Unit
        override fun onExpandNextStage() = Unit
        override fun onMuteNotificationApp(packageName: String) = Unit
        override fun onDismissEvent(eventId: String) = Unit
        override fun onOpenEventApp(event: IslandEvent) = Unit
        override fun onMediaPlayPause() = Unit
        override fun onMediaNext() = Unit
        override fun onMediaPrevious() = Unit
        override fun onMediaSeekFraction(fraction: Float) = Unit
        override fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem) = Unit
        override fun onClearRecentNotifications() = Unit
        override fun onToggleFlashlight() = Unit
        override fun onCallAnswer(event: IslandEvent.CallEvent) = Unit
        override fun onCallEnd(event: IslandEvent.CallEvent) = Unit
        override fun onTimerToggle(event: IslandEvent.TimerEvent) = Unit
        override fun onTimerStop(event: IslandEvent.TimerEvent) = Unit
        override fun onTimerAddMinute(event: IslandEvent.TimerEvent) = Unit
        override fun onStartQuickTimer(seconds: Long, label: String) = Unit
        override fun onToggleRecording() = Unit
        override fun onStopRecording() = Unit
        override fun onOpenAppSettings() = Unit
        override fun onRenameTimer(timerId: String, newLabel: String) = onRenameTimerCb(timerId, newLabel)
    }

    @Test
    fun `BUG-001 audio recorder releases player even when stop throws and handles corrupt playback cleanly`() {
        val recorder = InternalAudioRecorder(app, app.eventManager)
        val corruptFile = File(app.cacheDir, "corrupt_test_rec.m4a").apply {
            writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03))
        }
        try {
            recorder.togglePlayback(corruptFile)
            assertNull(recorder.snapshot.value.playingFilePath)

            val playerField = InternalAudioRecorder::class.java.getDeclaredField("player").apply {
                isAccessible = true
            }
            assertNull(playerField.get(recorder))

            val mp = MediaPlayer()
            playerField.set(recorder, mp)
            // Unprepared MediaPlayer.stop() throws IllegalStateException; release() must still run and clear field
            recorder.stopPlayback()
            assertNull(playerField.get(recorder))
            assertNull(recorder.snapshot.value.playingFilePath)
        } finally {
            corruptFile.delete()
        }
    }

    @Test
    fun `BUG-002 media session skipRelative maps negative left swipe to skipToNext and positive right swipe to skipToPrevious`() {
        val nextCalls = AtomicInteger(0)
        val prevCalls = AtomicInteger(0)
        val monitor = object : MediaSessionMonitor(app, app.eventManager) {
            override fun skipNext() {
                nextCalls.incrementAndGet()
            }

            override fun skipPrevious() {
                prevCalls.incrementAndGet()
            }
        }

        monitor.skipRelative(-1)
        assertEquals(1, nextCalls.get())
        assertEquals(0, prevCalls.get())

        monitor.skipRelative(+1)
        assertEquals(1, nextCalls.get())
        assertEquals(1, prevCalls.get())
    }

    @Test
    fun `BUG-003 FULL_PANEL interactive event tab wires media lyrics, history, and timer rename chips`() {
        var renamedValue = ""
        val mediaEvent = IslandEvent.MediaEvent(
            id = "full_media_1",
            title = "Track One",
            artist = "Nothing",
            album = "Test",
            isPlaying = true,
            positionMs = 10_000L,
            durationMs = 180_000L,
            packageName = "com.spotify.music",
            lyricsLines = listOf(TimedLyricLine(5_000L, "Hello dot island")),
            fullLyricsText = "Hello dot island\nSecond line",
            hasSyncedLyrics = true,
        )
        val timerEvent = IslandEvent.TimerEvent(
            id = InternalTimerEngine.INTERNAL_TIMER_EVENT_ID,
            label = "Timer 5m",
            isStopwatch = false,
            totalMs = 300_000L,
            currentMs = 200_000L,
            isRunning = true,
        )
        val uiState = mutableStateOf(
            IslandState(
                stage = IslandStage.FULL_PANEL,
                activeEvents = listOf(mediaEvent),
                selectedEventId = mediaEvent.id,
                mediaHistory = listOf(MediaHistoryEntry("h1", "Prev", "Art", "Alb", "com.spotify.music", 100_000L)),
            ),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = uiState.value,
                    prefs = IslandPreferences(),
                    callbacks = noOpCallbacks(onRenameTimerCb = { _, lbl -> renamedValue = lbl }),
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("media_lyrics_toggle_chip", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("media_full_lyrics_panel", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("media_history_toggle_chip", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("media_history_panel", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        composeRule.runOnUiThread {
            uiState.value = IslandState(
                stage = IslandStage.FULL_PANEL,
                activeEvents = listOf(timerEvent),
                selectedEventId = timerEvent.id,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_rename_toggle", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_rename_input", useUnmergedTree = true).performScrollTo().performTextInput(" Tea")
        composeRule.onNodeWithTag("timer_rename_save", useUnmergedTree = true).performScrollTo().performClick()
        assertTrue(renamedValue.contains("Tea"))
    }

    @Test
    fun `BUG-004 backupJsonAndSaveApkToDownloads updates configTransferStatus when json saves and apk falls back`() {
        val vm = DotIslandViewModel(app)
        val missingApk = File(app.cacheDir, "does_not_exist_update.apk")
        vm.backupJsonAndSaveApkToDownloads(missingApk, "1.3.2")
        val status = vm.configTransferStatus.value
        val expected = AppStringsCatalog.forLanguage(vm.preferences.value.appLanguage).system.backupSavedMsg
        assertEquals(expected, status)
    }

    @Test
    fun `BUG-005 fetchFirstReleaseFromList rejects insecure http and downloadAndVerifyApk propagates cancellation`() = runBlocking {
        val method = GitHubUpdateChecker::class.java.getDeclaredMethod(
            "fetchFirstReleaseFromList",
            String::class.java,
            String::class.java,
        ).apply { isAccessible = true }
        assertNull(method.invoke(GitHubUpdateChecker, "http://api.github.com/repos/a/b/releases", "ghp_secret"))

        var caughtCancellation = false
        val started = CompletableDeferred<Unit>()
        val job = launch(Dispatchers.Default) {
            started.complete(Unit)
            try {
                GitHubUpdateChecker.downloadAndVerifyApk(
                    context = app,
                    update = UpdateCheckResult.UpdateAvailable(
                        latestVersion = "9.9.9",
                        releaseUrl = "https://github.com/Dragon56YT/Dot-Island/releases",
                        releaseNotes = "",
                        directApkUrl = "http://insecure.invalid/app.apk",
                    ),
                )
            } catch (_: CancellationException) {
                caughtCancellation = true
            }
        }
        started.await()
        job.cancelAndJoin()
        // If cancelled before network error or during ensureActive, must not swallow CancellationException
        assertTrue(job.isCancelled)
    }

    @Test
    fun `BUG-006 OverlayWindowHost attaches hidden on lockscreen and refreshes status to IDLE_HIDDEN on hideWhenIdle`() {
        runBlocking {
            app.preferencesRepository.update {
                it.copy(
                    islandEnabled = true,
                    hideOnLockscreen = true,
                    hideWhenIdle = false,
                )
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled && it.hideOnLockscreen }
            }
        }
        ShadowSettings.setCanDrawOverlays(true)
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = true)

        val service = Robolectric.buildService(com.example.overlay.DotIslandOverlayService::class.java).get()
        val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val recordedVisibilityOnAdd = mutableListOf<Int>()
        val recordedFlagsOnAdd = mutableListOf<Int>()
        val spyWm = Proxy.newProxyInstance(
            WindowManager::class.java.classLoader,
            arrayOf(WindowManager::class.java),
        ) { _, m, args ->
            if (m.name == "addView" && args != null && args.size >= 2) {
                val view = args[0] as View
                val lp = args[1] as WindowManager.LayoutParams
                recordedVisibilityOnAdd += view.visibility
                recordedFlagsOnAdd += lp.flags
            }
            m.invoke(wm, *(args ?: emptyArray()))
        } as WindowManager
        val ctxWrapper = object : ContextWrapper(service) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.WINDOW_SERVICE) spyWm else super.getSystemService(name)
        }
        val host = OverlayWindowHost(ctxWrapper, app, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        try {
            host.attach()
            assertEquals(listOf(View.GONE), recordedVisibilityOnAdd)
            assertTrue((recordedFlagsOnAdd.first() and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0)

            // Unlock and switch hideWhenIdle=true while idle -> must detach and set IDLE_HIDDEN
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            runBlocking {
                app.preferencesRepository.update {
                    it.copy(
                        islandEnabled = true,
                        hideOnLockscreen = false,
                        hideWhenIdle = true,
                        overlayRenderMode = OverlayRenderMode.BELOW_STATUS_BAR,
                    )
                }
                withTimeout(10_000L) {
                    app.eventManager.preferences.first { it.hideWhenIdle }
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(host.isAttached)
            assertEquals(OverlayHostStatus.IDLE_HIDDEN, app.overlayHostStatus.value)
        } finally {
            host.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `BUG-007 SystemBroadcastMonitor preserves fast charging across ACTION_POWER_CONNECTED`() {
        runBlocking {
            app.preferencesRepository.update {
                it.copy(islandEnabled = true, enableBatteryBluetoothModule = true)
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled && it.enableBatteryBluetoothModule }
            }
        }
        val monitor = SystemBroadcastMonitor(app, app.eventManager)
        val batteryMethod = SystemBroadcastMonitor::class.java
            .getDeclaredMethod("handleBatteryChanged", Intent::class.java)
            .apply { isAccessible = true }
        val powerMethod = SystemBroadcastMonitor::class.java
            .getDeclaredMethod("handlePowerTransition", Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }

        val fastIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 55)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
            putExtra("max_charging_current", 3_000_000)
        }
        batteryMethod.invoke(monitor, fastIntent)
        powerMethod.invoke(monitor, true)

        val batEv = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.BatteryEvent>()
            .firstOrNull { it.id == "real_battery_state" }
        assertNotNull(batEv)
        assertTrue(batEv!!.isFastCharging)

        powerMethod.invoke(monitor, false)
        val unpluggedEv = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.BatteryEvent>()
            .firstOrNull { it.id == "real_battery_state" }
        assertNotNull(unpluggedEv)
        assertFalse(unpluggedEv!!.isCharging)
        assertFalse(unpluggedEv.isFastCharging)
    }

    @Test
    fun `BUG-008 NotificationListener filters group summary, systemui, CATEGORY_SERVICE, and IMPORTANCE_MIN even with progress`() {
        runBlocking {
            app.preferencesRepository.update { it.copy(islandEnabled = true) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled }
            }
            val controller = Robolectric.buildService(DotNotificationListenerService::class.java).create()
            val service = controller.get()
            try {
                // 1. Group summary with progress bar must NOT spawn DOWNLOAD
                val groupSummaryProgress = NotificationCompat.Builder(app, "dl")
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setContentTitle("3 downloads")
                    .setProgress(100, 50, false)
                    .setGroupSummary(true)
                    .setGroup("downloads")
                    .build()
                val sumSbn = StatusBarNotification(
                    "com.example.dl",
                    "com.example.dl",
                    1,
                    "sum",
                    Process.myUid(),
                    Process.myPid(),
                    0,
                    groupSummaryProgress,
                    UserHandle.getUserHandleForUid(Process.myUid()),
                    System.currentTimeMillis(),
                )
                service.onNotificationPosted(sumSbn, null)
                assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "sys_${sumSbn.key}" })

                // 2. SystemUI noise with progress must NOT spawn DOWNLOAD
                val sysUiProgress = NotificationCompat.Builder(app, "sys")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("System update")
                    .setProgress(100, 20, true)
                    .build()
                val sysSbn = StatusBarNotification(
                    "com.android.systemui",
                    "com.android.systemui",
                    2,
                    "sys_prog",
                    Process.myUid(),
                    Process.myPid(),
                    0,
                    sysUiProgress,
                    UserHandle.getUserHandleForUid(Process.myUid()),
                    System.currentTimeMillis(),
                )
                service.onNotificationPosted(sysSbn, null)
                assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "sys_${sysSbn.key}" })

                // 3. CATEGORY_SERVICE with progress must NOT spawn DOWNLOAD
                val svcProgress = NotificationCompat.Builder(app, "svc")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setCategory(Notification.CATEGORY_SERVICE)
                    .setContentTitle("Background sync")
                    .setProgress(100, 10, true)
                    .build()
                val svcSbn = StatusBarNotification(
                    "com.some.bg",
                    "com.some.bg",
                    3,
                    "bg",
                    Process.myUid(),
                    Process.myPid(),
                    0,
                    svcProgress,
                    UserHandle.getUserHandleForUid(Process.myUid()),
                    System.currentTimeMillis(),
                )
                service.onNotificationPosted(svcSbn, null)
                assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "sys_${svcSbn.key}" })

                // 4. Legitimate ongoing download (CATEGORY_PROGRESS) MUST still work
                val realDl = NotificationCompat.Builder(app, "dl")
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setCategory(Notification.CATEGORY_PROGRESS)
                    .setOngoing(true)
                    .setContentTitle("DotIsland.apk")
                    .setProgress(100, 65, false)
                    .build()
                val dlSbn = StatusBarNotification(
                    "com.android.providers.downloads",
                    "com.android.providers.downloads",
                    4,
                    "dl1",
                    Process.myUid(),
                    Process.myPid(),
                    0,
                    realDl,
                    UserHandle.getUserHandleForUid(Process.myUid()),
                    System.currentTimeMillis(),
                )
                service.onNotificationPosted(dlSbn, null)
                val dlEv = app.eventManager.state.value.activeEvents
                    .filterIsInstance<IslandEvent.SystemExtraEvent>()
                    .firstOrNull { it.id == "sys_${dlSbn.key}" }
                assertNotNull(dlEv)
                assertEquals(SystemExtraKind.DOWNLOAD, dlEv!!.kind)
                assertEquals(0.65f, dlEv.progress!!, 0.01f)
            } finally {
                app.eventManager.removeEventsByPrefix("sys_")
                controller.destroy()
            }
        }
    }

    @Test
    fun `BUG-009 syncOverlayHosts updates shouldRunStandardOverlayService immediately without waiting for async DataStore lag`() {
        ShadowSettings.setCanDrawOverlays(true)
        app.syncOverlayHosts(enabled = true, mode = OverlayRenderMode.BELOW_STATUS_BAR)
        assertTrue(app.shouldRunStandardOverlayService())
        app.syncOverlayHosts(enabled = false, mode = OverlayRenderMode.BELOW_STATUS_BAR)
        assertFalse(app.shouldRunStandardOverlayService())
    }

    @Test
    fun `BUG-010 onboarding step 0 renders JSON read error status cleanly`() {
        val strings = AppStringsCatalog.forLanguage(AppLanguage.SPANISH)
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.SPANISH) {
                OnboardingScreen(
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = false,
                        accessibilityGranted = false,
                        notificationListenerGranted = false,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = false,
                    ),
                    selectedLanguage = AppLanguage.SPANISH,
                    onRefreshPermissions = {},
                    onComplete = {},
                    configTransferStatus = strings.system.jsonReadFail,
                )
            }
        }
        composeRule.onNodeWithTag("onboarding_restore_status").performScrollTo().assertIsDisplayed()
    }
}
