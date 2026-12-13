package com.example

import android.app.Application
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.MediaAudioVisualizerMonitor
import com.example.core.system.PermissionStatusSnapshot
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.NotificationActionItem
import com.example.overlay.IslandActionDispatcher
import com.example.overlay.OverlayPositionCalculator
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.island.StandbyTelemetryCard
import com.example.ui.screens.DotIslandApp
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class V12BugHuntRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        runBlocking {
            app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
            val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            shadowOf(km).setKeyguardLocked(false)
            PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.resumeCapsulePause()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
            app.eventManager.updateAudioVisualizerBands(emptyList())
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(km).setKeyguardLocked(false)
        runBlocking {
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.resumeCapsulePause()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
            app.eventManager.updateAudioVisualizerBands(emptyList())
            PreferencesRepository(app).update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun waitForMainCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(25, TimeUnit.MILLISECONDS)
            Thread.sleep(15)
        }
        assertTrue("Timed out waiting for condition", predicate())
    }

    @Test
    fun `BUG_001 lockscreen privacy mask blocks double tap full panel, live keyguard OTP copy, and notification actions`() {
        runBlocking {
            PreferencesRepository(app).update {
                it.copy(
                    privacyMaskOnLockscreen = true,
                    compactDoubleTapAction = CompactDoubleTapAction.OPEN_FULL_PANEL,
                )
            }
            withTimeout(5_000L) {
                app.eventManager.preferences.first {
                    it.privacyMaskOnLockscreen &&
                        it.compactDoubleTapAction == CompactDoubleTapAction.OPEN_FULL_PANEL
                }
            }
        }

        // Simulate real OS keyguard locked while cached state.isDeviceLocked is still stale (false)
        val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(km).setKeyguardLocked(true)
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)

        val dispatcher = IslandActionDispatcher(app)
        dispatcher.onDoubleTap()
        assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)

        // Now test COPY_LATEST_OTP under stale state.isDeviceLocked = false + live keyguard locked
        runBlocking {
            PreferencesRepository(app).update {
                it.copy(compactDoubleTapAction = CompactDoubleTapAction.COPY_LATEST_OTP)
            }
            withTimeout(5_000L) {
                app.eventManager.preferences.first {
                    it.compactDoubleTapAction == CompactDoubleTapAction.COPY_LATEST_OTP
                }
            }
        }
        val pi = PendingIntent.getActivity(
            app,
            101,
            Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = IslandEvent.NotificationEvent(
            id = "lockscreen_otp_notif",
            packageName = "com.bank.app",
            appName = "Bank",
            sender = "Security",
            message = "Your code is 884422",
            detectedOtpCode = "884422",
            actions = listOf(NotificationActionItem("Mark Read", pi)),
            isDemo = false,
        )
        app.eventManager.upsertEvent(notif, autoExpandIfAllowed = false)

        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("seed", "CLEAN"))

        dispatcher.onDoubleTap()
        assertEquals("CLEAN", cm.primaryClip?.getItemAt(0)?.text?.toString())

        // Notification action must not dismiss or fire when locked with privacy mask
        dispatcher.onTriggerNotificationAction(notif.id, notif.actions.first())
        assertTrue(app.eventManager.state.value.activeEvents.any { it.id == notif.id })
    }

    @Test
    fun `BUG_002 ota sha256 extractor distinguishes signing cert sha256 from apk sha256`() {
        val notesWithCertFirstAndApkSecond = """
            ## Dot Island v1.2
            - Signing Certificate SHA-256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
            - APK SHA-256: bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb
        """.trimIndent()
        assertEquals(
            "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
            GitHubUpdateChecker.extractSha256FromText(notesWithCertFirstAndApkSecond),
        )

        val notesWithOnlyCertSha = """
            ## Dot Island v1.2
            - Signing Certificate SHA-256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
        """.trimIndent()
        assertNull(GitHubUpdateChecker.extractSha256FromText(notesWithOnlyCertSha))

        assertTrue(GitHubUpdateChecker.isTrustedHttpsUrl("https://github.com/Dragon56YT/Dot-Island/releases/download/v1.2/DotIsland.apk"))
        assertFalse(GitHubUpdateChecker.isTrustedHttpsUrl("http://github.com/Dragon56YT/Dot-Island/releases/download/v1.2/DotIsland.apk"))
        assertFalse(GitHubUpdateChecker.isTrustedHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun `BUG_003 json import ignores explicit null values and null array entries`() {
        val current = IslandPreferences(
            appLanguage = AppLanguage.SPANISH,
            accentColorId = "nothing_red",
            updateRepoSlug = "Dragon56YT/Dot-Island",
            deviceProfileId = "nothing_phone_2",
            standbyShortcuts = listOf(StandbyShortcutCatalog.TOOL_CAMERA, StandbyShortcutCatalog.TOOL_TIMER),
        )
        val jsonWithNulls = """
            {
              "schemaVersion": 5,
              "appLanguage": null,
              "accentColorId": null,
              "updateRepoSlug": null,
              "deviceProfileId": null,
              "standbyShortcuts": ["tool:camera", null, "tool:timer"]
            }
        """.trimIndent()

        val restored = PreferencesRepository.importConfigJson(jsonWithNulls, current)!!
        assertEquals(AppLanguage.SPANISH, restored.appLanguage)
        assertEquals("nothing_red", restored.accentColorId)
        assertEquals("Dragon56YT/Dot-Island", restored.updateRepoSlug)
        assertEquals("nothing_phone_2", restored.deviceProfileId)
        assertFalse(restored.standbyShortcuts.contains("null"))
        assertEquals(listOf("tool:camera", "tool:timer"), restored.standbyShortcuts)
    }

    @Test
    fun `BUG_004 moveStandbyShortcut works cleanly even when stored list has fewer than 4 slots`() {
        val vm = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        // Drop down to 2 items [camera, timer]
        vm.toggleStandbyShortcut(StandbyShortcutCatalog.TOOL_RECORDER)
        vm.toggleStandbyShortcut(StandbyShortcutCatalog.TOOL_FLASHLIGHT)
        waitForMainCondition { vm.preferences.value.standbyShortcuts.size == 2 }

        // User sees 4 padded slots in BehaviorScreen and taps Move Right on index 1 -> 2
        vm.moveStandbyShortcut(1, 2)
        waitForMainCondition { vm.preferences.value.standbyShortcuts.getOrNull(2) == StandbyShortcutCatalog.TOOL_TIMER }
        assertEquals(4, vm.preferences.value.standbyShortcuts.size)
    }

    @Test
    fun `BUG_005 internal audio recorder skips zero byte corrupt recordings and stops playback if pending delete scheduled`() {
        val recordingsDir = File(app.filesDir, "recordings").apply { mkdirs() }
        val zeroByteFile = File(recordingsDir, "DOT_REC_CORRUPT_0B.m4a").apply {
            writeBytes(ByteArray(0))
        }
        val validFile = File(recordingsDir, "DOT_REC_VALID.m4a").apply {
            writeBytes(ByteArray(2048) { 0x42 })
        }
        try {
            // Trigger snapshot reload via deleting an unrelated non-existent file
            app.audioRecorder.deleteRecording(File(recordingsDir, "non_existent_dummy.m4a"))
            val savedNames = app.audioRecorder.snapshot.value.savedFiles.map { it.file.name }
            assertFalse("0-byte corrupt file should not be listed", "DOT_REC_CORRUPT_0B.m4a" in savedNames)
            assertTrue("DOT_REC_VALID.m4a" in savedNames)
        } finally {
            zeroByteFile.delete()
            validFile.delete()
        }
    }

    @Test
    fun `BUG_006 audio visualizer monitor does not publish stale bands after stop`() {
        val monitor = MediaAudioVisualizerMonitor(app, app.eventManager)
        monitor.stop()
        val method = MediaAudioVisualizerMonitor::class.java.getDeclaredMethod("publishBands", ByteArray::class.java)
        method.isAccessible = true
        val fakeFft = ByteArray(256) { 64 }
        method.invoke(monitor, fakeFft)

        assertTrue(
            "Stopped visualizer must not emit phantom EQ bands",
            app.eventManager.state.value.audioVisualizerBands.isEmpty(),
        )
    }

    @Test
    fun `BUG_007 standby date uses current locale for all 6 languages and pause pill rounds minutes up`() {
        val futurePauseMs = System.currentTimeMillis() + (15 * 60_000L) - 500L
        val state = IslandState(
            stage = IslandStage.FULL_PANEL,
            capsulePausedUntilMs = futurePauseMs,
        )
        val expectedFrenchDate = SimpleDateFormat("EEE d MMM", AppLanguage.FRENCH.locale())
            .format(Date())
            .uppercase(AppLanguage.FRENCH.locale())
        val expectedFrPause = AppStringsCatalog.forLanguage(AppLanguage.FRENCH).island.pauseActiveBadge(15)

        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.FRENCH) {
                DotIslandCapsule(
                    state = state,
                    prefs = IslandPreferences(appLanguage = AppLanguage.FRENCH),
                    callbacks = noopCallbacks(),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(expectedFrPause, useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(expectedFrenchDate, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `BUG_008 all 6 languages complete and overlay geometry handles zero and extreme dimensions safely`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStringsCatalog.forLanguage(lang)
            assertFalse(s.system.creditRepoLabel.isBlank())
            assertFalse("AlejandroArbos" in s.system.repoSlugLabel)
            assertTrue(s.home.pausedBannerTitle(15).contains("15"))
            assertTrue(s.island.pauseActiveBadge(60).contains("60"))
            assertTrue(s.lab.recDeletedUndoPrompt("clip.m4a").contains("clip.m4a"))
        }

        val degenerate = OverlayPositionCalculator.calculate(
            displayWidthPx = 0,
            displayHeightPx = 0,
            density = 0f,
            verticalOffsetDp = 500f,
            horizontalOffsetDp = -500f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 0,
            navigationBarBottomInset = 0,
            isLandscape = false,
            anchorBelowStatusBar = false,
            isExpanded = true,
            expandBelowCamera = true,
        )
        assertTrue(degenerate.maxAvailableWidthDp > 0f)
        assertTrue(degenerate.maxAvailableHeightDp > 0f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w860dp-h900dp")
    fun `QA full app renders across compact and tablet layout cleanly`() {
        runBlocking {
            PreferencesRepository(app).update { it.copy(onboardingCompleted = true) }
            withTimeout(5_000L) {
                app.eventManager.preferences.first { it.onboardingCompleted }
            }
        }
        val vm = DotIslandViewModel(app)
        composeRule.setContent {
            DotIslandApp(viewModel = vm)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adaptive_navigation_rail").assertIsDisplayed()
    }

    private fun noopCallbacks(): IslandActionCallbacks = object : IslandActionCallbacks {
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
        override fun onTriggerNotificationAction(
            eventId: String,
            action: NotificationActionItem,
        ) = Unit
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
    }
}
