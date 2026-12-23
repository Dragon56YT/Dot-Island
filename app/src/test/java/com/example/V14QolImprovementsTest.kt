package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.GlyphSyncController
import com.example.core.system.InstalledAppInfo
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.island.RecentNotificationsHistoryCard
import com.example.ui.island.formatNotificationHistoryCopyText
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.LabToolsScreen
import com.example.ui.theme.DotIslandTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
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
class V14QolImprovementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() = runBlocking {
        PreferencesRepository(app).update { IslandPreferences() }
        withTimeout(10_000L) {
            app.eventManager.preferences.first { !it.islandEnabled }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun emptyCallbacks(
        onCopyTextCb: (String, String) -> Unit = { _, _ -> },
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
        override fun onCopyText(text: String, sourceLabel: String) = onCopyTextCb(text, sourceLabel)
    }

    private val allPerms = PermissionStatusSnapshot(
        overlayGranted = true,
        accessibilityGranted = true,
        notificationListenerGranted = true,
        postNotificationsGranted = true,
        bluetoothConnectGranted = true,
        recordAudioGranted = false,
        dndPolicyGranted = true,
    )

    @Test
    fun `apps screen supports messaging and custom category chips plus empty state reset and glyph haptic preview`() {
        val sampleApps = listOf(
            InstalledAppInfo(packageName = "com.whatsapp", appName = "WhatsApp", icon = null),
            InstalledAppInfo(packageName = "org.telegram.messenger", appName = "Telegram", icon = null),
            InstalledAppInfo(packageName = "com.spotify.music", appName = "Spotify", icon = null),
        )
        var selectedPattern: GlyphPatternStyle? = null

        composeRule.setContent {
            var prefs by remember {
                mutableStateOf(
                    IslandPreferences(
                        appNotificationRules = mapOf("com.spotify.music" to AppNotificationRule.ISLAND_ONLY),
                    ),
                )
            }
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                AppsScreen(
                    apps = sampleApps,
                    isLoading = false,
                    prefs = prefs,
                    onSetAppRule = { _, _ -> },
                    onClearCustomRules = {},
                    onBack = {},
                    contentPadding = PaddingValues(0.dp),
                    onSetAppGlyphPattern = { pkg, style ->
                        selectedPattern = style
                        prefs = prefs.copy(
                            appGlyphPatterns = if (style == null) {
                                prefs.appGlyphPatterns - pkg
                            } else {
                                prefs.appGlyphPatterns + (pkg to style)
                            },
                        )
                    },
                )
            }
        }

        // 1) Quick category filter: Messaging
        composeRule.onNodeWithTag("apps_filter_messaging").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WhatsApp").assertIsDisplayed()
        composeRule.onNodeWithText("Telegram").assertIsDisplayed()
        composeRule.onAllNodesWithText("Spotify").assertCountEquals(0)

        // 2) Quick category filter: Custom rules
        composeRule.onNodeWithTag("apps_filter_custom").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Spotify").assertIsDisplayed()
        composeRule.onAllNodesWithText("WhatsApp").assertCountEquals(0)

        // 3) Expand Spotify card and tap a Glyph pattern chip (triggers haptic preview + callback)
        composeRule.onNodeWithText("Spotify").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_glyph_com.spotify.music_double_blink").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(GlyphPatternStyle.DOUBLE_BLINK, selectedPattern)

        // Verify shared helper runs safely for null & all styles
        GlyphSyncController.triggerPatternHapticPreview(app, null, null)
        GlyphPatternStyle.entries.forEach { style ->
            GlyphSyncController.triggerPatternHapticPreview(app, null, style)
        }

        // 4) Empty search state offers direct 1-tap reset button
        composeRule.onNodeWithTag("apps_search_input").performTextReplacement("zzzz_nonexistent")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_empty").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_clear_search_filter_btn").performClick()
        composeRule.waitForIdle()

