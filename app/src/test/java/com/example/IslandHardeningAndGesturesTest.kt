package com.example

import android.Manifest
import android.app.Application
import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.core.system.InternalAudioRecorder
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.overlay.DotIslandAccessibilityService
import com.example.overlay.IslandActionDispatcher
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IslandHardeningAndGesturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        app.eventManager.clearDemoEvents()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenInteractive(false)
    }

    @After
    fun tearDown() {
        app.eventManager.clearDemoEvents()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenInteractive(true)
    }

    @Test
    fun `compose gestures tap, longPress, horizontal swipe and vertical swipe update island state`() {
        val manager = app.eventManager
        val dispatcher = IslandActionDispatcher(app)
        manager.triggerDemoScenario(DemoScenario.MUSIC)
        manager.triggerDemoScenario(DemoScenario.TIMER)
        manager.collapseToCompact()

        composeRule.setContent {
            val state by manager.state.collectAsState()
            val prefs = IslandPreferences(
                enableHaptics = false,
                animationProfile = AnimationProfile.ULTRA,
            )
            DotIslandTheme {
                DotIslandCapsule(
                    state = state,
                    prefs = prefs,
                    callbacks = dispatcher,
                    nativeBlurActive = false,
                    maxAvailableWidthDp = 340f,
                    maxAvailableHeightDp = 280f,
                )
            }
        }

        val capsule = composeRule.onNodeWithTag("dot_island_capsule")
        capsule.assertIsDisplayed()

        // Tap opens INTERACTIVE_EXPANDED
        capsule.performClick()
        composeRule.waitForIdle()
        assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)

        val initialPrimary = manager.state.value.primaryEvent?.id
        assertEquals("demo_timer", initialPrimary)

        // Swipe left cycles to next event ("demo_media")
        capsule.performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals("demo_media", manager.state.value.primaryEvent?.id)

        // Swipe right cycles back to previous event ("demo_timer")
        capsule.performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals("demo_timer", manager.state.value.primaryEvent?.id)

        // Long press on capsule header opens FULL_PANEL (avoiding centered media seek bar)
        capsule.performTouchInput { longClick(position = androidx.compose.ui.geometry.Offset(width * 0.25f, 16f)) }
        composeRule.waitForIdle()
        assertEquals(IslandStage.FULL_PANEL, manager.state.value.stage)

        // Swipe up collapses back to COMPACT
        capsule.performTouchInput {
            swipeUp(startY = height * 0.85f, endY = height * 0.15f)
        }
        composeRule.waitForIdle()
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)

        // Swipe down from compact pill advances to INTERACTIVE_EXPANDED
        capsule.performTouchInput {
            swipeDown(startY = height * 0.5f, endY = height * 0.5f + 100f)
        }
        composeRule.waitForIdle()
        assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)
    }

    @Test
    fun `simultaneous events deduplicate, cap at max limit, and reconcile ghost notifications`() {
        val prefsRepo = PreferencesRepository(app)
        val manager = IslandEventManager(app, prefsRepo)
        try {
            // Deduplication: updating same notification ID replaces in-place without increasing count
            repeat(5) { idx ->
                manager.upsertEvent(
                    IslandEvent.NotificationEvent(
                        id = "notif_dup_key",
                        packageName = "com.example.chat",
                        appName = "Chat",
                        sender = "Alex",
                        message = "Mensaje #$idx",
                    ),
                    autoExpandIfAllowed = false,
                )
            }
            assertEquals(1, manager.state.value.activeEvents.size)

            // Persistent high priority call + navigation + flood of 18 transient notifications
            manager.upsertEvent(
                IslandEvent.CallEvent(
                    id = "call_live_1",
                    callerName = "Soporte",
                    subtitle = "En curso",
                    callState = com.example.domain.model.CallState.ACTIVE,
                    startedAtElapsedMs = 1000L,
                    appName = "Teléfono",
                    isPersistent = true,
                ),
                autoExpandIfAllowed = false,
            )
            repeat(18) { i ->
                manager.upsertEvent(
                    IslandEvent.NotificationEvent(
                        id = "notif_key_$i",
                        packageName = "com.example.mail",
                        appName = "Mail",
                        sender = "Remitente $i",
                        message = "Contenido $i",
                        isPersistent = false,
                    ),
                    autoExpandIfAllowed = false,
                )
            }

            // Queue stays capped at MAX_ACTIVE_EVENTS while preserving persistent call
            assertTrue(manager.state.value.activeEvents.size <= IslandEventManager.MAX_ACTIVE_EVENTS)
            assertTrue(manager.state.value.activeEvents.any { it.id == "call_live_1" })

            // Reconcile removes notifications whose sbn keys are no longer active, keeping active ones
            manager.reconcileActiveNotifications(setOf("live_1", "key_17"))
            val remainingIds = manager.state.value.activeEvents.map { it.id }.toSet()
            assertTrue("call_live_1" in remainingIds)
            assertTrue("notif_key_17" in remainingIds)
            assertFalse("notif_dup_key" in remainingIds)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `permissions snapshot detects runtime and special permission grants and revocations`() {
        val shadowApp = shadowOf(app)

        ShadowSettings.setCanDrawOverlays(false)
        shadowApp.denyPermissions(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        Settings.Secure.putString(app.contentResolver, "enabled_notification_listeners", "")

        val denied = PermissionsChecker.snapshot(app)
        assertFalse(denied.overlayGranted)
        assertFalse(denied.notificationListenerGranted)
        assertFalse(denied.recordAudioGranted)
        assertFalse(denied.corePermissionsReady)

        ShadowSettings.setCanDrawOverlays(true)
        shadowApp.grantPermissions(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        Settings.Secure.putString(
            app.contentResolver,
            "enabled_notification_listeners",
            "${app.packageName}/${com.example.core.system.DotNotificationListenerService::class.java.name}",
        )

        val granted = PermissionsChecker.snapshot(app)
        assertTrue(granted.overlayGranted)
        assertTrue(granted.notificationListenerGranted)
        assertTrue(granted.postNotificationsGranted)
        assertTrue(granted.bluetoothConnectGranted)
        assertTrue(granted.recordAudioGranted)
        assertTrue(granted.corePermissionsReady)

        // Accessibility service alone satisfies anyOverlayReady and corePermissionsReady
        ShadowSettings.setCanDrawOverlays(false)
        Settings.Secure.putInt(app.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        Settings.Secure.putString(
            app.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            "${app.packageName}/${DotIslandAccessibilityService::class.java.name}",
        )
        val a11yOnly = PermissionsChecker.snapshot(app)
        assertTrue(a11yOnly.accessibilityGranted)
        assertTrue(a11yOnly.anyOverlayReady)
        assertTrue(a11yOnly.corePermissionsReady)

        Settings.Secure.putInt(app.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "")
    }

    @Test
    fun `error recovery handles denied audio recording, idle stop calls, and null contentIntent safely`() = runBlocking {
        val shadowApp = shadowOf(app)
        shadowApp.denyPermissions(Manifest.permission.RECORD_AUDIO)
        PreferencesRepository(app).update { it.copy(enableAudioRecorderModule = true) }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { it.enableAudioRecorderModule }
        }

        val recorder = InternalAudioRecorder(app, app.eventManager)
        val started = recorder.startRecording()
        assertFalse(started)
        assertFalse(recorder.snapshot.value.isRecording)
        assertNotNull(recorder.snapshot.value.errorMessage)
        PreferencesRepository(app).update { IslandPreferences() }

        // Calling stop/pause when idle must be safe no-ops
        recorder.togglePauseResume()
        recorder.stopRecording()
        recorder.stopPlayback()
        assertNull(recorder.snapshot.value.playingFilePath)

        // Launching an event with null PendingIntent must safely collapse without throwing
        app.eventManager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)
        app.eventManager.launchEventIntent(null)
        assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)

        // Launching MediaEvent with valid self package fallback resolves launcher activity and collapses
        app.eventManager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)
        app.eventManager.launchEventIntent(
            IslandEvent.MediaEvent(
                id = "media_test_launch",
                title = "Track",
                artist = "Artist",
                album = "Album",
                isPlaying = true,
                positionMs = 1_000L,
                durationMs = 10_000L,
                packageName = app.packageName,
                contentIntent = null,
            ),
        )
        assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)
    }

    @Test
    fun `preferences repository persists full configuration and resets appearance cleanly`() = runBlocking {
        val repo = PreferencesRepository(app)
        val customOrder = listOf(
            IslandEventCategory.TIMER,
            IslandEventCategory.CALL,
            IslandEventCategory.MEDIA,
            IslandEventCategory.NAVIGATION,
            IslandEventCategory.NOTIFICATION,
            IslandEventCategory.RECORDING,
            IslandEventCategory.BLUETOOTH,
            IslandEventCategory.BATTERY,
            IslandEventCategory.SYSTEM_EXTRA,
        )

        repo.update {
            it.copy(
                islandEnabled = true,
                onboardingCompleted = true,
                compactWidthDp = 178f,
                compactHeightDp = 42f,
                verticalOffsetDp = 12f,
                horizontalOffsetDp = -8f,
                cornerRadiusDp = 28f,
                transparencyAlpha = 0.78f,
                accentColorId = "emerald_pulse",
                tapAction = IslandTapAction.OPEN_FULL_PANEL,
                longPressAction = IslandLongPressAction.DISMISS_EVENT,
                multiEventMode = MultiEventMode.CYCLE_CAROUSEL,
                overlayRenderMode = OverlayRenderMode.BELOW_STATUS_BAR,
                landscapeBehavior = com.example.data.prefs.LandscapeBehavior.STAY_TOP,
                showSystemModeAlerts = false,
                expandBelowCamera = false,
                priorityOrder = customOrder,
            )
        }

        val saved = withTimeout(10_000L) {
            repo.preferencesFlow.first { it.compactWidthDp == 178f && it.accentColorId == "emerald_pulse" }
        }
        assertEquals(IslandTapAction.OPEN_FULL_PANEL, saved.tapAction)
        assertEquals(IslandLongPressAction.DISMISS_EVENT, saved.longPressAction)
        assertEquals(MultiEventMode.CYCLE_CAROUSEL, saved.multiEventMode)
        assertEquals(OverlayRenderMode.BELOW_STATUS_BAR, saved.overlayRenderMode)
        assertEquals(com.example.data.prefs.LandscapeBehavior.STAY_TOP, saved.landscapeBehavior)
        assertFalse(saved.showSystemModeAlerts)
        assertFalse(saved.expandBelowCamera)
        assertEquals(IslandEventCategory.TIMER, saved.priorityOrder.first())

        repo.resetAppearanceDefaults()
        val reset = withTimeout(10_000L) {
            repo.preferencesFlow.first { it.compactWidthDp == 136f && it.accentColorId == "nothing_red" }
        }
        assertEquals(36f, reset.compactHeightDp, 0.01f)
        assertEquals(0f, reset.verticalOffsetDp, 0.01f)
        assertTrue(reset.showCameraCutoutHole)
        assertTrue(reset.expandBelowCamera)
        // Behavior settings preserved across appearance reset
        assertEquals(IslandTapAction.OPEN_FULL_PANEL, reset.tapAction)
        assertEquals(OverlayRenderMode.BELOW_STATUS_BAR, reset.overlayRenderMode)

        // Restore defaults so shared DataStore state remains clean for other tests
        repo.update { IslandPreferences() }
    }
}
