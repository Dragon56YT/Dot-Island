package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InstalledAppsRepository
import com.example.core.system.InternalTimerEngine
import com.example.core.system.MediaAudioVisualizerMonitor
import com.example.core.system.MediaSessionMonitor
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.NothingThemePreset
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.overlay.IslandActionDispatcher
import com.example.ui.components.LiveIslandPhoneBezelPreview
import com.example.ui.island.CompactSplitCapsuleContent
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
import java.util.Locale
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BugHuntRegressionTest {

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
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearRecentNotifications()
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
        assertTrue("Timed out waiting for condition", predicate())
    }

    @Test
    fun `visualizer safe range and capture rate guard against malformed OEM bounds`() {
        assertEquals(256, MediaAudioVisualizerMonitor.computeSafeCaptureSize(intArrayOf()))
        assertEquals(128, MediaAudioVisualizerMonitor.computeSafeCaptureSize(intArrayOf(128)))
        assertEquals(256, MediaAudioVisualizerMonitor.computeSafeCaptureSize(intArrayOf(512, 128)))
        assertEquals(256, MediaAudioVisualizerMonitor.computeSafeCaptureSize(intArrayOf(128, 1024)))
        assertEquals(64, MediaAudioVisualizerMonitor.computeSafeCaptureSize(intArrayOf(16, 32)))

        assertEquals(1_000, MediaAudioVisualizerMonitor.computeSafeCaptureRate(0))
        assertEquals(1_000, MediaAudioVisualizerMonitor.computeSafeCaptureRate(1_500))
        assertEquals(10_000, MediaAudioVisualizerMonitor.computeSafeCaptureRate(20_000))
        assertEquals(12_000, MediaAudioVisualizerMonitor.computeSafeCaptureRate(40_000))
    }

    @Test
    fun `mediaSessionMonitor bitmap helpers reject recycled bitmaps safely and scale valid bitmaps`() {
        val monitor = MediaSessionMonitor(app, app.eventManager)
        val recycled = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        recycled.recycle()

        assertNull(monitor.scaleArt(recycled))
        assertNull(monitor.extractDominantAccentArgb(recycled))

        val valid = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(215, 25, 33))
        }
        val scaled = monitor.scaleArt(valid)
        assertNotNull(scaled)
        assertEquals(128, scaled!!.width)
        assertEquals(128, scaled.height)
        assertNotNull(monitor.extractDominantAccentArgb(scaled))
    }

    @Test
    fun `installedAppsRepository drawableToBitmap handles recycled BitmapDrawable without crashing`() {
        val recycled = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).also { it.recycle() }
        val drawable = BitmapDrawable(app.resources, recycled)
        val fallback = InstalledAppsRepository.drawableToBitmap(drawable, sizePx = 48)
        assertFalse(fallback.isRecycled)
        assertEquals(48, fallback.width)
        assertEquals(48, fallback.height)

        val healthy = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val scaled = InstalledAppsRepository.drawableToBitmap(BitmapDrawable(app.resources, healthy), sizePx = 64)
        assertFalse(scaled.isRecycled)
        assertEquals(64, scaled.width)
        assertEquals(64, scaled.height)
    }

    @Test
    fun `github auth header host check permits github domains and rejects spoofed suffixes`() {
        assertTrue(GitHubUpdateChecker.shouldAttachGithubAuthHeader("github.com"))
        assertTrue(GitHubUpdateChecker.shouldAttachGithubAuthHeader("api.github.com"))
        assertTrue(GitHubUpdateChecker.shouldAttachGithubAuthHeader("  Uploads.GitHub.com "))
        assertFalse(GitHubUpdateChecker.shouldAttachGithubAuthHeader("evilgithub.com"))
        assertFalse(GitHubUpdateChecker.shouldAttachGithubAuthHeader("github.com.attacker.tld"))
        assertFalse(GitHubUpdateChecker.shouldAttachGithubAuthHeader(""))
        assertFalse(GitHubUpdateChecker.shouldAttachGithubAuthHeader(null))
    }

    @Test
    fun `internalTimerEngine formatDuration uses ASCII digits in Arabic locale and survives concurrent mutations`() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            assertEquals("05:00", InternalTimerEngine.formatDuration(300_000L))
            assertEquals("01:02:03", InternalTimerEngine.formatDuration(3_723_000L))
        } finally {
            Locale.setDefault(previousLocale)
        }

        val engine = InternalTimerEngine(app.eventManager)
        engine.startCountdown(60L, "Stress")
        runBlocking {
            val jobs = (1..20).map { idx ->
                async(Dispatchers.Default) {
                    if (idx % 2 == 0) engine.addTimeSeconds(10L) else engine.togglePauseResume()
                }
            }
            jobs.awaitAll()
        }
        val snap = engine.snapshot.value
        assertTrue(snap.active)
        assertEquals(160_000L, snap.totalMs)
        engine.stopAndClear()
        assertFalse(engine.snapshot.value.active)
    }

    @Test
    fun `viewModel rapid slider update followed immediately by theme preset preserves slider value`() {
        val vm = DotIslandViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        val targetPreset = NothingThemePreset.entries.last()
        vm.updateVerticalOffset(24f)
        vm.applyThemePreset(targetPreset)

        waitForMainCondition {
            vm.preferences.value.accentColorId == targetPreset.accentColorId &&
                vm.preferences.value.verticalOffsetDp == 24f
        }
        assertEquals(24f, vm.preferences.value.verticalOffsetDp, 0.01f)
        assertEquals(targetPreset.accentColorId, vm.preferences.value.accentColorId)
    }

    @Test
    fun `compose stress cycle across all stages themes and recycled bitmaps completes cleanly`() {
        val dispatcher = IslandActionDispatcher(app)
        val recycledArt = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).also { it.recycle() }
        val recycledIcon = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).also { it.recycle() }
        val media = IslandEvent.MediaEvent(
            id = "media_stress",
            title = "Stress Track",
            artist = "Artist",
            album = "Album",
            isPlaying = true,
            positionMs = 15_000L,
            durationMs = 180_000L,
            packageName = "com.spotify.music",
            albumArt = recycledArt,
        )
        val notif = IslandEvent.NotificationEvent(
            id = "notif_stress",
            packageName = "com.example.chat",
            appName = "Chat",
            sender = "Alex",
            message = "Test message",
            appIcon = recycledIcon,
        )
        val state = IslandState(
            stage = IslandStage.COMPACT,
            activeEvents = listOf(media, notif),
            isScreenInteractive = true,
            batteryLevel = 78,
        )

        var presetState by mutableStateOf(NothingThemePreset.NOTHING_PURE)
        var stageState by mutableStateOf(IslandStage.COMPACT)

        composeRule.setContent {
            val prefs = remember(presetState) {
                IslandPreferences(
                    animationProfile = AnimationProfile.ULTRA,
                    enableDotMatrixEffects = true,
                    enableLiquidMetaball = true,
                    enableSplitPill = true,
                    expandBelowCamera = true,
                    capsuleDensity = presetState.density,
                    cornerRadiusDp = presetState.cornerRadiusDp,
                    transparencyAlpha = presetState.transparencyAlpha,
                    accentColorId = presetState.accentColorId,
                    showCameraCutoutHole = presetState.showCameraCutoutHole,
                )
            }
            DotIslandTheme {
                Box(modifier = Modifier.size(380.dp, 540.dp)) {
                    DotMatrixGridBackdrop(modifier = Modifier.size(380.dp, 540.dp))
                    LiveIslandPhoneBezelPreview(
                        state = state,
                        prefs = prefs,
                        callbacks = dispatcher,
                        onSelectStage = { stageState = it },
                        previewStage = stageState,
                    )
                    CompactSplitCapsuleContent(
                        primary = media,
                        secondary = notif,
                        state = state,
                        prefs = prefs,
                        accentColor = Color.Red,
                        showCameraCutoutHole = true,
                    )
                    DotIslandCapsule(
                        state = state.copy(stage = IslandStage.AUTO_EXPANDED),
                        prefs = prefs,
                        callbacks = dispatcher,
                        showCameraCutoutHole = true,
                    )
                }
            }
        }

        NothingThemePreset.entries.forEach { preset ->
            presetState = preset
            composeRule.onNodeWithTag("preview_stage_auto_expanded").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("preview_stage_interactive_expanded").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("preview_stage_full_panel").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("preview_stage_compact").performClick()
            composeRule.waitForIdle()
        }
    }
}
