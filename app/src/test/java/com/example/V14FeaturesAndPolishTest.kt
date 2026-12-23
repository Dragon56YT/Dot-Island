package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.InstalledAppInfo
import com.example.core.system.PermissionStatusSnapshot
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.FullPanelToolCatalog
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OnboardingSetupPreset
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class V14FeaturesAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
        withTimeout(10_000L) {
            app.eventManager.preferences.first {
                !it.islandEnabled &&
                    !it.enableNetworkSpeedMonitor &&
                    !it.enableAudioRecorderModule
            }
        }
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() = runBlocking {
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.eventManager.collapseToCompact()
        PreferencesRepository(app).update { IslandPreferences() }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun testCallbacks(
        onToggleElement: (String, Boolean) -> Unit = { _, _ -> },
        onResetFullPanel: () -> Unit = {},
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
        override fun onToggleFullPanelElement(elementKey: String, visible: Boolean) =
            onToggleElement(elementKey, visible)
        override fun onResetFullPanelDefaults() = onResetFullPanel()
    }

    @androidx.compose.runtime.Composable
    private fun SampleBehaviorScreen(
        onFullPanelToggleTimerPresetSec: (Int) -> Unit = {},
        onFullPanelResetDefaults: () -> Unit = {},
    ) {
        BehaviorScreen(
            prefs = IslandPreferences(),
            permissions = PermissionStatusSnapshot(
                overlayGranted = true,
                accessibilityGranted = true,
                notificationListenerGranted = true,
                postNotificationsGranted = true,
                bluetoothConnectGranted = true,
                recordAudioGranted = false,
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
            installedApps = emptyList(),
            onEnableGlyphSyncChange = {},
            onTestGlyphPulse = {},
            onEnableNetworkSpeedMonitorChange = {},
            onMovePriorityUp = {},
            onMovePriorityDown = {},
            onOpenAppsFilter = {},
            onToggleFullPanelTimerPresetSec = onFullPanelToggleTimerPresetSec,
            onResetFullPanelDefaults = onFullPanelResetDefaults,
            contentPadding = PaddingValues(0.dp),
        )
    }

    @Test
    fun `v1_4 defaults disable niche packs and schema v7 JSON round-trips Full Panel and Glyph config`() {
        val defaults = IslandPreferences()
        assertEquals(7, org.json.JSONObject(PreferencesRepository.exportConfigJson(defaults)).getInt("schemaVersion"))
        assertFalse(defaults.enableNetworkSpeedMonitor)
        assertFalse(defaults.enableAudioRecorderModule)
        assertTrue(defaults.fullPanelShowPauseBar)
        assertTrue(defaults.fullPanelShowTimerPresets)
        assertTrue(defaults.fullPanelShowQuickTools)
        assertEquals(FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC, defaults.fullPanelTimerPresetsSec)
        assertEquals(FullPanelToolCatalog.DEFAULT_TOOLS, defaults.fullPanelQuickTools)

        val custom = defaults.copy(
            fullPanelShowHeaderCount = false,
            fullPanelShowSubTabs = false,
            fullPanelShowEventSwitcher = true,
            fullPanelShowPauseBar = false,
            fullPanelShowTimerPresets = false,
            fullPanelShowQuickTools = true,
            fullPanelTimerPresetsSec = listOf(180, 900),
            fullPanelQuickTools = listOf(
                FullPanelToolCatalog.TOOL_TORCH,
                FullPanelToolCatalog.TOOL_DND,
                FullPanelToolCatalog.TOOL_SETTINGS,
            ),
            glyphCallPattern = GlyphPatternStyle.STROBE,
            glyphCallIntensity = 0.9f,
            glyphVipPattern = GlyphPatternStyle.DOUBLE_BLINK,
            glyphVipIntensity = 0.75f,
            glyphDeliveryPattern = GlyphPatternStyle.BREATHING,
            glyphDeliveryIntensity = 0.55f,
            appGlyphPatterns = mapOf("com.whatsapp" to GlyphPatternStyle.WAVE),
        )
        val json = PreferencesRepository.exportConfigJson(custom)
        val restored = PreferencesRepository.importConfigJson(json)
        assertNotNull(restored)
        assertFalse(restored!!.fullPanelShowHeaderCount)
        assertFalse(restored.fullPanelShowSubTabs)
        assertFalse(restored.fullPanelShowPauseBar)
        assertFalse(restored.fullPanelShowTimerPresets)
        assertEquals(listOf(180, 900), restored.fullPanelTimerPresetsSec)
        assertEquals(
            listOf(
                FullPanelToolCatalog.TOOL_TORCH,
                FullPanelToolCatalog.TOOL_DND,
                FullPanelToolCatalog.TOOL_SETTINGS,
            ),
            restored.fullPanelQuickTools,
        )
        assertEquals(GlyphPatternStyle.STROBE, restored.glyphCallPattern)
        assertEquals(0.9f, restored.glyphCallIntensity, 0.01f)
        assertEquals(GlyphPatternStyle.DOUBLE_BLINK, restored.glyphVipPattern)
        assertEquals(0.75f, restored.glyphVipIntensity, 0.01f)
        assertEquals(GlyphPatternStyle.BREATHING, restored.glyphDeliveryPattern)
        assertEquals(0.55f, restored.glyphDeliveryIntensity, 0.01f)
        assertEquals(GlyphPatternStyle.WAVE, restored.appGlyphPatterns["com.whatsapp"])
    }

    @Test
    fun `full panel hides configured rows and inline editor toggles reset cleanly`() {
        val toggledKeys = mutableListOf<Pair<String, Boolean>>()
        var resetClicked = false
        val strippedPrefs = IslandPreferences(
            fullPanelShowHeaderCount = false,
            fullPanelShowSubTabs = false,
            fullPanelShowEventSwitcher = false,
            fullPanelShowPauseBar = false,
            fullPanelShowTimerPresets = false,
            fullPanelShowQuickTools = false,
        )
        val sampleState = IslandState(
            stage = IslandStage.FULL_PANEL,
            activeEvents = listOf(
                IslandEvent.TimerEvent(
                    id = "t_1",
                    label = "Coffee",
                    isStopwatch = false,
                    totalMs = 180_000L,
                    currentMs = 120_000L,
                    isRunning = true,
                ),
            ),
            selectedEventId = "t_1",
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = sampleState,
                    prefs = strippedPrefs,
                    callbacks = testCallbacks(
                        onToggleElement = { k, v -> toggledKeys += k to v },
                        onResetFullPanel = { resetClicked = true },
                    ),
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full_panel_pause_bar", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag("full_panel_timer_presets_row", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag("full_panel_quick_tools_row", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag("full_panel_event_switcher_row", useUnmergedTree = true).assertCountEquals(0)

        // Open inline editor directly inside Full Panel
        composeRule.onNodeWithTag("full_panel_customize_button", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_panel_inline_editor", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("full_panel_edit_pause_bar", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("full_panel_edit_reset", useUnmergedTree = true).performClick()

        assertTrue(toggledKeys.contains("pause_bar" to true))
        assertTrue(resetClicked)
    }

    @Test
    fun `viewmodel full panel studio controls and behavior studio UI update and reset prefs`() {
        val viewModel = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        viewModel.setFullPanelShowPauseBar(false)
        viewModel.toggleFullPanelTimerPresetSec(900)
        viewModel.toggleFullPanelQuickTool(FullPanelToolCatalog.TOOL_DND)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(viewModel.preferences.value.fullPanelShowPauseBar)
        assertTrue(900 in viewModel.preferences.value.fullPanelTimerPresetsSec)
        assertTrue(FullPanelToolCatalog.TOOL_DND in viewModel.preferences.value.fullPanelQuickTools)

        val dndIdx = viewModel.preferences.value.fullPanelQuickTools.indexOf(FullPanelToolCatalog.TOOL_DND)
        if (dndIdx > 0) {
            viewModel.moveFullPanelQuickTool(dndIdx, dndIdx - 1)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(FullPanelToolCatalog.TOOL_DND, viewModel.preferences.value.fullPanelQuickTools[dndIdx - 1])
        }

        viewModel.resetFullPanelDefaults()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(viewModel.preferences.value.fullPanelShowPauseBar)
        assertEquals(FullPanelToolCatalog.DEFAULT_TOOLS, viewModel.preferences.value.fullPanelQuickTools)

        var preset900Toggled = false
        var resetStudioClicked = false
        composeRule.setContent {
            DotIslandTheme {
                SampleBehaviorScreen(
                    onFullPanelToggleTimerPresetSec = { if (it == 900) preset900Toggled = true },
                    onFullPanelResetDefaults = { resetStudioClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("behavior_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_lazy_column").performScrollToNode(hasTestTag("full_panel_studio_card"))
        composeRule.onNodeWithTag("full_panel_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("fp_duration_chip_900").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_panel_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(preset900Toggled)
        assertTrue(resetStudioClicked)
    }

    @Test
    fun `glyph pattern resolver differentiates calls, VIP alerts, deliveries, timers and per-app overrides`() {
        val prefs = IslandPreferences(
            glyphCallPattern = GlyphPatternStyle.STROBE,
            glyphCallIntensity = 0.95f,
            glyphVipPattern = GlyphPatternStyle.DOUBLE_BLINK,
            glyphVipIntensity = 0.8f,
            glyphDeliveryPattern = GlyphPatternStyle.BREATHING,
            glyphDeliveryIntensity = 0.6f,
            appGlyphPatterns = mapOf("com.vip.custom" to GlyphPatternStyle.WAVE),
        )
        val controller = app.glyphSyncController

        val callEvent = IslandEvent.CallEvent(
            id = "c1",
            callerName = "Elena",
            subtitle = "Incoming",
            callState = CallState.RINGING,
            startedAtElapsedMs = 0L,
            appName = "Phone",
            packageName = "com.android.dialer",
        )
        assertEquals(
            GlyphPatternStyle.STROBE to 0.95f,
            controller.resolvePatternForEvent(callEvent, prefs),
        )

        val vipEvent = IslandEvent.NotificationEvent(
            id = "n1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Mom",
            message = "Arrived",
            isEssential = true,
        )
        assertEquals(
            GlyphPatternStyle.DOUBLE_BLINK to 0.8f,
            controller.resolvePatternForEvent(vipEvent, prefs),
        )

        val deliveryEvent = IslandEvent.LiveActivityEvent(
            id = "l1",
            kind = LiveActivityKind.DELIVERY,
            title = "Order",
            subtitle = "On the way",
            primaryMetric = "2 min",
            statusBadge = "2m",
            packageName = "com.ubereats",
        )
        assertEquals(
            GlyphPatternStyle.BREATHING to 0.6f,
            controller.resolvePatternForEvent(deliveryEvent, prefs),
        )

        val downloadEvent = IslandEvent.SystemExtraEvent(
            id = "d1",
            kind = SystemExtraKind.DOWNLOAD,
            title = "APK",
            subtitle = "50%",
        )
        assertEquals(
            GlyphPatternStyle.BREATHING to 0.6f,
            controller.resolvePatternForEvent(downloadEvent, prefs),
        )

        val overrideEvent = IslandEvent.NotificationEvent(
            id = "n2",
            packageName = "com.vip.custom",
            appName = "VIP",
            sender = "Ops",
            message = "Ping",
            isEssential = false,
        )
        assertEquals(
            GlyphPatternStyle.WAVE to 0.8f,
            controller.resolvePatternForEvent(overrideEvent, prefs),
        )

        // AppsScreen renders per-app Glyph override chips cleanly
        var selectedOverride: GlyphPatternStyle? = null
        composeRule.setContent {
            DotIslandTheme {
                AppsScreen(
                    prefs = prefs,
                    apps = listOf(InstalledAppInfo(packageName = "com.whatsapp", appName = "WhatsApp", icon = null)),
                    isLoading = false,
                    onBack = {},
                    onSetAppRule = { _, _ -> },
                    onSetAppGlyphPattern = { _, p -> selectedOverride = p },
                    onClearCustomRules = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeRule.onNodeWithTag("app_rule_expand_com.whatsapp").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_glyph_com.whatsapp_strobe").performClick()
        assertEquals(GlyphPatternStyle.STROBE, selectedOverride)
    }

    @Test
    fun `onboarding step 1 applies 1-tap presets cleanly`() {
        val minimal = IslandPreferences().withOnboardingPreset(OnboardingSetupPreset.MINIMAL)
        assertEquals(CapsuleDensity.MINI, minimal.capsuleDensity)
        assertEquals("pure_white", minimal.accentColorId)
        assertFalse(minimal.enableAudioRecorderModule)
        assertFalse(minimal.enableNetworkSpeedMonitor)
        assertFalse(minimal.enableMediaModule)
        assertFalse(minimal.fullPanelShowPauseBar)

        val full = IslandPreferences().withOnboardingPreset(OnboardingSetupPreset.FULL_EXPERIENCE)
        assertEquals(CapsuleDensity.STANDARD, full.capsuleDensity)
        assertTrue(full.enableAudioRecorderModule)
        assertTrue(full.enableNetworkSpeedMonitor)
        assertTrue(full.enableRealAudioVisualizer)
        assertTrue(full.enableGlyphProgressBar)

        var chosenPreset: OnboardingSetupPreset? = null
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                OnboardingScreen(
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = false,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = false,
                        dndPolicyGranted = false,
                    ),
                    selectedLanguage = AppLanguage.ENGLISH,
                    onRefreshPermissions = {},
                    onComplete = {},
                    onCompleteWithPreset = { _, preset -> chosenPreset = preset },
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_next_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_preset_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_preset_full_experience").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_finish_button").performScrollTo().performClick()
        assertEquals(OnboardingSetupPreset.FULL_EXPERIENCE, chosenPreset)
    }

    @Test
    fun `home drops duplicate quick demos and links cleanly to Lab`() {
        var labNavClicks = 0
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                HomeScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = false,
                        dndPolicyGranted = true,
                    ),
                    callbacks = testCallbacks(),
                    onToggleMaster = {},
                    onSelectStage = {},
                    onNavigatePermissions = {},
                    onNavigateCalibrator = {},
                    onNavigateLab = { labNavClicks++ },
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeRule.onAllNodesWithTag("home_quick_demo_chip").assertCountEquals(0)
        composeRule.onAllNodesWithTag("home_empty_try_demo").assertCountEquals(0)
        composeRule.onNodeWithTag("home_empty_open_lab").performScrollTo().performClick()
        assertEquals(1, labNavClicks)
    }

    @Test
    fun `permissions screen hides RECORD_AUDIO unless audio module or FFT visualizer enabled`() {
        val micTitle = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH).system.permAudioTitle
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                PermissionsScreen(
                    prefs = IslandPreferences(
                        enableAudioRecorderModule = false,
                        enableRealAudioVisualizer = false,
                    ),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = false,
                        dndPolicyGranted = true,
                    ),
                    onRefreshPermissions = {},
                    onRestartOverlay = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeRule.onAllNodesWithText(micTitle).assertCountEquals(0)
    }

    @Test
    fun `appearance screen collapses advanced aesthetic switches behind accordion`() {
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                AppearanceScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    callbacks = testCallbacks(),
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
                )
            }
        }
        composeRule.onAllNodesWithTag("switch_liquid_metaball").assertCountEquals(0)
        composeRule.onNodeWithTag("appearance_lazy_column").performScrollToNode(hasTestTag("appearance_advanced_toggle"))
        composeRule.onNodeWithTag("appearance_advanced_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_lazy_column").performScrollToNode(hasTestTag("switch_liquid_metaball"))
        composeRule.onNodeWithTag("switch_liquid_metaball").assertIsDisplayed()
    }

    @Test
    fun `behavior screen collapses advanced alerts accordion until searched`() {
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                SampleBehaviorScreen()
            }
        }
        composeRule.onAllNodesWithTag("switch_clip_vault").assertCountEquals(0)
        composeRule.onNodeWithTag("behavior_search_input").performTextReplacement("clip")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_lazy_column").performScrollToNode(hasTestTag("switch_clip_vault"))
        composeRule.onNodeWithTag("switch_clip_vault").assertIsDisplayed()
    }

    @Test
    fun `all 6 languages define complete v1_4 strings`() {
        assertEquals(10, BuildConfig.VERSION_CODE)
        assertEquals("1.4", BuildConfig.VERSION_NAME)
        AppLanguage.entries.forEach { lang ->
            val s = AppStringsCatalog.forLanguage(lang)
            assertTrue(s.home.headerSubtitle.contains("v1.4"))
            assertTrue(s.home.openLabLink.isNotBlank())
            assertTrue(s.onboarding.setupPresetCardTitle.isNotBlank())
            assertTrue(s.appearance.advancedSectionTitle.isNotBlank())
            assertTrue(s.appearance.previewHighlightSize.isNotBlank())
            assertTrue(s.appearance.previewHighlightOffset.isNotBlank())
            assertTrue(s.appearance.previewHighlightRadius.isNotBlank())
            assertTrue(s.appearance.previewHighlightGlass.isNotBlank())
            assertTrue(s.behavior.fullPanelStudioTitle.isNotBlank())
            assertTrue(s.behavior.glyphCallPatternLabel.isNotBlank())
            assertTrue(s.behavior.advancedSectionLabel.isNotBlank())
            assertTrue(s.behavior.quickRepliesSavedBanner.isNotBlank())
            assertTrue(s.behavior.editorPreviewTitle.isNotBlank())
            assertTrue(s.behavior.clearFiltersBtn.isNotBlank())
            assertTrue(s.apps.glyphPatternTitle.isNotBlank())
            assertTrue(s.apps.filterMessaging.isNotBlank())
            assertTrue(s.apps.clearFiltersBtn.isNotBlank())
            assertTrue(s.lab.activeTimerHeaderCd("04:12").contains("04:12"))
            assertTrue(s.island.fullEditorTitle.isNotBlank())
            assertTrue(s.island.notifHistoryCopyLatestBtn.isNotBlank())
            assertTrue(s.island.notifHistoryCopyCd.isNotBlank())
        }
    }
}
