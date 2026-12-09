package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InstalledAppInfo
import com.example.core.system.OtaDownloadState
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.overlay.IslandActionDispatcher
import com.example.ui.components.LiveIslandPhoneBezelPreview
import com.example.ui.island.StandbyTelemetryCard
import com.example.ui.screens.BehaviorScreen
import com.example.ui.screens.OtaUpdatePromptDialog
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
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
class V10PolishAndOtaTest {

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
                app.eventManager.preferences.first { !it.islandEnabled }
            }
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        ShadowSettings.setCanDrawOverlays(false)
        runBlocking {
            app.timerEngine.stopAndClear()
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

    private fun waitForMainCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(25, TimeUnit.MILLISECONDS)
            Thread.sleep(15)
        }
        assertTrue("Timed out waiting for ViewModel state condition", predicate())
    }

    @Test
    fun `previewStage is strictly isolated from real overlay eventManager stage`() {
        val vm = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(IslandStage.COMPACT, vm.previewStage.value)
        assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)

        IslandStage.entries.forEach { target ->
            vm.setPreviewStage(target)
            assertEquals(target, vm.previewStage.value)
            assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)
        }
    }

    @Test
    fun `standby shortcuts support slot assignment, duplicate swap, reordering, and reset`() {
        val vm = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        // Default: [camera, timer, recorder, flashlight]
        vm.setStandbyShortcutAtSlot(1, "app:com.spotify.music")
        waitForMainCondition {
            vm.preferences.value.standbyShortcuts.getOrNull(1) == "app:com.spotify.music"
        }

        // Assigning a shortcut already present in slot 3 swaps them cleanly without losing slots
        vm.setStandbyShortcutAtSlot(0, StandbyShortcutCatalog.TOOL_FLASHLIGHT)
        waitForMainCondition {
            vm.preferences.value.standbyShortcuts.firstOrNull() == StandbyShortcutCatalog.TOOL_FLASHLIGHT
        }
        val afterSwap = vm.preferences.value
        assertEquals(4, afterSwap.standbyShortcuts.size)
        assertEquals(StandbyShortcutCatalog.TOOL_CAMERA, afterSwap.standbyShortcuts[3])

        // Reorder slot 1 -> slot 2
        vm.moveStandbyShortcut(1, 2)
        waitForMainCondition {
            vm.preferences.value.standbyShortcuts.getOrNull(2) == "app:com.spotify.music"
        }
        assertEquals(4, vm.preferences.value.standbyShortcuts.size)

        // Reset restores defaults
        vm.resetStandbyShortcuts()
        waitForMainCondition {
            vm.preferences.value.standbyShortcuts == StandbyShortcutCatalog.DEFAULT_SHORTCUTS
        }
        assertEquals(StandbyShortcutCatalog.DEFAULT_SHORTCUTS, vm.preferences.value.standbyShortcuts)
    }

    @Test
    fun `dismissUpdateForLater persists version and exportConfigJson omits githubUpdateToken`() {
        val vm = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        vm.updateGithubToken("ghp_super_secret_token_123")
        waitForMainCondition {
            vm.preferences.value.githubUpdateToken == "ghp_super_secret_token_123"
        }

        val exportedJson = vm.buildExportConfigJson()
        assertFalse(exportedJson.contains("ghp_super_secret_token_123"))
        assertFalse(exportedJson.contains("githubUpdateToken"))

        vm.dismissUpdateForLater("1.1")
        waitForMainCondition {
            vm.preferences.value.dismissedUpdateVersion == "1.1"
        }
        assertEquals("1.1", vm.preferences.value.dismissedUpdateVersion)
        assertFalse(vm.showStartupOtaPrompt.value)
    }

    @Test
    fun `github update checker validates zip apk magic header and v1_0 semver precedence`() {
        assertTrue(GitHubUpdateChecker.isValidApkMagic(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertFalse(GitHubUpdateChecker.isValidApkMagic("<!DOCTYPE html>".toByteArray()))
        assertFalse(GitHubUpdateChecker.isValidApkMagic(byteArrayOf(0x50)))

        assertEquals("1.0", GitHubUpdateChecker.extractVersionToken("v1.0"))
        assertTrue(GitHubUpdateChecker.compareVersions("1.0", "0.3") > 0)
        assertTrue(GitHubUpdateChecker.compareVersions("1.0.1", "1.0") > 0)
        assertEquals(0, GitHubUpdateChecker.compareVersions("v1.0", "1.0.0"))
    }

    @Test
    fun `compose LiveIslandPhoneBezelPreview switches all 4 idle stages without crashing`() {
        val dispatcher = IslandActionDispatcher(app)
        composeRule.setContent {
            DotIslandTheme {
                var stage by remember { mutableStateOf(IslandStage.COMPACT) }
                LiveIslandPhoneBezelPreview(
                    state = IslandState(stage = IslandStage.COMPACT, activeEvents = emptyList(), isScreenInteractive = true),
                    prefs = IslandPreferences(
                        animationProfile = AnimationProfile.ULTRA,
                        enableDotMatrixEffects = true,
                        expandBelowCamera = true,
                    ),
                    callbacks = dispatcher,
                    onSelectStage = { stage = it },
                    previewStage = stage,
                )
            }
        }

        composeRule.onNodeWithTag("preview_stage_auto_expanded").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preview_stage_interactive_expanded").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("standby_audio_profile_bar", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("preview_stage_full_panel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("standby_audio_profile_bar", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("preview_stage_compact").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `compose StandbyTelemetryCard displays custom pinned app label`() {
        val customPrefs = IslandPreferences(
            standbyShortcuts = listOf(
                StandbyShortcutCatalog.TOOL_CAMERA,
                "app:com.spotify.music",
                StandbyShortcutCatalog.TOOL_RECORDER,
                StandbyShortcutCatalog.TOOL_SETTINGS,
            ),
        )
        composeRule.setContent {
            DotIslandTheme {
                StandbyTelemetryCard(
                    state = IslandState(stage = IslandStage.FULL_PANEL, batteryLevel = 84, isScreenInteractive = true),
                    prefs = customPrefs,
                    accentColor = Color.Red,
                    onExecuteShortcut = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Music", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Settings", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `compose BehaviorScreen Tab 2 allows editing pinned shortcut slot with installed app`() {
        var assignedSlot = -1
        var assignedId = ""
        val sampleApps = listOf(
            InstalledAppInfo(packageName = "com.spotify.music", appName = "Spotify", icon = null),
            InstalledAppInfo(packageName = "com.whatsapp", appName = "WhatsApp", icon = null),
        )

        composeRule.setContent {
            DotIslandTheme {
                BehaviorScreen(
                    prefs = IslandPreferences(),
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        notificationListenerGranted = true,
                        accessibilityGranted = true,
                        dndPolicyGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        writeSettingsGranted = true,
                    ),
                    isGlyphHardwareAvailable = false,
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
                    installedApps = sampleApps,
                    onSetStandbyShortcutAtSlot = { idx, id ->
                        assignedSlot = idx
                        assignedId = id
                    },
                    onMoveStandbyShortcut = { _, _ -> },
                    onResetStandbyShortcuts = {},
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

        composeRule.onNodeWithTag("behavior_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("behavior_lazy_column").performScrollToNode(hasTestTag("standby_shortcuts_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("standby_slot_1").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("shortcut_picker_search").performTextInput("Spot")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_app_com.spotify.music").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, assignedSlot)
        assertEquals("app:com.spotify.music", assignedId)
    }

    @Test
    fun `compose OtaUpdatePromptDialog handles install now and later callbacks`() {
        var installedClicked = false
        var laterClicked = false
        val update = UpdateCheckResult.UpdateAvailable(
            latestVersion = "1.1",
            releaseUrl = "https://github.com/AlejandroArbos/DotIsland/releases/tag/v1.1",
            releaseNotes = "Mejoras de estabilidad.",
            directApkUrl = "https://github.com/AlejandroArbos/DotIsland/releases/download/v1.1/DotIsland-v1.1.apk",
        )

        composeRule.setContent {
            DotIslandTheme {
                OtaUpdatePromptDialog(
                    update = update,
                    otaDownloadState = OtaDownloadState.Idle,
                    onInstallNow = { installedClicked = true },
                    onRetryInstall = {},
                    onLater = { laterClicked = true },
                    onDismissOnly = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ota_dialog_install_now").performClick()
        assertTrue(installedClicked)
        composeRule.onNodeWithTag("ota_dialog_later").performClick()
        assertTrue(laterClicked)
    }
}
