package com.example

import android.app.Application
import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationLogicAndPriorityTest {

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        PreferencesRepository(app).update { IslandPreferences(islandEnabled = true) }
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        ShadowSettings.setCanDrawOverlays(true)
        setInteractiveCompat(true)
    }

    @org.junit.After
    fun tearDown() = runBlocking {
        ShadowSettings.setCanDrawOverlays(false)
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        PreferencesRepository(app).update { IslandPreferences() }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Suppress("DEPRECATION")
    private fun setInteractiveCompat(interactive: Boolean) {
        val powerManager = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        shadowOf(powerManager).setIsInteractive(interactive)
        val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(keyguardManager).setKeyguardLocked(false)
        shadowOf(keyguardManager).setinRestrictedInputMode(false)
    }

    @Suppress("DEPRECATION")
    private fun buildStatusBarNotification(
        pkg: String = "com.whatsapp",
        id: Int = 101,
        tag: String? = "chat",
        notification: Notification,
    ): StatusBarNotification {
        return StatusBarNotification(
            pkg,
            pkg,
            id,
            tag,
            Process.myUid(),
            Process.myPid(),
            0,
            notification,
            UserHandle.getUserHandleForUid(Process.myUid()),
            System.currentTimeMillis(),
        )
    }

    @Test
    fun `notification suppression mode defaults to HEADS_UP_ONLY and persists changes`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            val initial = withTimeout(10_000L) { repo.preferencesFlow.first() }
            assertEquals(NotificationSuppressionMode.HEADS_UP_ONLY, initial.notificationSuppressionMode)

            repo.update { it.copy(notificationSuppressionMode = NotificationSuppressionMode.ALL_STANDARD) }
            val updated = withTimeout(10_000L) {
                repo.preferencesFlow.first { it.notificationSuppressionMode == NotificationSuppressionMode.ALL_STANDARD }
            }
            assertEquals(NotificationSuppressionMode.ALL_STANDARD, updated.notificationSuppressionMode)

            repo.update { it.copy(notificationSuppressionMode = NotificationSuppressionMode.OFF) }
            val disabled = withTimeout(10_000L) {
                repo.preferencesFlow.first { it.notificationSuppressionMode == NotificationSuppressionMode.OFF }
            }
            assertEquals(NotificationSuppressionMode.OFF, disabled.notificationSuppressionMode)
        }
    }

    @Test
    fun `listener parses MessagingStyle, blanks fallbacks, filters noise, and handles Solo Isla removal safely`() {
        runBlocking {
        val serviceController = Robolectric.buildService(DotNotificationListenerService::class.java).create()
        val service = serviceController.get()

        // Wait until eventManager picks up islandEnabled = true
        withTimeout(10_000L) {
            app.eventManager.preferences.first { it.islandEnabled && it.notificationSuppressionMode == NotificationSuppressionMode.HEADS_UP_ONLY }
        }

        // 1. MessagingStyle with conversation title + sender + body
        val senderPerson = Person.Builder().setName("Lucía").build()
        val msgNotification = NotificationCompat.Builder(app, "messages")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setStyle(
                NotificationCompat.MessagingStyle(Person.Builder().setName("Yo").build())
                    .setConversationTitle("Equipo Nothing")
                    .addMessage("Ya salió el update!", System.currentTimeMillis(), senderPerson),
            )
            .build()
        val chatSbn = buildStatusBarNotification(pkg = "com.whatsapp", id = 1, tag = "grp", notification = msgNotification)

        service.onNotificationPosted(chatSbn, null)

        val chatEvent = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.sbnKey == chatSbn.key }
        assertNotNull(chatEvent)
        assertEquals("Equipo Nothing • Lucía", chatEvent!!.sender)
        assertEquals("Ya salió el update!", chatEvent.message)
        assertTrue(chatEvent.isMessaging)
        assertTrue(chatEvent.isLocallySuppressed)
        assertTrue(app.eventManager.state.value.recentNotifications.any { it.sbnKey == chatSbn.key })

        // Android invokes onNotificationRemoved with REASON_LISTENER_CANCEL after cancelNotification():
        // Dot Island MUST keep the locally suppressed notification intact!
        service.onNotificationRemoved(chatSbn, null, NotificationListenerService.REASON_LISTENER_CANCEL)
        assertTrue(app.eventManager.state.value.activeEvents.any { it.id == "notif_${chatSbn.key}" })
        assertTrue(app.eventManager.state.value.recentNotifications.any { it.sbnKey == chatSbn.key })

        // 2. Group summary & system noise must be ignored
        val groupSummary = NotificationCompat.Builder(app, "messages")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("3 chats")
            .setContentText("Resumen")
            .setGroupSummary(true)
            .setGroup("chats")
            .build()
        val summarySbn = buildStatusBarNotification(pkg = "com.whatsapp", id = 2, tag = "sum", notification = groupSummary)
        service.onNotificationPosted(summarySbn, null)
        assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "notif_${summarySbn.key}" })

        val systemNoise = NotificationCompat.Builder(app, "sys")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Cargando")
            .setContentText("USB conectado")
            .build()
        val sysSbn = buildStatusBarNotification(pkg = "com.android.systemui", id = 3, tag = "usb", notification = systemNoise)
        service.onNotificationPosted(sysSbn, null)
        assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "notif_${sysSbn.key}" })

        // 3. Blank EXTRA_TEXT must fall back cleanly to EXTRA_BIG_TEXT / EXTRA_TEXT_LINES
        val fallbackNotification = NotificationCompat.Builder(app, "news")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Alerta")
            .setContentText("   ")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build().apply {
                extras.putCharSequence(Notification.EXTRA_BIG_TEXT, "Contenido extendido real")
            }
        val fallbackSbn = buildStatusBarNotification(pkg = "com.news.app", id = 4, tag = "news", notification = fallbackNotification)
        service.onNotificationPosted(fallbackSbn, null)
        val fallbackEvent = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.sbnKey == fallbackSbn.key }
        assertNotNull(fallbackEvent)
        assertEquals("Contenido extendido real", fallbackEvent!!.message)
        assertFalse(fallbackEvent.isLocallySuppressed)

        // Real user dismissal removes non-suppressed notification from active events
        service.onNotificationRemoved(fallbackSbn, null, NotificationListenerService.REASON_CANCEL)
        assertFalse(app.eventManager.state.value.activeEvents.any { it.id == "notif_${fallbackSbn.key}" })

        // Cleanup
        app.eventManager.removeEventsByPrefix("notif_")
        app.eventManager.clearRecentNotifications()
        serviceController.destroy()
        }
    }

    @Test
    fun `solo isla never suppresses notifications when keyguard is locked or suppression mode is OFF`() {
        runBlocking {
        val serviceController = Robolectric.buildService(DotNotificationListenerService::class.java).create()
        val service = serviceController.get()

        withTimeout(10_000L) {
            app.eventManager.preferences.first { it.islandEnabled }
        }

        // Lock screen: heads-up suppression must NOT run so lockscreen/AOD keeps alerts visible
        val keyguardManager = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(keyguardManager).setKeyguardLocked(true)

        val highPrio = NotificationCompat.Builder(app, "chat")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Sofía")
            .setContentText("¿Vienes?")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        val lockedSbn = buildStatusBarNotification(pkg = "org.telegram.messenger", id = 11, tag = "tg", notification = highPrio)
        service.onNotificationPosted(lockedSbn, null)

        val lockedEvent = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.sbnKey == lockedSbn.key }
        assertNotNull(lockedEvent)
        assertFalse(lockedEvent!!.isLocallySuppressed)

        // Unlock screen, but turn suppression OFF
        shadowOf(keyguardManager).setKeyguardLocked(false)
        PreferencesRepository(app).update { it.copy(notificationSuppressionMode = NotificationSuppressionMode.OFF) }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { it.notificationSuppressionMode == NotificationSuppressionMode.OFF }
        }

        val offSbn = buildStatusBarNotification(pkg = "org.telegram.messenger", id = 12, tag = "tg2", notification = highPrio)
        service.onNotificationPosted(offSbn, null)
        val offEvent = app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.NotificationEvent>()
            .firstOrNull { it.sbnKey == offSbn.key }
        assertNotNull(offEvent)
        assertFalse(offEvent!!.isLocallySuppressed)

        app.eventManager.removeEventsByPrefix("notif_")
        app.eventManager.clearRecentNotifications()
        serviceController.destroy()
        }
    }

    @Test
    fun `priority stack reordering updates live selection and active reading defers transient expiry`() {
        runBlocking {
        val repo = PreferencesRepository(app)
        val manager = IslandEventManager(app, repo)

        // Set PRIORITY_STACK where MEDIA is initially above NOTIFICATION
        val orderMediaFirst = listOf(
            IslandEventCategory.CALL,
            IslandEventCategory.MEDIA,
            IslandEventCategory.NOTIFICATION,
            IslandEventCategory.NAVIGATION,
            IslandEventCategory.TIMER,
            IslandEventCategory.RECORDING,
            IslandEventCategory.BLUETOOTH,
            IslandEventCategory.BATTERY,
            IslandEventCategory.SYSTEM_EXTRA,
        )
        repo.update {
            it.copy(
                islandEnabled = true,
                multiEventMode = MultiEventMode.PRIORITY_STACK,
                priorityOrder = orderMediaFirst,
                notificationDurationSec = 2,
                autoCollapseSec = 3,
            )
        }
        withTimeout(10_000L) {
            manager.preferences.first {
                it.multiEventMode == MultiEventMode.PRIORITY_STACK &&
                    it.priorityOrder.indexOf(IslandEventCategory.MEDIA) < it.priorityOrder.indexOf(IslandEventCategory.NOTIFICATION)
            }
        }

        manager.triggerDemoScenario(DemoScenario.MUSIC)
        manager.upsertEvent(
            IslandEvent.NotificationEvent(
                id = "notif_prio_test",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                sender = "Carlos",
                message = "Reunión en 5 min",
                isPersistent = false,
            ),
            transientTimeoutSec = 2,
        )
        // In PRIORITY_STACK with MEDIA > NOTIFICATION, MEDIA stays primary
        assertEquals("demo_media", manager.state.value.primaryEvent?.id)

        // User drags NOTIFICATION above MEDIA -> live selection aligns immediately
        val orderNotifFirst = listOf(
            IslandEventCategory.CALL,
            IslandEventCategory.NOTIFICATION,
            IslandEventCategory.MEDIA,
            IslandEventCategory.NAVIGATION,
            IslandEventCategory.TIMER,
            IslandEventCategory.RECORDING,
            IslandEventCategory.BLUETOOTH,
            IslandEventCategory.BATTERY,
            IslandEventCategory.SYSTEM_EXTRA,
        )
        repo.update { it.copy(priorityOrder = orderNotifFirst) }
        withTimeout(10_000L) {
            manager.state.first { it.primaryEvent?.id == "notif_prio_test" }
        }
        assertEquals("notif_prio_test", manager.state.value.primaryEvent?.id)

        // User opens INTERACTIVE_EXPANDED to read the notification: even after TTL (2s), it is NOT yanked away
        manager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)
        delay(2300L)
        assertNotNull(manager.state.value.activeEvents.firstOrNull { it.id == "notif_prio_test" })
        assertEquals("notif_prio_test", manager.state.value.primaryEvent?.id)

        // Collapse to COMPACT -> within ~1.2s the deferred expiry completes and returns cleanly to demo_media
        manager.collapseToCompact()
        withTimeout(10_000L) {
            manager.state.first { it.activeEvents.none { ev -> ev.id == "notif_prio_test" } }
        }
        assertEquals("demo_media", manager.state.value.primaryEvent?.id)
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)
        // Intercepted notification stays in recent history until user clears it
        assertTrue(manager.state.value.recentNotifications.any { it.id == "notif_prio_test" })
        manager.clearRecentNotifications()
        assertTrue(manager.state.value.recentNotifications.isEmpty())

        manager.clearDemoEvents()
        }
    }
}
