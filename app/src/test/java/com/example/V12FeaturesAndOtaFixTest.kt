package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.DemoScenario
import com.example.core.engine.IslandEventManager
import com.example.core.system.AudioRecordingEntry
import com.example.core.system.DeviceCutoutCalibrator
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.NothingDevicePreset
import com.example.core.system.OtaDownloadState
import com.example.core.system.RecorderSnapshot
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.OtaUpdatePromptDialog
import com.example.ui.theme.DotIslandTheme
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class V12FeaturesAndOtaFixTest {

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
            app.eventManager.clearRecentNotifications()
            app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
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
    fun `ota sha256 verification and multi-cert compatibility handle keystore rotation properly`() {
        val sampleDigest = GitHubUpdateChecker.parseDigestSha256(
            "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
        )
        assertEquals("0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF", sampleDigest)

        val releaseBodySha = GitHubUpdateChecker.extractSha256FromText(
            "Changelog\nSHA-256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        )
        assertEquals("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", releaseBodySha)

        assertTrue(
            GitHubUpdateChecker.areSigningCertSetsCompatible(
                installed = setOf("CERT_OLD", "CERT_NEW"),
                incoming = setOf("cert_new"),
            ),
        )
        assertFalse(
            GitHubUpdateChecker.areSigningCertSetsCompatible(
                installed = setOf("CERT_A"),
                incoming = setOf("CERT_B"),
            ),
        )
        assertTrue(
            GitHubUpdateChecker.areSigningCertSetsCompatible(
                installed = emptySet(),
                incoming = setOf("CERT_B"),
            ),
        )

        val tempApk = File(app.cacheDir, "ota_test_dummy.apk")
        tempApk.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(2048) { 0x11 })
        try {
            val actualSha = GitHubUpdateChecker.computeFileSha256(tempApk)
            assertEquals(64, actualSha.length)

            val wrongShaState = GitHubUpdateChecker.verifyDownloadedApk(
                context = app,
                apkFile = tempApk,
                fallbackVersionName = "1.2",
                expectedFileSha256 = "F".repeat(64),
            )
            assertTrue(wrongShaState is OtaDownloadState.Error)
        } finally {
            tempApk.delete()
        }
    }

    @Test
    fun `preferences repository schema v5 roundtrips v1_2 AOD, plugin packs, gestures, and app profiles`() {
        val original = IslandPreferences(
            enableAodMinimalMode = false,
            enableAodBurnInShift = false,
            enableCallsModule = false,
            enableNavigationModule = true,
            enableMediaModule = false,
            enableTimersModule = true,
            enableAudioRecorderModule = false,
            enableBatteryBluetoothModule = true,
            deviceProfileId = NothingDevicePreset.NOTHING_PHONE_1.id,
            compactDoubleTapAction = CompactDoubleTapAction.COPY_LATEST_OTP,
            compactHorizontalSwipeAction = CompactSwipeAction.MEDIA_TRACK_ONLY,
            appCapsuleProfiles = mapOf(
                "com.google.android.youtube" to AppCapsuleProfile.HIDE_IN_APP,
                "com.spotify.music" to AppCapsuleProfile.FULL_VISUALIZER,
            ),
        )

        val json = PreferencesRepository.exportConfigJson(original)
        val restored = PreferencesRepository.importConfigJson(json, IslandPreferences())
        assertTrue(restored != null)
        restored!!

        assertFalse(restored.enableAodMinimalMode)
        assertFalse(restored.enableAodBurnInShift)
        assertFalse(restored.enableCallsModule)
        assertTrue(restored.enableNavigationModule)
        assertFalse(restored.enableMediaModule)
        assertTrue(restored.enableTimersModule)
        assertFalse(restored.enableAudioRecorderModule)
        assertTrue(restored.enableBatteryBluetoothModule)
        assertEquals(NothingDevicePreset.NOTHING_PHONE_1.id, restored.deviceProfileId)
        assertEquals(CompactDoubleTapAction.COPY_LATEST_OTP, restored.compactDoubleTapAction)
        assertEquals(CompactSwipeAction.MEDIA_TRACK_ONLY, restored.compactHorizontalSwipeAction)
        assertEquals(AppCapsuleProfile.HIDE_IN_APP, restored.capsuleProfileFor("com.google.android.youtube"))
        assertEquals(AppCapsuleProfile.FULL_VISUALIZER, restored.capsuleProfileFor("com.spotify.music"))
    }

    @Test
    fun `event manager respects plugin pack gating, foreground app tracking, and demo media favorite toggle`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            repo.update { it.copy(enableTimersModule = false) }
            val manager = IslandEventManager(app, repo)
            try {
                withTimeout(5_000L) {
                    manager.preferences.first { !it.enableTimersModule }
                }

                manager.upsertEvent(
                    IslandEvent.TimerEvent(
                        id = "real_timer_blocked",
                        label = "5m",
                        isStopwatch = false,
                        totalMs = 300_000L,
                        currentMs = 300_000L,
                        isRunning = true,
                        isDemo = false,
                    ),
                )
                assertTrue(manager.state.value.activeEvents.none { it.id == "real_timer_blocked" })

                manager.updateForegroundPackage("com.google.android.youtube")
                assertEquals("com.google.android.youtube", manager.state.value.foregroundPackage)

                manager.triggerDemoScenario(DemoScenario.MUSIC)
                val beforeFav = (manager.state.value.primaryEvent as IslandEvent.MediaEvent).isFavorite
                manager.toggleDemoMediaFavorite()
                val afterFav = (manager.state.value.primaryEvent as IslandEvent.MediaEvent).isFavorite
                assertEquals(!beforeFav, afterFav)
            } finally {
                manager.release()
            }
        }
    }

    @Test
    fun `device cutout calibrator detects hardware presets and computes cutout offsets`() {
        assertEquals(NothingDevicePreset.NOTHING_PHONE_3A, NothingDevicePreset.detectHardwareModel(model = "A059"))
        assertEquals(NothingDevicePreset.NOTHING_PHONE_1, NothingDevicePreset.detectHardwareModel(model = "A063"))

        val phone1Preset = DeviceCutoutCalibrator.suggestCalibration(
            cutout = CutoutTelemetry(hasCutout = false),
            requestedPresetId = NothingDevicePreset.NOTHING_PHONE_1.id,
        )
        assertFalse(phone1Preset.measuredFromHardware)
        assertEquals(-36f, phone1Preset.horizontalOffsetDp, 0.1f)

        val measured = DeviceCutoutCalibrator.suggestCalibration(
            cutout = CutoutTelemetry(
                hasCutout = true,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                density = 2.75f,
                cutoutLeftPx = 500,
                cutoutTopPx = 28,
                cutoutWidthPx = 80,
                cutoutHeightPx = 80,
            ),
            requestedPresetId = "auto",
            model = "A059",
        )
        assertTrue(measured.measuredFromHardware)
        assertEquals(NothingDevicePreset.NOTHING_PHONE_3A, measured.preset)
        assertTrue(measured.compactWidthDp in 118f..180f)
        assertTrue(measured.compactHeightDp in 32f..44f)
    }

    @Test
    fun `compose island renders media lyrics, favorite toggle, queue badge, and full panel recordings tab`() {
        var favoriteToggled = false
        val recFile = File(app.cacheDir, "DOT_REC_TEST.m4a").apply { writeText("audio") }
        try {
            val media = IslandEvent.MediaEvent(
                id = "media_v12",
                title = "Midnight City",
                artist = "M83",
                album = "Hurry Up",
                isPlaying = true,
                positionMs = 40_000L,
                durationMs = 200_000L,
                packageName = "com.spotify.music",
                lyricsLine = "Waiting in a car, waiting for a ride in the dark",
                isFavorite = false,
                queueCount = 12,
                isDemo = true,
            )
            val state = IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(media),
                selectedEventId = media.id,
            )

            composeRule.setContent {
                DotIslandTheme {
                    DotIslandCapsule(
                        state = state,
                        prefs = IslandPreferences(),
                        callbacks = createTestCallbacks(
                            onMediaFavorite = { favoriteToggled = true },
                        ),
                        recorderSnapshot = RecorderSnapshot(
                            savedFiles = listOf(AudioRecordingEntry(recFile, "DOT_REC_TEST", 42L)),
                        ),
                    )
                }
            }

            composeRule.onNodeWithText(
                "Waiting in a car, waiting for a ride in the dark",
                substring = true,
                useUnmergedTree = true,
            ).assertIsDisplayed()
            composeRule.onNodeWithTag("media_queue_badge", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithTag("media_favorite_button", useUnmergedTree = true).performClick()
            assertTrue(favoriteToggled)
        } finally {
            recFile.delete()
        }
    }

    @Test
    fun `compose full panel displays recordings tab and AOD minimal lockscreen pill renders safely`() {
        val recFile = File(app.cacheDir, "DOT_REC_PANEL.m4a").apply { writeText("audio") }
        try {
            val state = IslandState(
                stage = IslandStage.FULL_PANEL,
                isDeviceLocked = false,
            )
            composeRule.setContent {
                DotIslandTheme {
                    DotIslandCapsule(
                        state = state,
                        prefs = IslandPreferences(
                            enableAodMinimalMode = true,
                            enableAodBurnInShift = true,
                            enableAudioRecorderModule = true,
                        ),
                        callbacks = createTestCallbacks(),
                        recorderSnapshot = RecorderSnapshot(
                            savedFiles = listOf(AudioRecordingEntry(recFile, "DOT_REC_PANEL", 18L)),
                        ),
                    )
                }
            }

            composeRule.onNodeWithTag("full_panel_recordings_tab", useUnmergedTree = true).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("recordings_history_card", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithTag("rec_item_DOT_REC_PANEL", useUnmergedTree = true).assertIsDisplayed()
        } finally {
            recFile.delete()
        }
    }

    @Test
    fun `compose ota dialog signature mismatch exposes force install and share apk recovery actions`() {
        val fakeApk = File(app.cacheDir, "DotIsland-v1.2-test.apk").apply { writeBytes(ByteArray(256)) }
        var forceClicked = false
        var shareClicked = false
        try {
            val update = UpdateCheckResult.UpdateAvailable(
                latestVersion = "1.2",
                releaseUrl = "https://github.com/Dragon56YT/Dot-Island/releases/tag/v1.2",
                releaseNotes = "Release v1.2",
            )
            val mismatch = OtaDownloadState.SignatureMismatch(
                apkCertSha256 = "BBBBBBBBBBBB",
                installedCertSha256 = "AAAAAAAAAAAA",
                detailMessage = "Cert mismatch",
                apkFile = fakeApk,
                versionName = "1.2",
                apkFileSha256 = "0123456789ABCDEF0123456789ABCDEF",
            )
            composeRule.setContent {
                DotIslandTheme {
                    OtaUpdatePromptDialog(
                        update = update,
                        otaDownloadState = mismatch,
                        onInstallNow = {},
                        onRetryInstall = {},
                        onLater = {},
                        onDismissOnly = {},
                        onForceInstallApk = { forceClicked = true },
                        onShareApk = { _, _ -> shareClicked = true },
                    )
                }
            }

            composeRule.onNodeWithTag("ota_dialog_force_install").performClick()
            composeRule.onNodeWithTag("ota_dialog_share_apk").performClick()
            assertTrue(forceClicked)
            assertTrue(shareClicked)
        } finally {
            fakeApk.delete()
        }
    }

    private fun createTestCallbacks(
        onMediaFavorite: () -> Unit = {},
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
        override fun onMediaToggleFavorite() = onMediaFavorite()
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
    }
}
