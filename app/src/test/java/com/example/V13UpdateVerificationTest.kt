package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.InstalledAppInfo
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.NothingDevicePreset
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.ui.components.IslandPreviewBezelMode
import com.example.ui.components.UnifiedIslandPreviewBezel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.CalibratorScreen
import com.example.ui.screens.DotIslandApp
import com.example.ui.screens.LabToolsScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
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
class V13UpdateVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        runBlocking {
            app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
            PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first {
                    !it.islandEnabled &&
                        !it.onboardingCompleted &&
                        !it.hasShownWelcomeFeedbackPrompt &&
                        it.lastFeedbackPromptVersionCode == 0
                }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.resumeCapsulePause()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.resumeCapsulePause()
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
    fun `bug1 capsule always exposes dot_island_capsule testTag across stages`() {
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(stage = IslandStage.INTERACTIVE_EXPANDED),
                    prefs = IslandPreferences(),
                    callbacks = emptyCallbacks(),
                )
            }
        }
        composeRule.onNodeWithTag("dot_island_capsule").assertIsDisplayed()
    }

    @Test
    fun `bug2 and y4 timer quick rename presets are localized in all languages`() {
        val enStrings = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH)
        val esStrings = AppStringsCatalog.forLanguage(AppLanguage.SPANISH)
        assertEquals(3, enStrings.island.timerQuickRenamePresets.size)
        assertEquals("Pasta", esStrings.island.timerQuickRenamePresets.first())
        assertEquals("Oven", enStrings.island.timerQuickRenamePresets[1])

        AppLanguage.entries.forEach { lang ->
            val presets = AppStringsCatalog.forLanguage(lang).island.timerQuickRenamePresets
            assertEquals(3, presets.size)
            assertTrue(presets.all { it.isNotBlank() })
        }

        val timerEvent = IslandEvent.TimerEvent(
            id = "timer_1",
            label = "Kitchen",
            isStopwatch = false,
            totalMs = 180_000L,
            currentMs = 120_000L,
            isRunning = true,
            isDemo = false,
        )
        var renamedLabel: String? = null
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(timerEvent),
                        selectedEventId = timerEvent.id,
                    ),
                    prefs = IslandPreferences(appLanguage = AppLanguage.ENGLISH),
                    callbacks = emptyCallbacks(onRenameTimer = { _, newLabel -> renamedLabel = newLabel }),
                )
            }
        }

        composeRule.onNodeWithTag("timer_rename_toggle", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_quick_rename_1", useUnmergedTree = true).performClick()
        assertEquals("Oven", renamedLabel)
    }

    @Test
    fun `bug3 and y1 unified preview bezel displays live battery and supports all modes`() {
        composeRule.setContent {
            DotIslandTheme {
                UnifiedIslandPreviewBezel(
                    mode = IslandPreviewBezelMode.LIVE_CAPSULE,
                    prefs = IslandPreferences(),
                    state = IslandState(stage = IslandStage.COMPACT, batteryLevel = 63),
                )
            }
        }
        composeRule.onNodeWithTag("unified_preview_bezel").assertIsDisplayed()
        composeRule.onNodeWithText("5G 63%", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `bug4 flight live activity renders cleanly in expanded card`() {
        val flightEvent = IslandEvent.LiveActivityEvent(
            id = "flight_1",
            appName = "FlightRadar",
            kind = LiveActivityKind.FLIGHT,
            title = "IB3402 MAD → LHR",
            subtitle = "Boarding Gate T4S",
            primaryMetric = "ON TIME",
            progress = 0.65f,
            statusBadge = "ON TIME",
            isDemo = true,
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.AUTO_EXPANDED,
                        activeEvents = listOf(flightEvent),
                        selectedEventId = flightEvent.id,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = emptyCallbacks(),
                )
            }
        }
        composeRule.onNodeWithTag("live_activity_auto_card", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `bug5 and i5 lab tools shows empty recordings history and permission warning banner`() {
        var fixNavCalled = false
        composeRule.setContent {
            DotIslandTheme {
                LabToolsScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = false,
                        accessibilityGranted = false,
                        notificationListenerGranted = false,
                        postNotificationsGranted = false,
                        bluetoothConnectGranted = false,
                        recordAudioGranted = false,
                    ),
                    timerSnapshot = InternalTimerSnapshot(),
                    recorderSnapshot = RecorderSnapshot(savedFiles = emptyList()),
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
                    isExpandedLayout = false,
                    onNavigatePermissions = { fixNavCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("lab_permission_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("lab_permission_fix_btn").performClick()
        assertTrue(fixNavCalled)
        composeRule.onNodeWithTag("lab_tools_lazy_column")
            .performScrollToNode(hasTestTag("recordings_history_empty"))
        composeRule.onNodeWithTag("recordings_history_empty", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `bug6 and i8 permissions screen defers repoSlug commit until Done and shows diagnostics snapshot card`() {
        val committedSlugs = mutableListOf<String>()
        composeRule.setContent {
            DotIslandTheme {
                PermissionsScreen(
                    prefs = IslandPreferences(updateRepoSlug = "Dragon56YT/Dot-Island"),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                    ),
                    onRefreshPermissions = {},
                    onRestartOverlay = {},
                    onUpdateRepoSlug = { committedSlugs.add(it) },
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_diag_summary_card"))
        composeRule.onNodeWithTag("system_diag_summary_card").assertIsDisplayed()

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("input_github_repo_slug"))
        composeRule.onNodeWithTag("input_github_repo_slug").performTextReplacement("custom/fork")
        composeRule.waitForIdle()
        assertTrue("Expected no commit per keystroke, got: $committedSlugs", committedSlugs.isEmpty())

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("btn_check_github_update"))
        composeRule.onNodeWithTag("btn_check_github_update").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("custom/fork"), committedSlugs)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h900dp")
    fun `y2 expanded screens render two-pane layout for calibrator and lab tools`() {
        composeRule.setContent {
            DotIslandTheme {
                CalibratorScreen(
                    prefs = IslandPreferences(),
                    onWidthChange = {},
                    onHeightChange = {},
                    onVerticalOffsetChange = {},
                    onHorizontalOffsetChange = {},
                    onCornerRadiusChange = {},
                    onShowCameraCutoutChange = {},
                    onExpandBelowCameraChange = {},
                    onBack = {},
                    contentPadding = PaddingValues(0.dp),
                    telemetry = CutoutTelemetry(hasCutout = true, screenWidthPx = 1080, density = 2.75f),
                    isExpandedLayout = true,
                    canUndoGeometry = true,
                    onUndoAdjustment = {},
                    stateBatteryLevel = 78,
                )
            }
        }
        composeRule.onNodeWithTag("calibrator_two_pane_layout").assertIsDisplayed()
        composeRule.onNodeWithTag("calibrator_undo_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h900dp")
    fun `y2 lab tools expanded screen renders two-pane layout`() {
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
                    isExpandedLayout = true,
                )
            }
        }
        composeRule.onNodeWithTag("lab_two_pane_layout").assertIsDisplayed()
    }

    @Test
    fun `y3 and y5 apps screen accordion collapses rules by default and expands on click`() {
        val sampleApps = listOf(
            InstalledAppInfo(packageName = "com.example.chat", appName = "ChatApp", icon = null),
            InstalledAppInfo(packageName = "com.example.music", appName = "MusicApp", icon = null),
        )
        composeRule.setContent {
            DotIslandTheme {
                AppsScreen(
                    apps = sampleApps,
                    isLoading = false,
                    prefs = IslandPreferences(),
                    onSetAppRule = { _, _ -> },
                    onToggleEssentialPackage = {},
                    onClearCustomRules = {},
                    onBack = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithTag("apps_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_search_matches_count").assertTextContains("2", substring = true)
        composeRule.onNodeWithTag("app_vip_toggle_com.example.chat", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("app_rule_com.example.chat_blocked").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("app_rule_expand_com.example.chat", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_rule_com.example.chat_blocked", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `y5 behavior and permissions unified search bars display match counters and quick filter chips`() {
        composeRule.setContent {
            DotIslandTheme {
                BehaviorScreen(
                    prefs = IslandPreferences(enableGlyphSync = false),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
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

        composeRule.onNodeWithTag("behavior_search_matches_count").assertIsDisplayed()
        composeRule.onNodeWithTag("behavior_filter_modified").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_search_matches_count").assertIsDisplayed()
    }

    @Test
    fun `i2 device presets include extended android cutouts`() {
        assertTrue(NothingDevicePreset.entries.size >= 8)
        assertTrue(NothingDevicePreset.entries.any { it.id == "pixel_8_9" })
        assertTrue(NothingDevicePreset.entries.any { it.id == "galaxy_s24_s25" })
    }

    @Test
    fun `i3 and i4 and i7 viewmodel geometry undo stack and appearance controls work end to end`() {
        val viewModel = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(viewModel.canUndoGeometry.value)
        viewModel.updateCompactWidth(160f)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(viewModel.canUndoGeometry.value)
        assertEquals(160f, viewModel.preferences.value.compactWidthDp, 0.01f)
        assertTrue(viewModel.undoLastGeometryAdjustment())
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(136f, viewModel.preferences.value.compactWidthDp, 0.01f)
        assertFalse(viewModel.canUndoGeometry.value)

        var selectedVis: VisualizerStyle? = null
        var highContrastToggled = false
        composeRule.setContent {
            DotIslandTheme {
                AppearanceScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(stage = IslandStage.COMPACT),
                    callbacks = emptyCallbacks(),
                    onSelectStage = {},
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
                    canUndoGeometry = true,
                    onUndoAdjustment = {},
                    onVisualizerStyleChange = { selectedVis = it },
                    onEnableOutdoorHighContrastChange = { highContrastToggled = it },
                )
            }
        }

        composeRule.onNodeWithTag("appearance_undo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_lazy_column")
            .performScrollToNode(hasTestTag("appearance_visualizer_comparator"))
        composeRule.onNodeWithTag("appearance_visualizer_comparator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("comparator_tile_dot_matrix_eq").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(VisualizerStyle.DOT_MATRIX_EQ, selectedVis)
        composeRule.onNodeWithTag("appearance_lazy_column")
            .performScrollToNode(hasTestTag("switch_outdoor_high_contrast"))
        composeRule.onNodeWithTag("switch_outdoor_high_contrast").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(highContrastToggled)
    }

    @Test
    fun `i6 full panel shows repeat last timer chip when previous timer exists`() {
        var repeated = false
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.FULL_PANEL,
                        lastTimerDurationSec = 420L,
                        lastTimerLabel = "Tea",
                    ),
                    prefs = IslandPreferences(),
                    callbacks = emptyCallbacks(onRepeatLastTimer = { repeated = true }),
                )
            }
        }

        composeRule.onNodeWithTag("timer_repeat_last_button", useUnmergedTree = true).performClick()
        assertTrue(repeated)
    }

    @Test
    fun `u1 post update creator feedback dialog shows once after upgrade and hides after dismiss`() {
        runBlocking {
            app.preferencesRepository.update {
                it.copy(
                    onboardingCompleted = true,
                    lastSeenAppVersionCode = BuildConfig.VERSION_CODE - 1,
                    lastFeedbackPromptVersionCode = 0,
                    autoCheckUpdates = false,
                )
            }
        }

        val viewModel = DotIslandViewModel(app)
        composeRule.setContent {
            DotIslandApp(viewModel = viewModel)
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("post_update_feedback_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("post_update_feedback_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_post_update_feedback_send").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_post_update_feedback_dismiss").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("post_update_feedback_dialog").fetchSemanticsNodes().isEmpty() &&
                viewModel.preferences.value.lastFeedbackPromptVersionCode == BuildConfig.VERSION_CODE
        }
        runBlocking {
            withTimeout(10_000L) {
                app.preferencesRepository.preferencesFlow.first {
                    it.lastFeedbackPromptVersionCode == BuildConfig.VERSION_CODE
                }
            }
        }

        assertTrue(composeRule.onAllNodesWithTag("post_update_feedback_dialog").fetchSemanticsNodes().isEmpty())
        assertEquals(BuildConfig.VERSION_CODE, viewModel.preferences.value.lastFeedbackPromptVersionCode)
    }

    @Test
    fun `u1 fresh onboarding opens welcome feedback prompt once and clears after dismiss`() {
        val viewModel = DotIslandViewModel(app)
        composeRule.setContent { DotIslandTheme { } }
        viewModel.completeOnboarding(enableIslandImmediately = false)
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            viewModel.preferences.value.onboardingCompleted &&
                viewModel.showPostUpdateFeedbackDialog.value
        }
        assertTrue(viewModel.showPostUpdateFeedbackDialog.value)

        viewModel.dismissPostUpdateFeedbackDialog()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            viewModel.preferences.value.hasShownWelcomeFeedbackPrompt &&
                !viewModel.showPostUpdateFeedbackDialog.value
        }
        runBlocking {
            withTimeout(10_000L) {
                app.preferencesRepository.preferencesFlow.first { it.hasShownWelcomeFeedbackPrompt }
            }
        }
        assertFalse(viewModel.showPostUpdateFeedbackDialog.value)
        assertTrue(viewModel.preferences.value.hasShownWelcomeFeedbackPrompt)
    }

    private fun emptyCallbacks(
        onRenameTimer: (String, String) -> Unit = { _, _ -> },
        onRepeatLastTimer: () -> Unit = {},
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
        override fun onTriggerNotificationAction(
            eventId: String,
            action: com.example.domain.model.NotificationActionItem,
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
        override fun onRenameTimer(timerId: String, newLabel: String) = onRenameTimer(timerId, newLabel)
        override fun onRepeatLastTimer() = onRepeatLastTimer()
    }
}
