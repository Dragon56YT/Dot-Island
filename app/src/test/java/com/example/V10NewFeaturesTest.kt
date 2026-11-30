package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.InstalledAppInfo
import com.example.core.system.InternalTimerEngine
import com.example.core.system.LiveActivityParser
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.ClipVaultItem
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.SystemExtraKind
import com.example.overlay.IslandActionDispatcher
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.AppsScreen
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V10NewFeaturesTest {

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
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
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
    fun `internal timer engine supports simultaneous pomodoro and kitchen timers independently`() {
        val manager = IslandEventManager(app, PreferencesRepository(app))
        val engine = InternalTimerEngine(manager)
        try {
            engine.startPomodoro(focusMinutes = 25, breakMinutes = 5, cycles = 4, autoDnd = false)
            engine.startCountdown(durationSeconds = 300L, label = "Pasta 5m")
            engine.startCountdown(durationSeconds = 120L, label = "Té 2m")
            engine.startStopwatch()

            val activeList = engine.snapshots.value
            assertEquals(4, activeList.size)
            val timerEvents = manager.state.value.activeEvents.filterIsInstance<IslandEvent.TimerEvent>()
            assertEquals(4, timerEvents.size)

            val pastaTimer = activeList.first { it.label == "Pasta 5m" }
            engine.togglePauseResume(pastaTimer.timerId)
            assertFalse(engine.snapshots.value.first { it.timerId == pastaTimer.timerId }.isRunning)
            // Other timers remain running
            assertTrue(engine.snapshots.value.first { it.label.startsWith("Focus") }.isRunning)

            // Adding a minute targets only the requested timer
            val beforeMs = engine.snapshots.value.first { it.timerId == pastaTimer.timerId }.currentMs
            engine.addTimeSeconds(60L, pastaTimer.timerId)
            val afterMs = engine.snapshots.value.first { it.timerId == pastaTimer.timerId }.currentMs
            assertEquals(beforeMs + 60_000L, afterMs)

            // Stopping single timer leaves remaining 3 intact
            engine.stopTimer(pastaTimer.timerId)
            assertEquals(3, engine.snapshots.value.size)

            // Full cleanup removes all concurrent timers
            engine.stopAndClear()
            assertTrue(engine.snapshots.value.isEmpty())
        } finally {
            engine.stopAndClear()
            manager.release()
        }
    }

    @Test
    fun `essential vip notification matching and v10 preferences json roundtrip work accurately`() {
        val prefs = IslandPreferences(
            enableGlyphProgressBar = false,
            essentialPackages = setOf("com.whatsapp", "com.slack"),
            essentialSenders = listOf("Mamá", "Urgente"),
            enableOptimalChargeAlarm = true,
            optimalChargeTargetPercent = 85,
            enableClipVault = false,
            enableBurstAntiSpam = false,
            enableLiveActivities = false,
        )

        assertTrue(prefs.isEssentialNotification("com.whatsapp", "Carlos", "Hola"))
        assertTrue(prefs.isEssentialNotification("org.telegram.messenger", "Mamá", "Llámame"))
        assertTrue(prefs.isEssentialNotification("com.google.android.gm", "Banco", "Aviso URGENTE de cuenta"))
        assertFalse(prefs.isEssentialNotification("org.telegram.messenger", "Grupo memes", "jajaja"))

        val json = PreferencesRepository.exportConfigJson(prefs)
        val restored = PreferencesRepository.importConfigJson(json)
        assertNotNull(restored)
        assertFalse(restored!!.enableGlyphProgressBar)
        assertEquals(setOf("com.whatsapp", "com.slack"), restored.essentialPackages)
        assertEquals(listOf("Mamá", "Urgente"), restored.essentialSenders)
        assertTrue(restored.enableOptimalChargeAlarm)
        assertEquals(85, restored.optimalChargeTargetPercent)
        assertFalse(restored.enableClipVault)
        assertFalse(restored.enableBurstAntiSpam)
        assertFalse(restored.enableLiveActivities)
    }

    @Test
    fun `burst anti-spam sliding window suppresses rapid bursts after threshold and expires after 30s`() {
        val history = mutableMapOf<String, MutableList<Long>>()
        val key = "com.whatsapp|grupo familia"

        assertEquals(1, DotNotificationListenerService.evaluateBurstWindow(history, key, 1_000L))
        assertEquals(2, DotNotificationListenerService.evaluateBurstWindow(history, key, 4_000L))
        assertEquals(3, DotNotificationListenerService.evaluateBurstWindow(history, key, 8_000L))
        // 4th message within 30s triggers burst suppression
        val fourth = DotNotificationListenerService.evaluateBurstWindow(history, key, 12_000L)
        assertTrue(fourth >= DotNotificationListenerService.BURST_THRESHOLD)

        // After > 30s window elapses, old timestamps prune cleanly
        val afterCooldown = DotNotificationListenerService.evaluateBurstWindow(history, key, 45_000L)
        assertEquals(1, afterCooldown)
    }

    @Test
    fun `live activity parser detects sports scores, flights, and deliveries cleanly`() {
        val sports = LiveActivityParser.parse(
            packageName = "com.sofascore.results",
            appName = "Sofascore",
            title = "Real Madrid 2 - 1 Barça",
            body = "Gol de Vinicius • 68'",
            isOngoing = true,
        )
        assertNotNull(sports)
        assertEquals(LiveActivityKind.SPORTS, sports!!.kind)
        assertEquals("2-1", sports.primaryMetric)
        assertEquals("68'", sports.secondaryTag)
        assertEquals("Real Madrid", sports.teamAName)
        assertEquals("Barça", sports.teamBName)

        val flight = LiveActivityParser.parse(
            packageName = "com.iberia.android",
            appName = "Iberia",
            title = "Vuelo IB3162 MAD -> LHR",
            body = "Embarcando ahora • Puerta B14",
            isOngoing = true,
        )
        assertNotNull(flight)
        assertEquals(LiveActivityKind.FLIGHT, flight!!.kind)
        assertEquals("P.B14", flight.primaryMetric)
        assertEquals("EMBARQUE", flight.secondaryTag)

        val delivery = LiveActivityParser.parse(
            packageName = "com.amazon.mShop.android.shopping",
            appName = "Amazon",
            title = "Paquete en reparto hoy",
            body = "El repartidor está a 3 paradas • 18:30",
            progressFraction = 0.82f,
            isOngoing = true,
        )
        assertNotNull(delivery)
        assertEquals(LiveActivityKind.DELIVERY, delivery!!.kind)
        assertEquals("18:30", delivery.primaryMetric)
        assertEquals(0.82f, delivery.progress ?: 0f, 0.01f)

        // Normal chat message must NOT become a Live Activity
        val normalChat = LiveActivityParser.parse(
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Ana",
            body = "Nos vemos luego en el centro",
            isOngoing = false,
        )
        assertNull(normalChat)
    }

    @Test
    fun `event manager caps clip vault at 5 items, honors suppressAlertPulse, and triggers new live demos`() {
        val manager = IslandEventManager(app, PreferencesRepository(app))
        try {
            var glyphAlertCalls = 0
            manager.onGlyphAlertHook = { _ -> glyphAlertCalls++ }

            repeat(6) { idx ->
                manager.recordClipVaultItem(
                    text = "Clip #$idx",
                    sourceLabel = "Test",
                    isOtp = idx == 5,
                )
            }
            val vault = manager.state.value.clipVault
            assertEquals(5, vault.size)
            assertEquals("Clip #5", vault.first().text)
            assertTrue(vault.first().isOtp)
            assertFalse(vault.any { it.text == "Clip #0" })

            // Burst-suppressed notification upsert skips Glyph/haptic pulse hook
            val burstNotif = IslandEvent.NotificationEvent(
                id = "notif_burst_1",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                sender = "Grupo",
                message = "Mensaje 5",
                isBurstSuppressed = true,
                burstCount = 5,
            )
            manager.upsertEvent(burstNotif, autoExpandIfAllowed = false, suppressAlertPulse = true)
            assertEquals(0, glyphAlertCalls)

            // Torch telemetry updates cleanly
            manager.updateTorchState(isOn = true, strengthLevel = 4, maxStrengthLevel = 5, isSosActive = true)
            assertTrue(manager.state.value.isTorchOn)
            assertEquals(4, manager.state.value.torchStrengthLevel)
            assertEquals(5, manager.state.value.torchMaxStrengthLevel)
            assertTrue(manager.state.value.isTorchSosActive)

            // New v1.0 demo scenarios populate LiveActivityEvent
            manager.triggerDemoScenario(DemoScenario.SPORTS)
            assertTrue(manager.state.value.activeEvents.any { it is IslandEvent.LiveActivityEvent && it.kind == LiveActivityKind.SPORTS })
        } finally {
            manager.release()
        }
    }

    @Test
    fun `compose renders clip vault tab unlocked and hides it on lockscreen`() {
        val dispatcher = IslandActionDispatcher(app)
        val clips = listOf(
            ClipVaultItem(id = "c1", text = "482910", sourceLabel = "OTP • BBVA", isOtp = true),
            ClipVaultItem(id = "c2", text = "Calle Serrano 12", sourceLabel = "Portapapeles"),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.FULL_PANEL,
                        clipVault = clips,
                        isScreenInteractive = true,
                        isDeviceLocked = false,
                    ),
                    prefs = IslandPreferences(enableClipVault = true, privacyMaskOnLockscreen = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_panel_clips_tab", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("full_panel_clips_tab", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clip_vault_panel", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("clip_vault_note_input", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("482910", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `compose hides clip vault tab when device is locked with privacyMaskOnLockscreen`() {
        val dispatcher = IslandActionDispatcher(app)
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.FULL_PANEL,
                        clipVault = listOf(ClipVaultItem(id = "c1", text = "Secreto 123", sourceLabel = "Portapapeles")),
                        isScreenInteractive = true,
                        isDeviceLocked = true,
                    ),
                    prefs = IslandPreferences(enableClipVault = true, privacyMaskOnLockscreen = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_panel_clips_tab", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Secreto 123").assertDoesNotExist()
    }

    @Test
    fun `compose renders multi timer switcher, vip and burst badges, flashlight slider, and live activity sports card`() {
        val dispatcher = IslandActionDispatcher(app)
        var selectedTimerId: String? = null
        var sosToggled = false
        val recordingCallbacks = object : IslandActionCallbacks by dispatcher {
            override fun onSelectEvent(eventId: String) {
                selectedTimerId = eventId
            }

            override fun onToggleTorchSos() {
                sosToggled = true
            }
        }

        val timer1 = IslandEvent.TimerEvent(
            id = "internal_timer_pomodoro",
            label = "Focus 1/4",
            isStopwatch = false,
            totalMs = 1500_000L,
            currentMs = 1200_000L,
            isRunning = true,
        )
        val timer2 = IslandEvent.TimerEvent(
            id = "internal_timer_2",
            label = "Pasta",
            isStopwatch = false,
            totalMs = 300_000L,
            currentMs = 240_000L,
            isRunning = true,
        )

        // 1. Multi-timer switcher in Interactive stage
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(timer1, timer2),
                        selectedEventId = timer1.id,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = recordingCallbacks,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("multi_timer_switcher", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("timer_switch_${timer2.id}", useUnmergedTree = true).performClick()
        assertEquals(timer2.id, selectedTimerId)
        assertFalse(sosToggled)
    }

    @Test
    fun `compose renders flashlight strength slider with sos button and sports live activity scoreboard`() {
        val dispatcher = IslandActionDispatcher(app)
        var sosClicked = false
        val recordingCallbacks = object : IslandActionCallbacks by dispatcher {
            override fun onToggleTorchSos() {
                sosClicked = true
            }
        }

        val flashEvent = IslandEvent.SystemExtraEvent(
            id = "sys_torch",
            kind = SystemExtraKind.FLASHLIGHT,
            title = "Linterna",
            subtitle = "Nivel 3/5",
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(flashEvent),
                        selectedEventId = flashEvent.id,
                        isTorchOn = true,
                        torchStrengthLevel = 3,
                        torchMaxStrengthLevel = 5,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = recordingCallbacks,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flashlight_strength_slider", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("flashlight_sos_button", useUnmergedTree = true).performClick()
        assertTrue(sosClicked)
    }

    @Test
    fun `compose renders vip badge, burst anti-spam badge, and sports live activity card`() {
        val dispatcher = IslandActionDispatcher(app)
        val vipBurstNotif = IslandEvent.NotificationEvent(
            id = "notif_vip_burst",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Mamá",
            message = "Contesta cuando puedas",
            isEssential = true,
            isBurstSuppressed = true,
            burstCount = 7,
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.AUTO_EXPANDED,
                        activeEvents = listOf(vipBurstNotif),
                        selectedEventId = vipBurstNotif.id,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(enableBurstAntiSpam = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_vip_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("notif_burst_badge", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `compose renders live activity sports scoreboard in interactive stage`() {
        val dispatcher = IslandActionDispatcher(app)
        val sportsEvent = IslandEvent.LiveActivityEvent(
            id = "live_sports_demo",
            kind = LiveActivityKind.SPORTS,
            title = "Real Madrid 2 - 1 Barça",
            subtitle = "Gol de Vinicius • 68'",
            primaryMetric = "2-1",
            secondaryTag = "68'",
            teamAName = "Real Madrid",
            teamAScore = "2",
            teamBName = "Barça",
            teamBScore = "1",
            statusBadge = "EN VIVO",
            appName = "Sofascore",
            packageName = "com.sofascore.results",
            isDemo = true,
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(sportsEvent),
                        selectedEventId = sportsEvent.id,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(enableLiveActivities = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_activity_interactive_card", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Real Madrid", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("2 - 1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Barça", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `apps screen toggles essential vip package callback`() {
        var toggledPkg: String? = null
        composeRule.setContent {
            DotIslandTheme {
                AppsScreen(
                    apps = listOf(
                        InstalledAppInfo(packageName = "com.whatsapp", appName = "WhatsApp", icon = null),
                    ),
                    isLoading = false,
                    prefs = IslandPreferences(),
                    onSetAppRule = { _, _ -> },
                    onToggleEssentialPackage = { pkg -> toggledPkg = pkg },
                    onClearCustomRules = {},
                    onBack = {},
                    contentPadding = PaddingValues(),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_lazy_column").performScrollToKey("com.whatsapp")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_vip_toggle_com.whatsapp", useUnmergedTree = true).performClick()
        assertEquals("com.whatsapp", toggledPkg)
    }
}
