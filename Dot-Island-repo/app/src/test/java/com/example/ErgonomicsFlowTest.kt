package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.ClipVaultItem
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LabToolsScreen
import com.example.ui.theme.DotIslandTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ErgonomicsFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        runBlocking {
            app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
            PreferencesRepository(app).update { IslandPreferences(islandEnabled = false, autoCollapseSec = 3) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled && it.autoCollapseSec == 3 }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.eventManager.clearDemoEvents()
            app.eventManager.collapseToCompact()
            PreferencesRepository(app).update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun testCallbacks(
        onTogglePin: () -> Unit = {},
        onCollapse: () -> Unit = {},
        onPlayPause: () -> Unit = {},
    ): IslandActionCallbacks = object : IslandActionCallbacks {
        override fun onTap() = Unit
        override fun onLongPress() = Unit
        override fun onCollapse() = onCollapse()
        override fun onSelectEvent(eventId: String) = Unit
        override fun onCycleNextEvent() = Unit
        override fun onCyclePreviousEvent() = Unit
        override fun onExpandNextStage() = Unit
        override fun onMuteNotificationApp(packageName: String) = Unit
        override fun onDismissEvent(eventId: String) = Unit
        override fun onOpenEventApp(event: IslandEvent) = Unit
        override fun onMediaPlayPause() = onPlayPause()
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
        override fun onToggleExpandedPinned() = onTogglePin()
    }

    private fun sampleMedia() = IslandEvent.MediaEvent(
        id = "m1",
        title = "Midnight",
        artist = "Glyphs",
        album = "Nothing LP",
        isPlaying = true,
        positionMs = 15_000L,
        durationMs = 180_000L,
        packageName = "com.example.music",
    )

    @Test
    fun `event manager holds auto collapse when pinned or inline reply focused`() = runBlocking {
        val manager = app.eventManager
        manager.upsertEvent(sampleMedia(), autoExpandIfAllowed = false)
        manager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = true)
        manager.setExpandedPinned(true)
        assertTrue(manager.state.value.isExpandedPinned)

        delay(3_250L)
        assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)

        manager.setAutoCollapseHold("inline_reply", true)
        manager.setExpandedPinned(false)
        assertFalse(manager.state.value.isExpandedPinned)

        delay(3_250L)
        assertEquals(IslandStage.INTERACTIVE_EXPANDED, manager.state.value.stage)

        manager.collapseToCompact()
        assertEquals(IslandStage.COMPACT, manager.state.value.stage)
        assertFalse(manager.state.value.isExpandedPinned)
    }

    @Test
    fun `auto expanded media has 1-tap play pause button`() {
        var playPauseClicks = 0
        val media = sampleMedia()

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.AUTO_EXPANDED,
                        activeEvents = listOf(media),
                        selectedEventId = media.id,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = testCallbacks(onPlayPause = { playPauseClicks++ }),
                )
            }
        }

        composeRule.onNodeWithTag("auto_expanded_media_play_pause", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, playPauseClicks)
    }

    @Test
    fun `interactive expanded header exposes pin and collapse controls`() {
        var pinClicks = 0
        var collapseClicks = 0
        val media = sampleMedia()

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(media),
                        selectedEventId = media.id,
                        isExpandedPinned = false,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = testCallbacks(
                        onTogglePin = { pinClicks++ },
                        onCollapse = { collapseClicks++ },
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("expanded_pin_button", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("expanded_collapse_button", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, pinClicks)
        assertEquals(1, collapseClicks)
    }

    @Test
    fun `full panel separates dedicated sub-tabs and removes duplicate 5m quick tool`() {
        val state = IslandState(
            stage = IslandStage.FULL_PANEL,
            clipVault = listOf(ClipVaultItem(id = "c1", text = "991200", sourceLabel = "OTP", isOtp = true)),
            recentNotifications = listOf(
                IslandEvent.NotificationEvent(
                    id = "n1",
                    packageName = "com.example.mail",
                    appName = "Mail",
                    sender = "Ana",
                    message = "Hi",
                ),
            ),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = state,
                    prefs = IslandPreferences(enableClipVault = true, enableAudioRecorderModule = true),
                    callbacks = testCallbacks(),
                )
            }
        }

        composeRule.onNodeWithTag("full_panel_event_tab", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("full_panel_recordings_tab", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("full_panel_clips_tab", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("full_panel_alerts_tab", useUnmergedTree = true).assertIsDisplayed()

        // Preset 5m remains in full_panel_timer_presets_row while duplicate 5m button in quick tools row is gone.
        composeRule.onNodeWithTag("panel_timer_preset_5m", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("5m", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `home cockpit quick controls and empty try demo trigger expected callbacks`() {
        var appearanceClicks = 0
        var behaviorClicks = 0
        var pauseClicks = 0
        var demoClicks = 0

        composeRule.setContent {
            DotIslandTheme {
                HomeScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = true,
                    ),
                    callbacks = testCallbacks(),
                    onToggleMaster = {},
                    onSelectStage = {},
                    onNavigatePermissions = {},
                    onNavigateCalibrator = {},
                    onNavigateLab = {},
                    contentPadding = PaddingValues(0.dp),
                    onNavigateAppearance = { appearanceClicks++ },
                    onNavigateBehavior = { behaviorClicks++ },
                    onQuickPauseCapsule15m = { pauseClicks++ },
                    onTriggerQuickDemo = { demoClicks++ },
                )
            }
        }

        composeRule.onNodeWithTag("home_modules_badge").performClick()
        composeRule.onNodeWithTag("home_appearance_shortcut").performScrollTo().performClick()
        composeRule.onNodeWithTag("home_quick_pause_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("home_empty_try_demo").performScrollTo().performClick()

        assertEquals(1, behaviorClicks)
        assertEquals(1, appearanceClicks)
        assertEquals(1, pauseClicks)
        assertEquals(1, demoClicks)
    }

    @Test
    fun `appearance jump bar and collapsed stage bar work`() {
        var selectedStage: IslandStage = IslandStage.COMPACT
        composeRule.setContent {
            DotIslandTheme {
                AppearanceScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(stage = IslandStage.COMPACT),
                    callbacks = testCallbacks(),
                    onSelectStage = { selectedStage = it },
                    onCapsuleDensityChange = {},
                    onWidthChange = {},
                    onHeightChange = {},
                    onVerticalOffsetChange = {},
                    onHorizontalOffsetChange = {},
                    onCornerRadiusChange = {},
                    onTransparencyChange = {},
                    onAccentChange = {},
                    onShowCameraCutoutChange = {},
                    onExpandBelowCameraChange = {},
                    onEnableSplitPillChange = {},
                    onEnableLiquidMetaballChange = {},
                    onEnableRealAudioVisualizerChange = {},
                    onEnableAlbumArtTintingChange = {},
                    onEnableMarqueeTextChange = {},
                    onEnableBounceFeedbackChange = {},
                    onOpenCalibrator = {},
                    onApplyThemePreset = {},
                    onReset = {},
                    contentPadding = PaddingValues(0.dp),
                    previewStage = selectedStage,
                )
            }
        }

        composeRule.onNodeWithTag("appearance_section_jump_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_jump_2").performClick()
        composeRule.onNodeWithTag("toggle_sticky_preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_collapsed_stage_bar").assertIsDisplayed()
    }

    @Test
    fun `behavior next category button advances through all four tabs`() {
        composeRule.setContent {
            DotIslandTheme {
                BehaviorScreen(
                    prefs = IslandPreferences(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = true,
                    ),
                    isGlyphHardwareAvailable = true,
                    customRulesCount = 0,
                    onAutoExpandChange = {},
                    onNotificationDurationChange = {},
                    onAutoCollapseChange = {},
                    onTapActionChange = {},
                    onLongPressActionChange = {},
                    onDismissSwipeBehaviorChange = {},
                    onMultiEventModeChange = {},
                    onQueueBehaviorModeChange = {},
                    onNotificationSuppressionModeChange = {},
                    onOverlayRenderModeChange = {},
                    onLandscapeBehaviorChange = {},
                    onHideWhenStatusBarHiddenChange = {},
                    onHideWhenIdleChange = {},
                    onPrivacyMaskChange = {},
                    onPrivacyMaskLockscreenChange = {},
                    onHideOnLockscreenChange = {},
                    onSystemModeAlertsChange = {},
                    onEnableQuickRepliesChange = {},
                    onEnableVoiceQuickReplyChange = {},
                    onEnableOtpDetectorChange = {},
                    onEnableSmartNotifGroupingChange = {},
                    onAutoDndOnPomodoroChange = {},
                    onShowBluetoothAudioBatteryChange = {},
                    onUpdateQuickReplyPresets = {},
                    onEdgeSwipeControlChange = {},
                    onToggleStandbyShortcut = {},
                    onEnableGlyphSyncChange = {},
                    onTestGlyphPulse = {},
                    onEnableNetworkSpeedMonitorChange = {},
                    onMovePriorityUp = {},
                    onMovePriorityDown = {},
                    onOpenAppsFilter = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        // Tabs 0 -> 1 -> 2 -> 3 via bottom CTA
        repeat(3) {
            composeRule.onNodeWithTag("behavior_lazy_column")
                .performScrollToNode(hasTestTag("behavior_next_tab_button"))
            composeRule.onNodeWithTag("behavior_next_tab_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("behavior_next_tab_button").assertDoesNotExist()
    }

    @Test
    fun `lab tools screen renders section jump pills and all six languages define new strings`() {
        composeRule.setContent {
            DotIslandTheme {
                LabToolsScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = true,
                    ),
                    timerSnapshot = InternalTimerSnapshot(),
                    recorderSnapshot = RecorderSnapshot(),
                    onStartTimer = { _, _ -> },
                    onStartStopwatch = {},
                    onToggleTimerPause = {},
                    onAddTimerMinute = {},
                    onStopTimer = {},
                    onStartRecording = { false },
                    onToggleRecordingPause = {},
                    onStopRecording = {},
                    onTogglePlayback = {},
                    onDeleteRecording = {},
                    onTriggerDemo = {},
                    onTriggerComboDemo = {},
                    onTestGlyphPulse = {},
                    onClearDemos = {},
                    onRefreshPermissions = {},
                    onProfileChange = {},
                    onSpeedChange = {},
                    onIntensityChange = {},
                    onDotMatrixChange = {},
                    onMicroInteractionsChange = {},
                    onHapticsChange = {},
                    onBounceFeedbackChange = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithTag("lab_section_jump_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_jump_0").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_jump_3").performClick()

        AppLanguage.entries.forEach { lang ->
            val s = AppStringsCatalog.forLanguage(lang)
            assertTrue(s.home.quickDesignChip.isNotBlank())
            assertTrue(s.home.quickPause15mChip.isNotBlank())
            assertTrue(s.home.quickDemoChip.isNotBlank())
            assertTrue(s.home.tryDemoBtn.isNotBlank())
            assertTrue(s.appearance.jumpBundles.isNotBlank())
            assertTrue(s.appearance.previewCompactBtn.isNotBlank())
            assertTrue(s.behavior.nextTabFmt("X").contains("X"))
            assertTrue(s.lab.jumpTools.isNotBlank())
            assertTrue(s.island.pinExpandedCd.isNotBlank())
            assertTrue(s.island.fullEventTab.isNotBlank())
        }
    }
}
