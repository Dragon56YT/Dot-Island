package com.example

import android.app.Application
import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.system.DotNotificationListenerService
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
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
class LockscreenAndPrivacyTest {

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
                app.eventManager.preferences.first { !it.islandEnabled && it.privacyMaskOnLockscreen && !it.hideOnLockscreen }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
            @Suppress("DEPRECATION")
            shadowOf(app.getSystemService(Context.POWER_SERVICE) as PowerManager).setIsInteractive(true)
            val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            shadowOf(keyguardManager).setKeyguardLocked(false)
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        ShadowSettings.setCanDrawOverlays(false)
        runBlocking {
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
    fun `lockscreen privacy preferences default safely and persist changes`() {
        runBlocking {
        val repo = PreferencesRepository(app)
        val initial = withTimeout(10_000L) { repo.preferencesFlow.first() }
        assertTrue(initial.privacyMaskOnLockscreen)
        assertFalse(initial.hideOnLockscreen)

        repo.update { it.copy(privacyMaskOnLockscreen = false, hideOnLockscreen = true) }
        val updated = withTimeout(10_000L) {
            repo.preferencesFlow.first { !it.privacyMaskOnLockscreen && it.hideOnLockscreen }
        }
        assertFalse(updated.privacyMaskOnLockscreen)
        assertTrue(updated.hideOnLockscreen)
        }
    }

    @Test
    fun `screen off and lock broadcasts collapse expanded panel to compact and clear pin`() {
        val manager = app.eventManager
        manager.triggerDemoScenario(DemoScenario.MUSIC)
        manager.setStage(IslandStage.FULL_PANEL, scheduleCollapse = false)
        manager.selectEvent("demo_media", pinByUser = true)
        assertEquals(IslandStage.FULL_PANEL, manager.state.value.stage)
        assertEquals("demo_media", manager.state.value.userPinnedEventId)

        // System sends ACTION_SCREEN_OFF -> collapses immediately and sets locked
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(IslandStage.COMPACT, manager.state.value.stage)
        assertNull(manager.state.value.userPinnedEventId)
        assertFalse(manager.state.value.isScreenInteractive)
        assertTrue(manager.state.value.isDeviceLocked)

        // Screen wakes back up on lockscreen -> stays COMPACT and locked
        val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(keyguardManager).setKeyguardLocked(true)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON))
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertTrue(manager.state.value.isScreenInteractive)
        assertTrue(manager.state.value.isDeviceLocked)
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        // User unlocks -> isDeviceLocked becomes false
        shadowOf(keyguardManager).setKeyguardLocked(false)
        app.sendBroadcast(Intent(Intent.ACTION_USER_PRESENT))
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertFalse(manager.state.value.isDeviceLocked)
    }

    @Test
    fun `lockscreen privacy blocks auto expand, manual expand, and notification launch while locked`() {
        val manager = app.eventManager
        val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(keyguardManager).setKeyguardLocked(true)
        manager.setScreenAndLockState(screenInteractive = true, deviceLocked = true)

        val privateNotif = IslandEvent.NotificationEvent(
            id = "notif_lock_test",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "María Privada",
            message = "Clave bancaria 4821",
        )
        manager.upsertEvent(privateNotif, autoExpandIfAllowed = true)

        // Must NOT auto-expand on lockscreen
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        // Tapping, swiping down, or long pressing must NOT open private notification or FULL_PANEL
        manager.onIslandTap()
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        manager.expandOneStep()
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        manager.onIslandLongPress()
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        manager.launchEventIntent(privateNotif)
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        manager.removeEvent("notif_lock_test")
    }

    @Test
    fun `compose capsule redacts sender, body, and AVISOS history when device is locked`() {
        val dispatcher = IslandActionDispatcher(app)
        val secretNotif = IslandEvent.NotificationEvent(
            id = "notif_ui_lock",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Elena Secreta",
            message = "Tu código OTP es 9912",
            isLocallySuppressed = true,
        )
        val lockedState = IslandState(
            stage = IslandStage.INTERACTIVE_EXPANDED,
            activeEvents = listOf(secretNotif),
            selectedEventId = secretNotif.id,
            recentNotifications = listOf(secretNotif),
            isScreenInteractive = true,
            isDeviceLocked = true,
        )
        val prefs = IslandPreferences(privacyMaskOnLockscreen = true)

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = lockedState,
                    prefs = prefs,
                    callbacks = dispatcher,
                )
            }
        }

        composeRule.onNodeWithText("WhatsApp").assertIsDisplayed()
        composeRule.onNodeWithText("Elena Secreta").assertDoesNotExist()
        composeRule.onNodeWithText("Tu código OTP es 9912").assertDoesNotExist()
    }

    @Test
    fun `compose full panel hides AVISOS history chip on lockscreen`() {
        val dispatcher = IslandActionDispatcher(app)
        val secretNotif = IslandEvent.NotificationEvent(
            id = "notif_hist_lock",
            packageName = "com.google.android.gm",
            appName = "Gmail",
            sender = "Banco",
            message = "Extracto confidencial",
        )
        val fullLockedState = IslandState(
            stage = IslandStage.FULL_PANEL,
            activeEvents = emptyList(),
            recentNotifications = listOf(secretNotif),
            isScreenInteractive = true,
            isDeviceLocked = true,
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = fullLockedState,
                    prefs = IslandPreferences(privacyMaskOnLockscreen = true),
                    callbacks = dispatcher,
                )
            }
        }

        composeRule.onNodeWithText("AVISOS (1)").assertDoesNotExist()
        composeRule.onNodeWithText("Banco").assertDoesNotExist()
        composeRule.onNodeWithText("Extracto confidencial").assertDoesNotExist()
    }

    @Test
    fun `overlay window host hides immediately when hideOnLockscreen is enabled and device is locked`() {
        runBlocking {
            ShadowSettings.setCanDrawOverlays(true)
            val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
            val host = OverlayWindowHost(
                serviceContext = service,
                app = app,
                windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            )

            try {
                PreferencesRepository(app).update { it.copy(islandEnabled = true, hideOnLockscreen = true) }
                withTimeout(10_000L) {
                    app.eventManager.preferences.first { it.hideOnLockscreen && it.islandEnabled }
                }

                app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
                val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val getViewsMethod = shadowOf(wm).javaClass.getMethod("getViews")
                val viewsBefore = (getViewsMethod.invoke(shadowOf(wm)) as List<*>).toSet()

                host.attach()
                val viewsAfter = getViewsMethod.invoke(shadowOf(wm)) as List<*>
                val attachedView = (viewsAfter - viewsBefore).single() as View
                assertEquals(View.VISIBLE, attachedView.visibility)

                app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = true)
                host.syncCurrentLayout()
                assertEquals(View.GONE, attachedView.visibility)

                app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
                host.syncCurrentLayout()
                assertEquals(View.VISIBLE, attachedView.visibility)
            } finally {
                host.destroy()
                shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @Test
    fun `FLAG_ONLY_ALERT_ONCE re-post preserves Solo Isla suppression safely`() {
        runBlocking {
        ShadowSettings.setCanDrawOverlays(true)
        val controller = Robolectric.buildService(DotNotificationListenerService::class.java).create()
        try {
            val service = controller.get()

            PreferencesRepository(app).update {
                it.copy(
                    islandEnabled = true,
                    notificationSuppressionMode = NotificationSuppressionMode.HEADS_UP_ONLY,
                )
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first {
                    it.islandEnabled && it.notificationSuppressionMode == NotificationSuppressionMode.HEADS_UP_ONLY
                }
            }

            val notif = NotificationCompat.Builder(app, "alerts")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Alerta Única")
                .setContentText("Mensaje importante")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setOnlyAlertOnce(true)
                .build()
            @Suppress("DEPRECATION")
            val sbn = StatusBarNotification(
                "com.example.chat",
                "com.example.chat",
                99,
                "once",
                Process.myUid(),
                Process.myPid(),
                0,
                notif,
                UserHandle.getUserHandleForUid(Process.myUid()),
                System.currentTimeMillis(),
            )

            service.onNotificationPosted(sbn, null)
            val firstEvent = app.eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.NotificationEvent>()
                .firstOrNull { it.sbnKey == sbn.key }
            assertTrue(firstEvent?.isLocallySuppressed == true)

            // Identical re-post with FLAG_ONLY_ALERT_ONCE keeps existing Solo Isla event intact
            service.onNotificationPosted(sbn, null)
            val afterSecond = app.eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.NotificationEvent>()
                .firstOrNull { it.sbnKey == sbn.key }
            assertTrue(afterSecond?.isLocallySuppressed == true)

            app.eventManager.removeEventsByPrefix("notif_")
        } finally {
            controller.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
        }
    }
}