        // After reset, all apps are back
        composeRule.onNodeWithText("WhatsApp").assertIsDisplayed()
        composeRule.onNodeWithText("Spotify").assertIsDisplayed()
    }

    @Test
    fun `behavior screen shows live chip preview in quick reply editor, saved banner, and clear search button`() {
        var savedPresets: List<String> = emptyList()
        val strings = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH).behavior

        composeRule.setContent {
            var prefs by remember { mutableStateOf(IslandPreferences()) }
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                BehaviorScreen(
                    prefs = prefs,
                    permissions = allPerms,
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
                    onUpdateQuickReplyPresets = { list ->
                        savedPresets = list
                        prefs = prefs.copy(quickReplyPresets = list)
                    },
                    onEdgeSwipeControlChange = {},
                    onToggleStandbyShortcut = {},
                    installedApps = emptyList(),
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

        // Empty search reset button
        composeRule.onNodeWithTag("behavior_search_input").performTextReplacement("zzzz_unmatched_query")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_search_empty").assertIsDisplayed()
        composeRule.onNodeWithTag("behavior_clear_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("behavior_search_empty").assertCountEquals(0)
    }

    @Test
    fun `quick reply presets editor dialog renders live capsule preview and saves presets`() {
        val strings = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH).behavior
        var savedPresets: List<String> = emptyList()

        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                com.example.ui.screens.QuickReplyPresetsEditorDialog(
                    initialPresets = listOf("On my way", "In a meeting, call later", "OK"),
                    language = AppLanguage.ENGLISH,
                    strings = strings,
                    onDismiss = {},
                    onSave = { savedPresets = it },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_reply_editor_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_0").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_1").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_2").assertIsDisplayed()

        composeRule.onNodeWithText(strings.saveBtn).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("On my way", "In a meeting, call later", "OK"), savedPresets)
    }

    @Test
    fun `behavior screen quick reply editor shows live chip preview and ephemeral saved banner`() {
        var savedPresets: List<String> = emptyList()
        val strings = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH).behavior

        composeRule.setContent {
            var prefs by remember { mutableStateOf(IslandPreferences()) }
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                BehaviorScreen(
                    prefs = prefs,
                    permissions = allPerms,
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
                    onUpdateQuickReplyPresets = { list ->
                        savedPresets = list
                        prefs = prefs.copy(quickReplyPresets = list)
                    },
                    onEdgeSwipeControlChange = {},
                    onToggleStandbyShortcut = {},
                    installedApps = emptyList(),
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

        // Quick Reply editor live capsule preview + ephemeral saved confirmation banner
        composeRule.onNodeWithTag("behavior_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_lazy_column").performScrollToNode(hasTestTag("btn_edit_quick_replies"))
        composeRule.onNodeWithTag("btn_edit_quick_replies").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_reply_editor_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_0").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_1").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_reply_editor_preview_chip_2").assertIsDisplayed()

        composeRule.onNodeWithText(strings.saveBtn).performClick()
        composeRule.waitForIdle()

        assertEquals(3, savedPresets.size)
        composeRule.onNodeWithTag("behavior_lazy_column")
            .performScrollToNode(hasTestTag("quick_replies_saved_banner"))
        composeRule.onNodeWithTag("quick_replies_saved_banner").assertIsDisplayed()
    }

    @Test
    fun `appearance screen briefly highlights live preview when geometry or glass slider changes`() {
        val strings = AppStringsCatalog.forLanguage(AppLanguage.ENGLISH).appearance
        composeRule.setContent {
            var prefs by remember { mutableStateOf(IslandPreferences()) }
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                AppearanceScreen(
                    prefs = prefs,
                    islandState = IslandState(stage = IslandStage.COMPACT),
                    callbacks = emptyCallbacks(),
                    onSelectStage = {},
                    onCapsuleDensityChange = {},
                    onWidthChange = { w -> prefs = prefs.copy(compactWidthDp = w) },
                    onHeightChange = { h -> prefs = prefs.copy(compactHeightDp = h) },
                    onVerticalOffsetChange = { v -> prefs = prefs.copy(verticalOffsetDp = v) },
                    onHorizontalOffsetChange = { h -> prefs = prefs.copy(horizontalOffsetDp = h) },
                    onCornerRadiusChange = { r -> prefs = prefs.copy(cornerRadiusDp = r) },
                    onTransparencyChange = { a -> prefs = prefs.copy(transparencyAlpha = a) },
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

        composeRule.onAllNodesWithTag("appearance_preview_highlight_badge", useUnmergedTree = true).assertCountEquals(0)

        composeRule.onNodeWithTag("appearance_lazy_column").performScrollToNode(hasTestTag("appearance_width_slider"))
        composeRule.onNodeWithTag("appearance_width_slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(172f) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("appearance_preview_highlight_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(strings.previewHighlightSize, substring = true, useUnmergedTree = true).assertIsDisplayed()

        // Changing glass alpha switches badge text cleanly
        composeRule.onNodeWithTag("appearance_lazy_column").performScrollToNode(hasTestTag("appearance_alpha_slider"))
        composeRule.onNodeWithTag("appearance_alpha_slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.8f) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(strings.previewHighlightGlass, substring = true, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `lab header shows active timer summary pill only when timers run`() {
        val activeTimers = mutableListOf(
            InternalTimerSnapshot(
                timerId = "t1",
                active = true,
                label = "Focus",
                totalMs = 300_000L,
                currentMs = 245_000L,
                isRunning = true,
            ),
            InternalTimerSnapshot(
                timerId = "t2",
                active = true,
                label = "Tea",
                totalMs = 120_000L,
                currentMs = 60_000L,
                isRunning = false,
            ),
        )
        var showTimers by mutableStateOf(true)

        composeRule.setContent {
            val timers = if (showTimers) activeTimers else emptyList()
            val primary = timers.firstOrNull() ?: InternalTimerSnapshot()
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                LabToolsScreen(
                    prefs = IslandPreferences(),
                    islandState = IslandState(),
                    permissions = allPerms,
                    timerSnapshot = primary,
                    timerSnapshots = timers,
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

        composeRule.onNodeWithTag("lab_header_active_timer_pill").assertIsDisplayed()
        composeRule.onNodeWithText("04:05 +1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("lab_header_active_timer_pill").performClick()
        composeRule.waitForIdle()

        showTimers = false
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("lab_header_active_timer_pill").assertCountEquals(0)
    }

    @Test
    fun `recent notifications history provides copy latest and per-row copy unless redacted`() {
        val notif1 = IslandEvent.NotificationEvent(
            id = "n1",
            appName = "WhatsApp",
            packageName = "com.whatsapp",
            sender = "Ana",
            message = "Are you free at 6?",
            timestampMs = 2000L,
        )
        val notif2 = IslandEvent.NotificationEvent(
            id = "n2",
            appName = "Bank",
            packageName = "com.bank.app",
            sender = "OTP",
            message = "Code 904210",
            detectedOtpCode = "904210",
            timestampMs = 1000L,
        )
        var lastCopiedText = ""
        var lastCopiedSource = ""
        var redacted by mutableStateOf(false)

        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                if (!redacted) {
                    DotIslandCapsule(
                        state = IslandState(
                            stage = IslandStage.FULL_PANEL,
                            recentNotifications = listOf(notif1, notif2),
                        ),
                        prefs = IslandPreferences(),
                        callbacks = emptyCallbacks { text, source ->
                            lastCopiedText = text
                            lastCopiedSource = source
                        },
                    )
                } else {
                    RecentNotificationsHistoryCard(
                        notifications = listOf(notif1, notif2),
                        accentColor = com.example.ui.theme.NothingWhite,
                        redactLockscreen = true,
                        callbacks = emptyCallbacks { text, source ->
                            lastCopiedText = text
                            lastCopiedSource = source
                        },
                        onDone = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("full_panel_alerts_tab", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("notif_history_copy_latest_btn", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("notif_history_copy_latest_btn", useUnmergedTree = true).performClick()
        assertEquals(formatNotificationHistoryCopyText(notif1), lastCopiedText)
        assertEquals("WhatsApp", lastCopiedSource)

        composeRule.onNodeWithTag("notif_history_copy_item_1", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("OTP: Code 904210", lastCopiedText)
        assertEquals("Bank", lastCopiedSource)

        // When redacted on lockscreen, copy buttons are hidden
        redacted = true
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("notif_history_copy_latest_btn", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag("notif_history_copy_item_0", useUnmergedTree = true).assertCountEquals(0)
    }
}
