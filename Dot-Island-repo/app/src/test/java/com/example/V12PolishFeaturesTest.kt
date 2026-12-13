package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.DiagnosticsFormatter
import com.example.core.system.PermissionStatusSnapshot
import com.example.data.prefs.AppearanceQuickBundle
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.ClipVaultItem
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.DotIslandApp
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
class V12PolishFeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        runBlocking {
            app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
            PreferencesRepository(app).update { IslandPreferences(islandEnabled = false) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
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
    fun `all six community languages localize strings cleanly and parse from code`() {
        assertEquals(6, AppLanguage.entries.size)
        assertEquals(AppLanguage.PORTUGUESE_BR, AppLanguage.fromCode("pt-br"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("FR"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromCode("de"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.fromCode("it"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))

        AppLanguage.entries.forEach { lang ->
            val strings = AppStringsCatalog.forLanguage(lang)
            assertEquals(lang, strings.language)
            assertTrue(strings.nav.home.isNotBlank())
            assertTrue(strings.home.resumeCapsuleBtn.isNotBlank())
            assertTrue(strings.appearance.quickBundlesTitle.isNotBlank())
            assertTrue(strings.behavior.searchPlaceholder.isNotBlank())
            assertTrue(strings.system.wizardTitle.isNotBlank())
            assertTrue(strings.system.diagnosticsTitle.isNotBlank())
            assertTrue(strings.system.contactCommunityTitle.isNotBlank())
            assertTrue(strings.system.openRepoBtn.isNotBlank())
            assertTrue(strings.system.reportBugBtn.isNotBlank())
            assertTrue(strings.system.suggestFeatureBtn.isNotBlank())
            assertTrue(strings.island.pause15mBtn.isNotBlank())
            assertTrue(strings.island.undoBtnLabel.isNotBlank())
            assertTrue(strings.system.searchEmptyState("xyz").contains("xyz"))
            assertTrue(strings.appearance.bundleAppliedFeedback("AMOLED").contains("AMOLED"))
            assertTrue(strings.island.pauseActiveBadge(15).contains("15"))
        }
    }

    @Test
    fun `appearance quick bundles update preferences accurately and localize`() {
        val base = IslandPreferences()
        val amoled = base.withQuickBundle(AppearanceQuickBundle.AMOLED_MINIMAL)
        assertTrue(amoled.enableAodMinimalMode)
        assertEquals(1.0f, amoled.transparencyAlpha, 0.001f)

        val glass = base.withQuickBundle(AppearanceQuickBundle.NOTHING_GLASS)
        assertTrue(glass.enableLiquidMetaball)
        assertTrue(glass.enableAlbumArtTinting)

        val pro = base.withQuickBundle(AppearanceQuickBundle.COMPACT_PRO)
        assertTrue(pro.enableSplitPill)

        AppLanguage.entries.forEach { lang ->
            AppearanceQuickBundle.entries.forEach { bundle ->
                assertTrue(bundle.title(lang).isNotBlank())
                assertTrue(bundle.description(lang).isNotBlank())
            }
        }
    }

    @Test
    fun `diagnostics formatter produces complete support markdown report`() {
        val report = DiagnosticsFormatter.format(
            context = app,
            prefs = IslandPreferences(enableCallsModule = true, updateRepoSlug = "Dragon56YT/Dot-Island"),
            permissions = PermissionStatusSnapshot(
                overlayGranted = true,
                accessibilityGranted = true,
                notificationListenerGranted = true,
                postNotificationsGranted = true,
                bluetoothConnectGranted = true,
                recordAudioGranted = false,
                dndPolicyGranted = false,
            ),
            cutoutTelemetry = CutoutTelemetry(
                hasCutout = true,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                density = 2.75f,
                cutoutLeftPx = 500,
                cutoutTopPx = 28,
                cutoutWidthPx = 80,
                cutoutHeightPx = 80,
                safeTopInsetPx = 110,
            ),
            hostStatus = OverlayHostStatus.ACTIVE_ACCESSIBILITY,
            hostError = null,
            activeEventsCount = 2,
            glyphHardwareSupported = false,
        )

        assertTrue(report.contains("### Dot Island Support Diagnostics"))
        assertTrue(report.contains("DisplayCutout"))
        assertTrue(report.contains("Signing Cert SHA-256"))
        assertTrue(report.contains("Active Modules"))
        assertTrue(report.contains("Dragon56YT/Dot-Island"))
        assertTrue(report.contains("a11y=true"))
    }

    @Test
    fun `event manager temporary pause suppresses auto expand and resumes cleanly`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            repo.update { it.copy(autoExpandOnEvent = true) }
            val manager = IslandEventManager(app, repo)
            try {
                withTimeout(5_000L) {
                    manager.preferences.first { it.autoExpandOnEvent }
                }

                manager.pauseCapsuleTemporarily(15)
                assertTrue(manager.state.value.isCapsulePaused)
                assertTrue(manager.state.value.capsulePausedUntilMs > System.currentTimeMillis())

                manager.upsertEvent(
                    IslandEvent.NotificationEvent(
                        id = "paused_notif_1",
                        packageName = "com.example.msg",
                        appName = "Chat",
                        sender = "Alex",
                        message = "Ping",
                        timestampMs = System.currentTimeMillis(),
                        isDemo = false,
                    ),
                )
                assertEquals(IslandStage.COMPACT, manager.state.value.stage)

                manager.resumeCapsulePause()
                assertFalse(manager.state.value.isCapsulePaused)
                assertEquals(0L, manager.state.value.capsulePausedUntilMs)
            } finally {
                manager.release()
            }
        }
    }

    @Test
    fun `event manager clip vault scheduled clear supports undo restore`() {
        val manager = IslandEventManager(app, PreferencesRepository(app))
        try {
            manager.recordClipVaultItem(
                text = "482910",
                sourceLabel = "Messages",
                isOtp = true,
                isQuickNote = false,
            )
            manager.recordClipVaultItem(
                text = "Pick up milk",
                sourceLabel = "Notes",
                isOtp = false,
                isQuickNote = true,
            )
            assertEquals(2, manager.state.value.clipVault.size)

            manager.scheduleClearClipVault(4_000L)
            assertTrue(manager.state.value.clipVault.isEmpty())
            assertEquals(2, manager.state.value.pendingClipVaultUndo.size)

            manager.undoClearClipVault()
            assertEquals(2, manager.state.value.clipVault.size)
            assertTrue(manager.state.value.pendingClipVaultUndo.isEmpty())
        } finally {
            manager.release()
        }
    }

    @Test
    fun `compact capsule displays bluetooth battery ring when battery percent present`() {
        val btEvent = IslandEvent.BluetoothEvent(
            id = "bt_ring_test",
            deviceName = "Nothing Ear (a)",
            deviceKind = BluetoothDeviceKind.EARBUDS,
            isConnected = true,
            batteryPercent = 85,
            isDemo = true,
        )
        val state = IslandState(
            stage = IslandStage.COMPACT,
            activeEvents = listOf(btEvent),
            selectedEventId = btEvent.id,
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = state,
                    prefs = IslandPreferences(showBluetoothAudioBattery = true),
                    callbacks = emptyCallbacks(),
                )
            }
        }

        composeRule.onNodeWithTag("bt_battery_ring", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `full panel displays quick pause bar, alerts filter chips, and clip vault undo bar`() {
        var pausedMinutes: Int? = null
        var undoClipClicked = false
        val otpEntry = IslandEvent.NotificationEvent(
            id = "rec_otp",
            packageName = "com.bank.app",
            appName = "Bank",
            sender = "Security Code",
            message = "Code: 913244",
            detectedOtpCode = "913244",
            timestampMs = System.currentTimeMillis(),
        )
        val vipEntry = IslandEvent.NotificationEvent(
            id = "rec_vip",
            packageName = "com.chat.app",
            appName = "Messages",
            sender = "Mom",
            message = "Call me",
            isEssential = true,
            timestampMs = System.currentTimeMillis() - 1_000L,
        )
        val activeClipItem = ClipVaultItem(
            id = "clip_active_1",
            text = "482910",
            sourceLabel = "Bank",
            timestampMs = System.currentTimeMillis(),
            isOtp = true,
        )
        val pendingItem = ClipVaultItem(
            id = "clip_undo_1",
            text = "913244",
            sourceLabel = "Bank",
            timestampMs = System.currentTimeMillis(),
            isOtp = true,
        )

        val state = IslandState(
            stage = IslandStage.FULL_PANEL,
            recentNotifications = listOf(otpEntry, vipEntry),
            clipVault = listOf(activeClipItem),
            pendingClipVaultUndo = listOf(pendingItem),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = state,
                    prefs = IslandPreferences(enableClipVault = true),
                    callbacks = emptyCallbacks(
                        onPauseCapsule = { pausedMinutes = it },
                        onUndoClearClipVault = { undoClipClicked = true },
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("full_panel_pause_bar", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("panel_pause_15m_button", useUnmergedTree = true).performClick()
        assertEquals(15, pausedMinutes)

        composeRule.onNodeWithTag("full_panel_alerts_tab", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alerts_filter_otp", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Security Code", substring = true, useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("full_panel_clips_tab", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clip_vault_search_input", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("clip_filter_otp", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("clip_vault_undo_bar", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("clip_vault_undo_button", useUnmergedTree = true).performClick()
        assertTrue(undoClipClicked)
    }

    @Test
    fun `appearance screen pins sticky preview, toggles collapse, and applies quick bundle`() {
        var appliedBundle: AppearanceQuickBundle? = null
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
                    onApplyQuickBundle = { appliedBundle = it },
                )
            }
        }

        composeRule.onNodeWithTag("appearance_sticky_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_bundle_amoled_minimal").performScrollTo().performClick()
        assertEquals(AppearanceQuickBundle.AMOLED_MINIMAL, appliedBundle)

        composeRule.onNodeWithTag("toggle_sticky_preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_sticky_preview").assertDoesNotExist()
    }

    @Test
    fun `behavior screen live search filters across tabs and shows empty state`() {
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

        composeRule.onNodeWithTag("behavior_search_input").performTextInput("Glyph")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_search_empty").assertDoesNotExist()

        composeRule.onNodeWithTag("behavior_search_input").performTextReplacement("zzz_no_match_999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_search_empty").assertIsDisplayed()
    }

    @Test
    fun `permissions screen renders wizard, six language options, search, and diagnostics`() {
        var diagnosticsCopied = false
        composeRule.setContent {
            var prefs by remember { mutableStateOf(IslandPreferences(appLanguage = AppLanguage.ENGLISH)) }
            DotIslandTheme(language = prefs.appLanguage) {
                PermissionsScreen(
                    prefs = prefs,
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = false,
                        accessibilityGranted = false,
                        notificationListenerGranted = false,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = false,
                    ),
                    onLanguageChange = { prefs = prefs.copy(appLanguage = it) },
                    onRefreshPermissions = {},
                    onRestartOverlay = {},
                    contentPadding = PaddingValues(0.dp),
                    onBuildDiagnosticsReport = { "### Dot Island Support Diagnostics\n- OK" },
                    onDiagnosticsCopied = { diagnosticsCopied = true },
                )
            }
        }

        composeRule.onNodeWithTag("permission_wizard_card").assertIsDisplayed()
        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_lang_pt_br"))
        composeRule.onNodeWithTag("system_lang_pt_br").performClick()
        composeRule.waitForIdle()
        assertNotNull(AppStringsCatalog.forLanguage(AppLanguage.PORTUGUESE_BR))

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_lang_fr"))
        composeRule.onNodeWithTag("system_lang_fr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_lang_de"))
        composeRule.onNodeWithTag("system_lang_de").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_lang_it"))
        composeRule.onNodeWithTag("system_lang_it").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("copy_diagnostics_button"))
        composeRule.onNodeWithTag("copy_diagnostics_button").performClick()
        assertTrue(diagnosticsCopied)

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("community_contact_card"))
        composeRule.onNodeWithTag("open_github_repo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_github_bug_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_github_issues_button").assertIsDisplayed()

        composeRule.onNodeWithTag("system_lazy_list").performScrollToNode(hasTestTag("system_search_input"))
        composeRule.onNodeWithTag("system_search_input").performTextInput("zzz_unmatched_query")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("system_search_empty").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w860dp-h900dp")
    fun `adaptive layout shows navigation rail on tablet width`() {
        runBlocking {
            PreferencesRepository(app).update { it.copy(onboardingCompleted = true) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.onboardingCompleted }
            }
        }
        val viewModel = DotIslandViewModel(app)
        composeRule.setContent {
            DotIslandApp(viewModel = viewModel)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adaptive_navigation_rail").assertIsDisplayed()
    }

    private fun emptyCallbacks(
        onPauseCapsule: (Int) -> Unit = {},
        onUndoClearClipVault: () -> Unit = {},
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
        override fun onPauseCapsule(minutes: Int) = onPauseCapsule(minutes)
        override fun onUndoClearClipVault() = onUndoClearClipVault()
    }
}
