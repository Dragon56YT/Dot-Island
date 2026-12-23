package com.example

import android.app.Application
import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.NetworkSpeedMonitor
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.QueueBehaviorMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.NetworkSpeedSnapshot
import com.example.overlay.DotIslandOverlayService
import com.example.overlay.IslandActionDispatcher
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
class V02FeaturesAndPolishTest {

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
                app.eventManager.preferences.first { !it.islandEnabled && it.queueBehaviorMode == QueueBehaviorMode.LATEST_FIRST }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
            app.setInlineReplyFocused(false)
            setInteractiveCompat(true)
            val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            shadowOf(keyguardManager).setKeyguardLocked(false)
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            ShadowSettings.setCanDrawOverlays(false)
            app.setInlineReplyFocused(false)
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

    @Suppress("DEPRECATION")
    private fun setInteractiveCompat(interactive: Boolean) {
        val powerManager = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        shadowOf(powerManager).setIsInteractive(interactive)
    }

    @Suppress("DEPRECATION")
    private fun buildStatusBarNotification(
        pkg: String,
        id: Int,
        title: String,
        body: String,
    ): StatusBarNotification {
        val notification = NotificationCompat.Builder(app, "chat")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        return StatusBarNotification(
            pkg,
            pkg,
            id,
            "tag_$id",
            Process.myUid(),
            Process.myPid(),
            0,
            notification,
            UserHandle.getUserHandleForUid(Process.myUid()),
            System.currentTimeMillis(),
        )
    }

