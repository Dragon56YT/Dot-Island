package com.example

import android.app.Application
import android.os.Looper
import android.view.Gravity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.InternalTimerEngine
import com.example.core.system.LyricsParser
import com.example.core.system.ProgressNotificationExtractor
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.MediaHistoryEntry
import com.example.domain.model.ProgressSegmentSpec
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TimedLyricLine
import com.example.overlay.OverlayPositionCalculator
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class V13FeaturesRegressionTest {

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
            app.eventManager.updateAudioVisualizerBands(emptyList())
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
            app.eventManager.updateAudioVisualizerBands(emptyList())
            PreferencesRepository(app).update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun noOpCallbacks(): IslandActionCallbacks = object : IslandActionCallbacks {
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
    }

    @Test
    fun `progress notification extractor normalizes segments, milestone points, and indeterminate flags`() {
        val segmented = ProgressNotificationExtractor.normalize(
            progress = 75,
            maxProgress = 100,
            isIndeterminate = false,
            rawSegments = listOf(20 to 0xFF00FF00.toInt(), 50 to 0xFFFF0000.toInt(), 30 to null),
            rawPoints = listOf(80, 25, 25, 110),
        )
        assertNotNull(segmented.fraction)
        assertEquals(0.75f, segmented.fraction!!, 0.001f)
        assertEquals(3, segmented.segments.size)
        assertEquals(0.20f, segmented.segments[0].weight, 0.01f)
        assertEquals(0.50f, segmented.segments[1].weight, 0.01f)
        assertEquals(0.30f, segmented.segments[2].weight, 0.01f)
        assertEquals(listOf(0.25f, 0.80f, 1.0f), segmented.points)
        assertFalse(segmented.isIndeterminate)

        val indeterminate = ProgressNotificationExtractor.normalize(
            progress = 0,
            maxProgress = 0,
            isIndeterminate = true,
        )
        assertTrue(indeterminate.isIndeterminate)
        assertEquals(0.5f, indeterminate.fraction!!, 0.001f)
        assertTrue(indeterminate.hasAnyProgress)
    }

    @Test
    fun `lyrics parser parses LRC timestamps, builds 3-line window, and generates search url`() {
        val rawLrc = """
            [ar:Nothing Artist]
            [ti:Glow Pulse]
            [00:10.50]Line one starting
            [00:05.00]Intro verse
            [00:22.00]Chorus rises high
            [00:35.00]Final outro line
        """.trimIndent()

        val parsed = LyricsParser.parse(
            rawCandidates = listOf("Glow Pulse", rawLrc),
            title = "Glow Pulse",
            artist = "Nothing Artist",
        )
        assertNotNull(parsed)
        parsed!!
        assertTrue(parsed.hasSyncedTimestamps)
        assertEquals(4, parsed.lines.size)
        assertEquals("Intro verse", parsed.lines[0].text)
        assertEquals("Line one starting", parsed.lines[1].text)

        val windowAt15s = LyricsParser.windowAroundPosition(
            lines = parsed.lines,
            positionMs = 15_000L,
            hasSyncedTimestamps = true,
        )
        assertEquals("Intro verse", windowAt15s.previousLine)
        assertEquals("Line one starting", windowAt15s.currentLine)
        assertEquals("Chorus rises high", windowAt15s.nextLine)
        assertEquals(1, windowAt15s.activeIndex)

        val searchUrl = LyricsParser.buildLyricsSearchUrl("Glow Pulse", "Nothing Artist")
        assertTrue(searchUrl.startsWith("https://www.google.com/search?q="))
        assertTrue(searchUrl.contains("Glow"))
        assertTrue(searchUrl.contains("lyrics"))
    }

    @Test
    fun `overlay position calculator handles side cutout and 90 vs 270 rotation docking`() {
        val rot90 = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutLeftWidth = 0,
            cutoutRightWidth = 0,
            rotationDegrees = 90,
        )
        assertEquals(Gravity.TOP or Gravity.LEFT, rot90.gravity)

        val rot270 = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutLeftWidth = 0,
            cutoutRightWidth = 0,
            rotationDegrees = 270,
        )
        assertEquals(Gravity.TOP or Gravity.RIGHT, rot270.gravity)

        val explicitRightCutout = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutLeftWidth = 0,
            cutoutRightWidth = 96,
            rotationDegrees = 90,
        )
        assertEquals(Gravity.TOP or Gravity.RIGHT, explicitRightCutout.gravity)
        assertTrue(explicitRightCutout.xPx > 96)
    }

    @Test
    fun `internal timer engine supports inline rename, snooze finished timer, and silence`() {
        val repo = PreferencesRepository(app)
        val manager = IslandEventManager(app, repo)
        val engine = InternalTimerEngine(manager)
        try {
            engine.startCountdown(durationSeconds = 300L, label = "Timer 5m")
            val activeId = engine.snapshot.value.timerId
            assertTrue(engine.renameTimer(activeId, "Pasta"))
            assertEquals("Pasta", engine.snapshot.value.label)

            val eventTimer = manager.state.value.activeEvents.filterIsInstance<IslandEvent.TimerEvent>()
                .first { it.id == activeId }
            assertEquals("Pasta", eventTimer.label)

            // Snooze replaces finished/target timer with a fresh countdown retaining label
            engine.stopTimer(activeId)
            assertTrue(engine.snoozeFinishedTimer(activeId, extraSeconds = 300L, fallbackLabel = "Pasta"))
            assertTrue(engine.snapshot.value.active)
            assertEquals(300_000L, engine.snapshot.value.totalMs)

            val snoozedId = engine.snapshot.value.timerId
            engine.silenceFinishedTimer(snoozedId)
            assertTrue(manager.state.value.activeEvents.none { it.id == snoozedId })
        } finally {
            engine.stopAndClear()
            manager.release()
        }
    }

    @Test
    fun `event manager deduplicates media history, updates decoupled visualizer flow, and pins share shelf`() {
        runBlocking {
            val repo = PreferencesRepository(app)
            repo.update { it.copy(enableShareShelf = true) }
            val manager = IslandEventManager(app, repo)
            try {
                withTimeout(5_000L) {
                    manager.preferences.first { it.enableShareShelf }
                }
                repeat(10) { i ->
                    manager.recordMediaHistory(
                        IslandEvent.MediaEvent(
                            id = "m_$i",
                            title = "Track $i",
                            artist = "Artist $i",
                            album = "Album",
                            isPlaying = true,
                            positionMs = 0L,
                            durationMs = 180_000L,
                            packageName = "com.spotify.music",
                        ),
                    )
                }
                // Duplicate Track 9 should move to front without creating a duplicate entry
                manager.recordMediaHistory(
                    IslandEvent.MediaEvent(
                        id = "m_9_dup",
                        title = "Track 9",
                        artist = "Artist 9",
                        album = "Album",
                        isPlaying = true,
                        positionMs = 10_000L,
                        durationMs = 180_000L,
                        packageName = "com.spotify.music",
                    ),
                )
                val history = manager.state.value.mediaHistory
                assertEquals(8, history.size)
                assertEquals("Track 9", history.first().title)

                val bands = listOf(0.2f, 0.8f, 0.5f, 0.9f)
                manager.updateAudioVisualizerBands(bands)
                assertEquals(bands, manager.audioVisualizerBandsFlow.value)

                manager.upsertShelfItem(
                    text = "Check boarding pass https://example.com/pass/42",
                    sourceLabel = "Chrome",
                )
                val shelfEvent = manager.state.value.activeEvents
                    .filterIsInstance<IslandEvent.SystemExtraEvent>()
                    .firstOrNull { it.kind == SystemExtraKind.SHELF }
                assertNotNull(shelfEvent)
                assertEquals("https://example.com/pass/42", shelfEvent!!.actionUrl)
                assertTrue(manager.state.value.clipVault.any { it.text.contains("https://example.com/pass/42") })
            } finally {
                manager.release()
            }
        }
    }

    @Test
    fun `preferences repository schema v6 roundtrips v1_3 visualizer style, edge glow, context gestures, fullscreen, and shelf`() {
        val original = IslandPreferences(
            visualizerStyle = VisualizerStyle.CAPSULE_PULSE_GLOW,
            enableEdgeVipGlow = false,
            enableContextSmartGestures = false,
            enableSmartFullscreenSuppression = false,
            enableShareShelf = false,
        )
        val json = PreferencesRepository.exportConfigJson(original)
        val restored = PreferencesRepository.importConfigJson(json, IslandPreferences())
        assertNotNull(restored)
        restored!!
        assertEquals(VisualizerStyle.CAPSULE_PULSE_GLOW, restored.visualizerStyle)
        assertFalse(restored.enableEdgeVipGlow)
        assertFalse(restored.enableContextSmartGestures)
        assertFalse(restored.enableSmartFullscreenSuppression)
        assertFalse(restored.enableShareShelf)
    }

    @Test
    fun `compose island renders live segmented progress, synced lyrics, history, and call mute-speaker controls`() {
        var searchedTitle = ""
        var muteClicked = false
        var speakerClicked = false
        val base = noOpCallbacks()
        val callbacks = object : IslandActionCallbacks by base {
            override fun onSearchLyrics(title: String, artist: String) {
                searchedTitle = title
            }
            override fun onToggleCallMute() {
                muteClicked = true
            }
            override fun onToggleCallSpeaker() {
                speakerClicked = true
            }
        }

        val liveEvent = IslandEvent.LiveActivityEvent(
            id = "live_seg_1",
            kind = LiveActivityKind.DELIVERY,
            title = "Order #842",
            subtitle = "Courier arriving",
            primaryMetric = "4 min",
            progress = 0.65f,
            progressSegments = listOf(ProgressSegmentSpec(0.5f), ProgressSegmentSpec(0.5f)),
            progressPoints = listOf(0.5f, 1.0f),
            appName = "Glovo",
        )
        val mediaEvent = IslandEvent.MediaEvent(
            id = "media_lyrics_1",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up",
            isPlaying = true,
            positionMs = 15_000L,
            durationMs = 240_000L,
            packageName = "com.spotify.music",
            lyricsLines = listOf(
                TimedLyricLine(5_000L, "Waiting in a car"),
                TimedLyricLine(12_000L, "Waiting for a ride in the dark"),
                TimedLyricLine(25_000L, "The night city grows"),
            ),
            fullLyricsText = "Waiting in a car\nWaiting for a ride in the dark\nThe night city grows",
            hasSyncedLyrics = true,
        )
        val callEvent = IslandEvent.CallEvent(
            id = "call_active_1",
            callerName = "Alex",
            subtitle = "HD Voice",
            callState = CallState.ACTIVE,
            startedAtElapsedMs = 1000L,
            appName = "Phone",
        )

        val initialState = IslandState(
            stage = IslandStage.INTERACTIVE_EXPANDED,
            activeEvents = listOf(liveEvent),
            selectedEventId = liveEvent.id,
        )
        val uiState = androidx.compose.runtime.mutableStateOf(initialState)
        val uiPrefs = androidx.compose.runtime.mutableStateOf(
            IslandPreferences(
                visualizerStyle = VisualizerStyle.CAPSULE_PULSE_GLOW,
                enableEdgeVipGlow = true,
            ),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = uiState.value,
                    prefs = uiPrefs.value,
                    callbacks = callbacks,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_activity_segmented_progress", useUnmergedTree = true).assertIsDisplayed()

        // Switch to Media + History + Synced Lyrics
        composeRule.runOnUiThread {
            uiState.value = IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(mediaEvent),
                selectedEventId = mediaEvent.id,
                mediaHistory = listOf(
                    MediaHistoryEntry("h1", "Previous Song", "Old Artist", "Alb", "com.spotify.music", 120_000L),
                ),
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("capsule_contour_pulse_halo", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("media_lyrics_window", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("media_lyrics_toggle_chip", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("media_full_lyrics_panel", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("media_history_toggle_chip", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("media_history_panel", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("media_search_lyrics_chip", useUnmergedTree = true).performClick()
        assertEquals("Midnight City", searchedTitle)

        // Active Call mute & speaker buttons
        composeRule.runOnUiThread {
            uiState.value = IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(callEvent),
                selectedEventId = callEvent.id,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("call_mute_button", useUnmergedTree = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("call_speaker_button", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertTrue(muteClicked)
        assertTrue(speakerClicked)
    }

    @Test
    fun `compose island renders timer rename, finished timer snooze-silence, share shelf, and full panel presets`() {
        var renamedLabel = ""
        var snoozedId = ""
        var silencedId = ""
        var copiedShelf = ""
        var startedPresetSec = 0L
        val base = noOpCallbacks()
        val callbacks = object : IslandActionCallbacks by base {
            override fun onRenameTimer(timerId: String, newLabel: String) {
                renamedLabel = newLabel
            }
            override fun onSnoozeFinishedTimer(timerId: String, extraSeconds: Long) {
                snoozedId = timerId
            }
            override fun onSilenceFinishedTimer(timerId: String) {
                silencedId = timerId
            }
            override fun onCopyText(text: String, sourceLabel: String) {
                copiedShelf = text
            }
            override fun onStartQuickTimer(seconds: Long, label: String) {
                startedPresetSec = seconds
            }
        }

        // 1. Timer inline rename
        val runningTimer = IslandEvent.TimerEvent(
            id = InternalTimerEngine.INTERNAL_TIMER_EVENT_ID,
            label = "Timer 5m",
            isStopwatch = false,
            totalMs = 300_000L,
            currentMs = 200_000L,
            isRunning = true,
        )
        val uiState = androidx.compose.runtime.mutableStateOf(
            IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(runningTimer),
                selectedEventId = runningTimer.id,
            ),
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = uiState.value,
                    prefs = IslandPreferences(),
                    callbacks = callbacks,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_rename_toggle", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_rename_input", useUnmergedTree = true).performTextInput(" Pasta")
        composeRule.onNodeWithTag("timer_rename_save", useUnmergedTree = true).performClick()
        assertTrue(renamedLabel.contains("Pasta"))

        // 2. Finished timer snooze & silence
        val finishedTimer = runningTimer.copy(
            currentMs = 0L,
            isRunning = false,
            isFinishedAlert = true,
        )
        composeRule.runOnUiThread {
            uiState.value = IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(finishedTimer),
                selectedEventId = finishedTimer.id,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_snooze_button", useUnmergedTree = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("timer_silence_button", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertEquals(finishedTimer.id, snoozedId)
        assertEquals(finishedTimer.id, silencedId)

        // 3. Share Shelf + Full Panel timer presets
        val shelf = IslandEvent.SystemExtraEvent(
            id = "system_shelf_active",
            kind = SystemExtraKind.SHELF,
            title = "Boarding Pass",
            subtitle = "https://airline.example/bp",
            actionUrl = "https://airline.example/bp",
        )
        composeRule.runOnUiThread {
            uiState.value = IslandState(
                stage = IslandStage.INTERACTIVE_EXPANDED,
                activeEvents = listOf(shelf),
                selectedEventId = shelf.id,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shelf_interactive_card", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("shelf_open_button", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("shelf_copy_button", useUnmergedTree = true).performClick()
        assertEquals("https://airline.example/bp", copiedShelf)

        composeRule.runOnUiThread {
            uiState.value = IslandState(stage = IslandStage.FULL_PANEL)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_panel_timer_presets_row", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("panel_timer_preset_5m", useUnmergedTree = true).performClick()
        assertEquals(300L, startedPresetSec)
    }
}
