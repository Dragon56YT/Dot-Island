package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import android.os.Looper
import com.example.data.prefs.IslandPreferences
import org.junit.After
import org.junit.Before
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Before
    fun resetPreferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PreferencesRepository(context).update { IslandPreferences() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        (context as? DotIslandApplication)?.let { app ->
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
        }
        PreferencesRepository(context).update { IslandPreferences() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `read dot island app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Dot Island", appName)
    }

    @Test
    fun `event manager keeps active calls protected above notifications and music`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            manager.triggerDemoScenario(DemoScenario.CALL)
            assertEquals(IslandEventCategory.CALL, manager.state.value.primaryEvent?.category)

            // Incoming notification, charging or navigation must queue behind an active/ringing call
            manager.triggerDemoScenario(DemoScenario.NOTIFICATION)
            assertEquals(IslandEventCategory.CALL, manager.state.value.primaryEvent?.category)
            assertEquals(2, manager.state.value.activeEvents.size)

            manager.triggerDemoScenario(DemoScenario.NAVIGATION)
            assertEquals(IslandEventCategory.CALL, manager.state.value.primaryEvent?.category)

            manager.clearDemoEvents()
            assertFalse(manager.state.value.hasDemoEvents)
            assertTrue(manager.state.value.activeEvents.isEmpty())
        } finally {
            manager.release()
        }
    }

    @Test
    fun `recent notifications, charging, and timers surface over music and navigation without tick hijacking`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            // Music is playing, then navigation starts -> navigation surfaces
            manager.triggerDemoScenario(DemoScenario.MUSIC)
            assertEquals("demo_media", manager.state.value.primaryEvent?.id)

            manager.triggerDemoScenario(DemoScenario.NAVIGATION)
            assertEquals("demo_nav", manager.state.value.primaryEvent?.id)

            // Notification arrives while Navigation is active -> Notification surfaces immediately
            manager.triggerDemoScenario(DemoScenario.NOTIFICATION)
            assertEquals("demo_notif", manager.state.value.primaryEvent?.id)

            // Background 1s progress update to Music must NOT hijack focus away from Notification
            val currentMusic = manager.state.value.activeEvents
                .first { it.id == "demo_media" } as com.example.domain.model.IslandEvent.MediaEvent
            manager.upsertEvent(currentMusic.copy(positionMs = currentMusic.positionMs + 1000L), autoExpandIfAllowed = false)
            assertEquals("demo_notif", manager.state.value.primaryEvent?.id)

            // Charger plugged in surfaces over notification
            manager.triggerDemoScenario(DemoScenario.CHARGING)
            assertEquals("demo_battery", manager.state.value.primaryEvent?.id)

            // Pomodoro/Timer surfaces over Music cleanly
            manager.triggerDemoScenario(DemoScenario.POMODORO)
            assertEquals("demo_extra", manager.state.value.primaryEvent?.id)

            // Dismissing temporary events returns smoothly to persistent Navigation
            manager.removeEvent("demo_extra")
            manager.removeEvent("demo_battery")
            manager.removeEvent("demo_notif")
            assertEquals("demo_nav", manager.state.value.primaryEvent?.id)

            manager.clearDemoEvents()
        } finally {
            manager.release()
        }
    }

    @Test
    fun `island stage transitions work smoothly across all 4 states`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            assertEquals(IslandStage.COMPACT, manager.state.value.stage)

            manager.triggerDemoScenario(DemoScenario.MUSIC)
            assertEquals(IslandStage.AUTO_EXPANDED, manager.state.value.stage)

            manager.onIslandTap()
            assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)

            manager.onIslandLongPress()
            assertEquals(IslandStage.FULL_PANEL, manager.state.value.stage)

            manager.collapseToCompact()
            assertEquals(IslandStage.COMPACT, manager.state.value.stage)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `preferences repository persists appearance and animation profile`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)

        prefsRepo.update {
            it.copy(
                compactWidthDp = 160f,
                horizontalOffsetDp = -6f,
                showCameraCutoutHole = false,
                privacyMaskNotifications = true,
                animationProfile = AnimationProfile.SMOOTH,
                accentColorId = "matrix_cyan",
            )
        }

        val loaded = prefsRepo.preferencesFlow.first()
        assertEquals(160f, loaded.compactWidthDp, 0.01f)
        assertEquals(-6f, loaded.horizontalOffsetDp, 0.01f)
        assertFalse(loaded.showCameraCutoutHole)
        assertTrue(loaded.privacyMaskNotifications)
        assertEquals(AnimationProfile.SMOOTH, loaded.animationProfile)
        assertEquals("matrix_cyan", loaded.accentColorId)
    }

    @Test
    fun `demo media seek updates position accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            manager.triggerDemoScenario(DemoScenario.MUSIC)
            manager.seekDemoMedia(0.5f)

            val media = manager.state.value.primaryEvent as com.example.domain.model.IslandEvent.MediaEvent
            assertEquals(106_000L, media.positionMs)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `hideWhenIdle and blockedNotificationPackages persist cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)

        prefsRepo.update { it.copy(hideWhenIdle = true) }
        prefsRepo.setAppNotificationEnabled("com.example.noisy", false)

        val loaded = prefsRepo.preferencesFlow.first()
        assertTrue(loaded.hideWhenIdle)
        assertTrue("com.example.noisy" in loaded.blockedNotificationPackages)

        prefsRepo.update { it.copy(blockedNotificationPackages = emptySet()) }
        assertTrue(prefsRepo.preferencesFlow.first().blockedNotificationPackages.isEmpty())
    }

    @Test
    fun `demo recording toggle pauses and resumes cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            manager.triggerDemoScenario(DemoScenario.RECORDING)
            val initial = manager.state.value.primaryEvent as com.example.domain.model.IslandEvent.RecordingEvent
            assertFalse(initial.isPaused)

            manager.toggleDemoRecordingPause()
            val paused = manager.state.value.primaryEvent as com.example.domain.model.IslandEvent.RecordingEvent
            assertTrue(paused.isPaused)

            manager.clearDemoEvents()
            assertTrue(manager.state.value.activeEvents.isEmpty())
        } finally {
            manager.release()
        }
    }

    @Test
    fun `cycling events forward and backward selects expected events and expandOneStep advances cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            manager.triggerDemoScenario(DemoScenario.MUSIC)
            manager.triggerDemoScenario(DemoScenario.TIMER)
            manager.triggerDemoScenario(DemoScenario.CALL)

            assertEquals("demo_call", manager.state.value.primaryEvent?.id)
            manager.cycleNextEvent()
            val afterNext = manager.state.value.primaryEvent?.id
            assertTrue(afterNext != "demo_call")
            manager.cyclePreviousEvent()
            assertEquals("demo_call", manager.state.value.primaryEvent?.id)

            manager.collapseToCompact()
            assertEquals(IslandStage.COMPACT, manager.state.value.stage)
            manager.expandOneStep()
            assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)
            manager.expandOneStep()
            assertEquals(IslandStage.FULL_PANEL, manager.state.value.stage)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `muteNotificationPackage removes active notifications and persists blocklist`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        try {
            manager.upsertEvent(
                com.example.domain.model.IslandEvent.NotificationEvent(
                    id = "notif_test_1",
                    packageName = "com.chat.noisy",
                    appName = "Chat",
                    sender = "Alex",
                    message = "Hola",
                ),
            )
            assertEquals(1, manager.state.value.activeEvents.size)

            manager.muteNotificationPackage("com.chat.noisy")
            assertTrue(manager.state.value.activeEvents.isEmpty())
            val updatedPrefs = kotlinx.coroutines.withTimeout(10_000L) {
                prefsRepo.preferencesFlow.first { "com.chat.noisy" in it.blockedNotificationPackages }
            }
            assertTrue("com.chat.noisy" in updatedPrefs.blockedNotificationPackages)

            manager.setScreenInteractive(false)
            assertFalse(manager.state.value.isScreenInteractive)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `internal timer engine and demo timer add 60 seconds cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val manager = IslandEventManager(context, prefsRepo)
        val timerEngine = com.example.core.system.InternalTimerEngine(manager)
        try {
            timerEngine.startCountdown(durationSeconds = 120L, label = "Focus")
            val initialSnap = timerEngine.snapshot.value
            assertEquals(120_000L, initialSnap.totalMs)

            timerEngine.addTimeSeconds(60L)
            val extendedSnap = timerEngine.snapshot.value
            assertEquals(180_000L, extendedSnap.totalMs)
            assertTrue(extendedSnap.currentMs > 120_000L)
            timerEngine.stopAndClear()

            manager.triggerDemoScenario(DemoScenario.TIMER)
            val demoBefore = manager.state.value.primaryEvent as com.example.domain.model.IslandEvent.TimerEvent
            manager.addTimeToDemoTimer(60L)
            val demoAfter = manager.state.value.primaryEvent as com.example.domain.model.IslandEvent.TimerEvent
            assertEquals(demoBefore.totalMs + 60_000L, demoAfter.totalMs)
            assertEquals(demoBefore.currentMs + 60_000L, demoAfter.currentMs)
            manager.clearDemoEvents()
        } finally {
            timerEngine.stopAndClear()
            manager.release()
        }
    }
}
