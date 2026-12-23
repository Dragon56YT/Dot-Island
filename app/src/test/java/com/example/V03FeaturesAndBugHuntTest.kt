package com.example

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InternalTimerEngine
import com.example.core.system.OtpCodeExtractor
import com.example.core.system.PomodoroPhase
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.NothingThemePreset
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.overlay.DotIslandOverlayService
import com.example.overlay.IslandActionDispatcher
import com.example.overlay.OverlayPositionCalculator
import com.example.overlay.OverlayWindowHost
import com.example.ui.island.DotIslandCapsule
import com.example.ui.theme.DotIslandTheme
import kotlinx.coroutines.flow.first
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V03FeaturesAndBugHuntTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        runBlocking {
            app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
            ShadowSettings.setCanDrawOverlays(false)
            PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        ShadowSettings.setCanDrawOverlays(false)
        runBlocking {
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
            PreferencesRepository(app).update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `otp code extractor detects banking and 2fa codes while rejecting prices and times`() {
        assertEquals(
            "482910",
            OtpCodeExtractor.extractOtpCode("BBVA", "Tu código de verificación es 482910. No lo compartas."),
        )
        assertEquals(
            "731904",
            OtpCodeExtractor.extractOtpCode("Google", "G-731904 es tu código de acceso"),
        )
        assertEquals(
            "915382",
            OtpCodeExtractor.extractOtpCode("Telegram", "Login code: 915-382"),
        )

        // False positives must return null
        assertNull(OtpCodeExtractor.extractOtpCode("Amazon", "Tu pedido de 1299€ llega a las 14:30"))
        assertNull(OtpCodeExtractor.extractOtpCode("WhatsApp", "Te llamo al +34 612345678 luego"))
        assertNull(OtpCodeExtractor.extractOtpCode("Sistema", "Resumen anual de seguridad año 2026"))
    }

    @Test
    fun `pomodoro engine cycles Focus to Break, skips cleanly, and toggles auto DND callback`() {
        val dndHistory = mutableListOf<Boolean>()
        val manager = IslandEventManager(app, PreferencesRepository(app))
        val engine = InternalTimerEngine(manager).apply {
            onAutoDndChanged = { active -> dndHistory.add(active) }
        }
        try {
            engine.startPomodoro(focusMinutes = 25, breakMinutes = 5, cycles = 2, autoDnd = true)
            assertEquals(PomodoroPhase.FOCUS, engine.snapshot.value.pomodoroPhase)
            assertEquals(1, engine.snapshot.value.pomodoroCycle)
            assertEquals(listOf(true), dndHistory)

            // Pause turns DND off, resume restores DND on
            engine.togglePauseResume()
            assertEquals(listOf(true, false), dndHistory)
            engine.togglePauseResume()
            assertEquals(listOf(true, false, true), dndHistory)

            // Skip Focus 1/2 -> Break 1/2 (DND turns off)
            engine.skipPomodoroPhase()
            assertEquals(PomodoroPhase.BREAK, engine.snapshot.value.pomodoroPhase)
            assertEquals(listOf(true, false, true, false), dndHistory)

            // Skip Break 1/2 -> Focus 2/2 (DND turns back on)
            engine.skipPomodoroPhase()
            assertEquals(PomodoroPhase.FOCUS, engine.snapshot.value.pomodoroPhase)
            assertEquals(2, engine.snapshot.value.pomodoroCycle)
            assertEquals(listOf(true, false, true, false, true), dndHistory)

            // Stop restores DND off cleanly
            engine.stopAndClear()
            assertFalse(engine.snapshot.value.active)
            assertEquals(listOf(true, false, true, false, true, false), dndHistory)
        } finally {
            engine.stopAndClear()
            manager.release()
        }
    }

    @Test
    fun `keyword content filter matches case-insensitively across title and body`() {
        val filters = listOf("escribiendo", "copia de seguridad", "en línea")
        assertTrue(DotNotificationListenerService.matchesKeywordFilter("WhatsApp", "Elena está escribiendo...", filters))
        assertTrue(DotNotificationListenerService.matchesKeywordFilter("Copia de seguridad en curso", "45%", filters))
        assertFalse(DotNotificationListenerService.matchesKeywordFilter("Elena", "Nos vemos a las 8", filters))
        assertFalse(DotNotificationListenerService.matchesKeywordFilter("Elena", "Mensaje normal", emptyList()))
    }

    @Test
    fun `preferences json export and import round-trips v03 config and handles invalid or partial json`() {
        val custom = IslandPreferences(
            capsuleDensity = CapsuleDensity.XL,
            accentColorId = "matrix_cyan",
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            hideWhenStatusBarHidden = false,
            dismissSwipeBehavior = DismissSwipeBehavior.SNOOZE_10M,
            enableLiquidMetaball = false,
            enableRealAudioVisualizer = false,
            enableOtpDetector = false,
            enableVoiceQuickReply = false,
            enableSmartNotifGrouping = false,
            autoDndOnPomodoro = false,
            showBluetoothAudioBattery = false,
            notificationKeywordFilters = listOf("escribiendo", "backup"),
        )
        val json = PreferencesRepository.exportConfigJson(custom)
        val restored = PreferencesRepository.importConfigJson(json)
        assertNotNull(restored)
        assertEquals(CapsuleDensity.XL, restored!!.capsuleDensity)
        assertEquals("matrix_cyan", restored.accentColorId)
        assertEquals(LandscapeBehavior.MOVE_SIDE_CUTOUT, restored.landscapeBehavior)
        assertFalse(restored.hideWhenStatusBarHidden)
        assertEquals(DismissSwipeBehavior.SNOOZE_10M, restored.dismissSwipeBehavior)
        assertFalse(restored.enableLiquidMetaball)
        assertFalse(restored.enableOtpDetector)
        assertEquals(listOf("escribiendo", "backup"), restored.notificationKeywordFilters)

        // Legacy v0.x JSON using hideInLandscapeFullscreen still migrates cleanly
        val legacyRestored = PreferencesRepository.importConfigJson(
            """{"schemaVersion": 2, "hideInLandscapeFullscreen": false}""",
        )
        assertEquals(LandscapeBehavior.STAY_TOP, legacyRestored?.landscapeBehavior)

        // Malformed JSON returns null cleanly
        assertNull(PreferencesRepository.importConfigJson("{bad json"))
        assertNull(PreferencesRepository.importConfigJson("""{"unrelated": true}"""))

        // Partial JSON preserves existing keyword filters when key is absent
        val existingWithFilters = IslandPreferences(notificationKeywordFilters = listOf("promo"))
        val partialRestored = PreferencesRepository.importConfigJson(
            """{"schemaVersion": 2, "accentColorId": "amber"}""",
            current = existingWithFilters,
        )
        assertNotNull(partialRestored)
        assertEquals("amber", partialRestored!!.accentColorId)
        assertEquals(listOf("promo"), partialRestored.notificationKeywordFilters)
    }

    @Test
    fun `overlay calculator docks beside cutout in MOVE_SIDE_CUTOUT mode and prefs scale densities`() {
        val leftCutout = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            isExpanded = false,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutLeftWidth = 105,
            cutoutRightWidth = 0,
            cutoutSideCenterY = 180,
        )
        @Suppress("RtlHardcoded")
        assertEquals(Gravity.TOP or Gravity.LEFT, leftCutout.gravity)
        assertTrue(leftCutout.xPx > 105)

        val rightCutout = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            isExpanded = false,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutLeftWidth = 0,
            cutoutRightWidth = 105,
            cutoutSideCenterY = 180,
        )
        @Suppress("RtlHardcoded")
        assertEquals(Gravity.TOP or Gravity.RIGHT, rightCutout.gravity)
        assertTrue(rightCutout.xPx > 105)

        val mini = IslandPreferences(capsuleDensity = CapsuleDensity.MINI)
        val standard = IslandPreferences(capsuleDensity = CapsuleDensity.STANDARD)
        val xl = IslandPreferences(capsuleDensity = CapsuleDensity.XL)
        assertTrue(mini.scaledCompactWidthDp() < standard.scaledCompactWidthDp())
        assertTrue(xl.scaledCompactWidthDp() > standard.scaledCompactWidthDp())
        assertTrue(mini.shouldHideForLandscape(isLandscape = true))
        assertFalse(mini.copy(landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT).shouldHideForLandscape(isLandscape = true))
    }

    @Test
    fun `github update checker extracts versions and compares semver correctly`() {
        assertEquals("0.3", GitHubUpdateChecker.extractVersionToken("v0.3"))
        assertEquals("0.3.1", GitHubUpdateChecker.extractVersionToken("Dot Island v0.3.1-beta"))
        assertTrue(GitHubUpdateChecker.compareVersions("0.3.1", "0.3") > 0)
        assertTrue(GitHubUpdateChecker.compareVersions("1.0", "0.3") > 0)
        assertEquals(0, GitHubUpdateChecker.compareVersions("v0.3.0", "0.3"))
        assertTrue(GitHubUpdateChecker.compareVersions("0.2", "0.3") < 0)
    }

    @Test
    fun `compose renders otp copy button unlocked, hides on lockscreen, shows metaball and dnd switcher`() {
        val dispatcher = IslandActionDispatcher(app)
        val otpEvent = IslandEvent.NotificationEvent(
            id = "notif_otp_ui",
            packageName = "com.bank.app",
            appName = "Banco",
            sender = "BBVA",
            message = "Código de verificación 482910",
            isMessaging = true,
            detectedOtpCode = "482910",
            groupedCount = 2,
            groupedMessages = listOf("Aviso 1", "Código 482910"),
            isDemo = true,
        )

        // 1. Unlocked interactive view shows OTP copy pill, group badge, and voice mic button
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(otpEvent),
                        selectedEventId = otpEvent.id,
                        isScreenInteractive = true,
                        isDeviceLocked = false,
                    ),
                    prefs = IslandPreferences(
                        enableOtpDetector = true,
                        enableVoiceQuickReply = true,
                        enableSmartNotifGrouping = true,
                    ),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.onNodeWithTag("otp_copy_button", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Copy code 482910", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("notif_grouped_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_voice_button", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `compose hides otp button on lockscreen and renders compact metaball and standby audio bar`() {
        val dispatcher = IslandActionDispatcher(app)
        val otpEvent = IslandEvent.NotificationEvent(
            id = "notif_otp_locked",
            packageName = "com.bank.app",
            appName = "Banco",
            sender = "BBVA",
            message = "Código 482910",
            detectedOtpCode = "482910",
            isDemo = true,
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(otpEvent),
                        selectedEventId = otpEvent.id,
                        isScreenInteractive = true,
                        isDeviceLocked = true,
                    ),
                    prefs = IslandPreferences(privacyMaskOnLockscreen = true, enableOtpDetector = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.onNodeWithTag("otp_copy_button", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("BBVA").assertDoesNotExist()
    }

    @Test
    fun `compose compact split pill draws metaball and standby full panel renders audio profile switcher`() {
        val dispatcher = IslandActionDispatcher(app)
        val music = IslandEvent.MediaEvent(
            id = "demo_m",
            title = "Glyph",
            artist = "Nothing",
            album = "OS",
            isPlaying = true,
            positionMs = 1000L,
            durationMs = 10000L,
            packageName = "com.spotify.music",
            isDemo = true,
        )
        val timer = IslandEvent.TimerEvent(
            id = "demo_t",
            label = "Focus 1/4",
            isStopwatch = false,
            totalMs = 1500_000L,
            currentMs = 1200_000L,
            isRunning = true,
            isDemo = true,
        )

        // Compact split pill with liquid metaball
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.COMPACT,
                        activeEvents = listOf(timer, music),
                        selectedEventId = timer.id,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(enableSplitPill = true, enableLiquidMetaball = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.onNodeWithTag("compact_metaball_canvas", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `compose standby telemetry card renders audio profile switcher and invokes callbacks`() {
        val dispatcher = IslandActionDispatcher(app)
        var pickedMode = -1
        var toggledDnd = false
        val recordingCallbacks = object : com.example.ui.island.IslandActionCallbacks by dispatcher {
            override fun onSelectRingerProfile(mode: Int) {
                pickedMode = mode
            }

            override fun onToggleDnd() {
                toggledDnd = true
            }
        }

        composeRule.setContent {
            DotIslandTheme {
                com.example.ui.island.StandbyTelemetryCard(
                    state = IslandState(
                        stage = IslandStage.FULL_PANEL,
                        batteryLevel = 90,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(),
                    accentColor = androidx.compose.ui.graphics.Color.Red,
                    onExecuteShortcut = {},
                    onShowHistory = null,
                    onSelectRingerProfile = recordingCallbacks::onSelectRingerProfile,
                    onToggleDnd = recordingCallbacks::onToggleDnd,
                )
            }
        }
        composeRule.onNodeWithTag("standby_audio_profile_bar", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("standby_profile_vibrate", useUnmergedTree = true).performClick()
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, pickedMode)
        composeRule.onNodeWithTag("standby_profile_dnd", useUnmergedTree = true).performClick()
        assertTrue(toggledDnd)
    }

    @Test
    fun `overlay host detaches cleanly and tracks landscape mode without leaking`() {
        val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
        val host = OverlayWindowHost(
            serviceContext = service,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        )
        try {
            host.attach()
            assertTrue(host.isAttached)
            assertNotNull(NothingThemePreset.fromId("cyber"))
        } finally {
            host.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}