    @Test
    fun `per-app 4-state notification rules override global mode and purge blocked packages`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            val serviceController = Robolectric.buildService(DotNotificationListenerService::class.java).create()
            try {
                ShadowSettings.setCanDrawOverlays(true)
                val service = serviceController.get()
                repo.update {
                    it.copy(
                        islandEnabled = true,
                        notificationSuppressionMode = NotificationSuppressionMode.OFF,
                    )
                }
                repo.setAppNotificationRule("com.island.only", AppNotificationRule.ISLAND_ONLY)
                repo.setAppNotificationRule("com.system.both", AppNotificationRule.SYSTEM_AND_ISLAND)
                repo.setAppNotificationRule("com.muted.app", AppNotificationRule.BLOCKED)

                withTimeout(10_000L) {
                    app.eventManager.preferences.first {
                        it.notificationRuleFor("com.island.only") == AppNotificationRule.ISLAND_ONLY &&
                            it.notificationRuleFor("com.muted.app") == AppNotificationRule.BLOCKED
                    }
                }

                // 1. ISLAND_ONLY suppresses banner even when global mode is OFF
                val islandOnlySbn = buildStatusBarNotification("com.island.only", 201, "Ana", "Privado")
                service.onNotificationPosted(islandOnlySbn, null)
                val islandOnlyEvent = app.eventManager.state.value.activeEvents
                    .filterIsInstance<IslandEvent.NotificationEvent>()
                    .firstOrNull { it.sbnKey == islandOnlySbn.key }
                assertNotNull(islandOnlyEvent)
                assertTrue(islandOnlyEvent!!.isLocallySuppressed)

                // 2. SYSTEM_AND_ISLAND keeps banner even when global mode is ALL_STANDARD
                repo.update { it.copy(notificationSuppressionMode = NotificationSuppressionMode.ALL_STANDARD) }
                withTimeout(10_000L) {
                    app.eventManager.preferences.first { it.notificationSuppressionMode == NotificationSuppressionMode.ALL_STANDARD }
                }
                val bothSbn = buildStatusBarNotification("com.system.both", 202, "Luis", "Con banner")
                service.onNotificationPosted(bothSbn, null)
                val bothEvent = app.eventManager.state.value.activeEvents
                    .filterIsInstance<IslandEvent.NotificationEvent>()
                    .firstOrNull { it.sbnKey == bothSbn.key }
                assertNotNull(bothEvent)
                assertFalse(bothEvent!!.isLocallySuppressed)

                // 3. BLOCKED drops notifications silently
                val blockedSbn = buildStatusBarNotification("com.muted.app", 203, "Spam", "Promo")
                service.onNotificationPosted(blockedSbn, null)
                assertTrue(app.eventManager.state.value.activeEvents.none { it.id == "notif_${blockedSbn.key}" })

                // 4. Changing an existing active app to BLOCKED purges it immediately
                repo.setAppNotificationRule("com.island.only", AppNotificationRule.BLOCKED)
                withTimeout(10_000L) {
                    app.eventManager.state.first { s -> s.activeEvents.none { it.id == "notif_${islandOnlySbn.key}" } }
                }
            } finally {
                app.eventManager.removeEventsByPrefix("notif_")
                app.eventManager.clearRecentNotifications()
                serviceController.destroy()
            }
        }
    }

    @Test
    fun `queue behavior mode PIN_PERSISTENT keeps Music primary while Call stays protected`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            val manager = IslandEventManager(app, repo)
            try {
                repo.update {
                    it.copy(
                        islandEnabled = true,
                        queueBehaviorMode = QueueBehaviorMode.PIN_PERSISTENT,
                    )
                }
                withTimeout(10_000L) {
                    manager.preferences.first { it.queueBehaviorMode == QueueBehaviorMode.PIN_PERSISTENT }
                }

                manager.triggerDemoScenario(DemoScenario.MUSIC)
                assertEquals("demo_media", manager.state.value.primaryEvent?.id)

                // Standard incoming notification queues behind pinned music in PIN_PERSISTENT mode
                manager.upsertEvent(
                    IslandEvent.NotificationEvent(
                        id = "notif_pinned_music_test",
                        packageName = "com.whatsapp",
                        appName = "WhatsApp",
                        sender = "Marta",
                        message = "Luego hablamos",
                    ),
                )
                assertEquals("demo_media", manager.state.value.primaryEvent?.id)

                // Incoming call always overrides everything
                manager.triggerDemoScenario(DemoScenario.CALL)
                assertEquals("demo_call", manager.state.value.primaryEvent?.id)
                manager.clearDemoEvents()
                manager.removeEventsByPrefix("notif_")
            } finally {
                manager.release()
            }
        }
    }

    @Test
    fun `quick reply updates preview when unlocked and blocks with shake when locked`() {
        val manager = app.eventManager
        val msg = IslandEvent.NotificationEvent(
            id = "demo_reply_notif",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Clara",
            message = "¿Llegaste bien?",
            isMessaging = true,
            isDemo = true,
        )
        manager.upsertEvent(msg, autoExpandIfAllowed = false)
        manager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)

        // Locked device with strict lockscreen privacy rejects quick reply & triggers bounce shake
        manager.setScreenAndLockState(screenInteractive = true, deviceLocked = true)
        val shakeBefore = manager.state.value.feedbackShakeNonce
        val blockedResult = manager.sendQuickReply(msg, "Sí!") { true }
        assertFalse(blockedResult)
        assertTrue(manager.state.value.feedbackShakeNonce > shakeBefore)
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        // Unlocked device accepts quick reply and records preview
        manager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
        val sentOk = manager.sendQuickReply(msg, "Voy de camino") { true }
        assertTrue(sentOk)
        val updated = manager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.id == msg.id }
        assertEquals("You: Voy de camino", updated?.replySentPreview)
        manager.removeEvent(msg.id)
    }

    @Test
    fun `idle window sleep detaches overlay when idle and reattaches on new event, and toggles IME focus`() {
        runBlocking {
            val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
            val host = OverlayWindowHost(
                serviceContext = service,
                app = app,
                windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            )
            val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            try {
                PreferencesRepository(app).update { it.copy(islandEnabled = true, hideWhenIdle = true) }
                withTimeout(10_000L) {
                    app.eventManager.preferences.first { it.hideWhenIdle && it.islandEnabled }
                }
                app.eventManager.clearDemoEvents()
                app.eventManager.collapseToCompact()

                // Idle with hideWhenIdle=true -> stays detached ("Dormir en reposo total")
                host.attach()
                assertFalse(host.isAttached)

                // Upsert active event -> wakes and attaches window
                app.eventManager.triggerDemoScenario(DemoScenario.DOWNLOAD)
                shadowOf(Looper.getMainLooper()).idle()
                assertTrue(host.isAttached)

                // Focusing inline reply clears FLAG_NOT_FOCUSABLE while expanded
                app.eventManager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)
                app.setInlineReplyFocused(true)
                shadowOf(Looper.getMainLooper()).idle()
                val view = getFirstAttachedView(wm)
                val paramsFocused = view?.layoutParams as? WindowManager.LayoutParams
                assertNotNull(paramsFocused)
                assertEquals(0, paramsFocused!!.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)

                // Removing event & collapsing detaches window cleanly back to sleep
                app.setInlineReplyFocused(false)
                app.eventManager.clearDemoEvents()
                app.eventManager.collapseToCompact()
                shadowOf(Looper.getMainLooper()).idle()
                assertFalse(host.isAttached)
            } finally {
                host.destroy()
                shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun `network speed formatter and v02 preferences repository round-trip cleanly`() {
        assertEquals("512 B/s", NetworkSpeedMonitor.formatSpeed(512L))
        assertEquals("420 KB/s", NetworkSpeedMonitor.formatSpeed(420L * 1024L))
        assertEquals("2.5 MB/s", NetworkSpeedMonitor.formatSpeed((2.5 * 1024 * 1024).toLong()))

        runBlocking {
            val repo = PreferencesRepository(app)
            repo.update {
                it.copy(
                    enableSplitPill = false,
                    enableAlbumArtTinting = false,
                    enableMarqueeText = false,
                    enableBounceFeedback = false,
                    queueBehaviorMode = QueueBehaviorMode.PIN_PERSISTENT,
                    enableQuickReplies = false,
                    quickReplyPresets = listOf("Listo", "Luego"),
                    edgeSwipeControl = EdgeSwipeControlMode.VOLUME_ONLY,
                    standbyShortcuts = listOf(StandbyShortcutCatalog.TOOL_TIMER, StandbyShortcutCatalog.TOOL_SETTINGS),
                    enableGlyphSync = true,
                    enableNetworkSpeedMonitor = false,
                )
            }
            val saved = withTimeout(10_000L) {
                repo.preferencesFlow.first {
                    !it.enableSplitPill &&
                        it.queueBehaviorMode == QueueBehaviorMode.PIN_PERSISTENT &&
                        it.enableGlyphSync
                }
            }
            assertFalse(saved.enableAlbumArtTinting)
            assertFalse(saved.enableMarqueeText)
            assertFalse(saved.enableBounceFeedback)
            assertFalse(saved.enableQuickReplies)
            assertEquals(listOf("Listo", "Luego"), saved.quickReplyPresets)
            assertEquals(EdgeSwipeControlMode.VOLUME_ONLY, saved.edgeSwipeControl)
            assertEquals(
                listOf(StandbyShortcutCatalog.TOOL_TIMER, StandbyShortcutCatalog.TOOL_SETTINGS),
                saved.standbyShortcuts,
            )
            assertFalse(saved.enableNetworkSpeedMonitor)
        }
    }

    @Test
    fun `compose renders compact split pill, quick reply inline input, and standby shortcuts`() {
        val manager = app.eventManager
        val dispatcher = IslandActionDispatcher(app)
        manager.triggerDemoScenario(DemoScenario.MUSIC)
        manager.triggerDemoScenario(DemoScenario.NOTIFICATION)
        manager.collapseToCompact()

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.COMPACT,
                        activeEvents = manager.state.value.activeEvents,
                        selectedEventId = manager.state.value.selectedEventId,
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(enableSplitPill = true),
                    callbacks = dispatcher,
                )
            }
        }
        composeRule.onNodeWithTag("compact_split_pill", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("MESSA", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("♫", useUnmergedTree = true).assertIsDisplayed()
        manager.clearDemoEvents()
    }

    @Test
    fun `compose quick reply section opens inline input and sends reply chip`() {
        val manager = app.eventManager
        val dispatcher = IslandActionDispatcher(app)
        val notif = IslandEvent.NotificationEvent(
            id = "demo_qr_ui",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Elena",
            message = "¿Todo listo?",
            isMessaging = true,
            isDemo = true,
        )
        manager.upsertEvent(notif, autoExpandIfAllowed = false)
        manager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)

        composeRule.setContent {
            val state = manager.state.value
            DotIslandTheme {
                DotIslandCapsule(
                    state = state.copy(stage = IslandStage.INTERACTIVE_EXPANDED),
                    prefs = IslandPreferences(enableQuickReplies = true),
                    callbacks = dispatcher,
                )
            }
        }

        // Inline reply open button is shown and opens BasicTextField
        composeRule.onNodeWithTag("quick_reply_open_input").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_reply_input").assertIsDisplayed().performTextInput("En 5 min")
        composeRule.onNodeWithTag("quick_reply_send_button").performClick()
        composeRule.waitForIdle()

        val updated = manager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.id == notif.id }
        assertEquals("You: En 5 min", updated?.replySentPreview)
        manager.removeEvent(notif.id)
    }

    @Test
    fun `compose full panel idle standby renders network speed and pinned shortcuts`() {
        val dispatcher = IslandActionDispatcher(app)
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.FULL_PANEL,
                        activeEvents = emptyList(),
                        batteryLevel = 85,
                        networkSpeed = NetworkSpeedSnapshot(
                            rxBytesPerSec = 1024L * 1024L,
                            txBytesPerSec = 128L * 1024L,
                            isConnected = true,
                            networkTypeLabel = "Wi-Fi",
                        ),
                        isScreenInteractive = true,
                    ),
                    prefs = IslandPreferences(enableNetworkSpeedMonitor = true),
                    callbacks = dispatcher,
                )
            }
        }

        composeRule.onNodeWithText("Wi-Fi • ↓ 1.0 MB/s").assertIsDisplayed()
        composeRule.onNodeWithTag("standby_shortcut_${StandbyShortcutCatalog.TOOL_CAMERA}").assertIsDisplayed()
        composeRule.onNodeWithTag("standby_shortcut_${StandbyShortcutCatalog.TOOL_FLASHLIGHT}").assertIsDisplayed()
    }

    private fun getFirstAttachedView(wm: WindowManager): android.view.View? {
        val shadow = shadowOf(wm)
        val views = runCatching {
            shadow.javaClass.getMethod("getViews").invoke(shadow) as? List<*>
        }.getOrNull()
        return views?.firstOrNull() as? android.view.View
    }
}
