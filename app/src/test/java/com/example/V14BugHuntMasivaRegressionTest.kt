package com.example

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.ProgressNotificationExtractor
import com.example.core.system.SystemHardwareController
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.NotificationActionItem
import com.example.overlay.IslandActionDispatcher
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class V14BugHuntMasivaRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        runBlocking {
            app.preferencesRepository.update {
                IslandPreferences(
                    islandEnabled = false,
                    enableClipVault = true,
                    enableTimersModule = true,
                )
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled && it.enableClipVault }
            }
        }
        app.eventManager.clearDemoEvents()
        app.eventManager.clearClipVault()
        app.eventManager.clearRecentNotifications()
        app.eventManager.resumeCapsulePause()
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
        app.eventManager.collapseToCompact()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        app.eventManager.clearDemoEvents()
        app.eventManager.clearClipVault()
        app.eventManager.clearRecentNotifications()
        app.eventManager.resumeCapsulePause()
        app.eventManager.collapseToCompact()
        runBlocking {
            app.preferencesRepository.update { IslandPreferences(islandEnabled = false) }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `BUG_003 json import preserves maps on null values and reads raw trimmed keys`() {
        val current = IslandPreferences(
            appNotificationRules = mapOf("com.existing.chat" to AppNotificationRule.ISLAND_ONLY),
            blockedNotificationPackages = emptySet(),
            appCapsuleProfiles = mapOf("com.existing.music" to AppCapsuleProfile.MINI_CAPSULE),
            appGlyphPatterns = mapOf("com.existing.vip" to GlyphPatternStyle.DOUBLE_BLINK),
        )

        // Null / invalid types must NOT wipe existing maps
        val nullJson = """
            {
              "schemaVersion": 14,
              "appNotificationRules": null,
              "appCapsuleProfiles": "invalid",
              "appGlyphPatterns": 42
            }
        """.trimIndent()
        val preserved = PreferencesRepository.importConfigJson(nullJson, current)
        assertTrue(preserved != null)
        assertEquals(AppNotificationRule.ISLAND_ONLY, preserved!!.appNotificationRules["com.existing.chat"])
        assertEquals(AppCapsuleProfile.MINI_CAPSULE, preserved.appCapsuleProfiles["com.existing.music"])
        assertEquals(GlyphPatternStyle.DOUBLE_BLINK, preserved.appGlyphPatterns["com.existing.vip"])

        // Keys with surrounding spaces must be read via rawKey before trimming
        val spacedJson = """
            {
              "schemaVersion": 14,
              "appNotificationRules": { "  com.spaced.app  ": "BLOCKED" },
              "appCapsuleProfiles": { "  com.spaced.media  ": "FULL_VISUALIZER" },
              "appGlyphPatterns": { "  com.spaced.glyph  ": "BREATHING" }
            }
        """.trimIndent()
        val updated = PreferencesRepository.importConfigJson(spacedJson, current)
        assertTrue(updated != null)
        assertEquals(AppNotificationRule.BLOCKED, updated!!.appNotificationRules["com.spaced.app"])
        assertTrue("com.spaced.app" in updated.blockedNotificationPackages)
        assertEquals(AppCapsuleProfile.FULL_VISUALIZER, updated.appCapsuleProfiles["com.spaced.media"])
        assertEquals(GlyphPatternStyle.BREATHING, updated.appGlyphPatterns["com.spaced.glyph"])
    }

    @Test
    fun `BUG_001 copyToClipboard with recordInVault false updates lastCapturedClipText`() {
        val hw = app.systemHardwareController
        assertTrue(hw.copyToClipboard(label = "Note", text = "Quick Note Content", recordInVault = false))
        val field = SystemHardwareController::class.java.getDeclaredField("lastCapturedClipText").apply {
            isAccessible = true
        }
        assertEquals("Quick Note Content", field.get(hw) as String)
        assertTrue(app.eventManager.state.value.clipVault.isEmpty())
    }

    @Test
    fun `BUG_004 failed launchEventIntent and failed action keep notification alive`() {
        val notif = IslandEvent.NotificationEvent(
            id = "notif_keep_alive",
            packageName = "com.nonexistent.missing.pkg",
            appName = "Missing",
            sender = "Important",
            message = "Do not drop me",
            contentIntent = null,
            sbnKey = "sbn_keep_alive",
        )
        app.eventManager.upsertEvent(notif, autoExpandIfAllowed = false)
        assertTrue(app.eventManager.state.value.activeEvents.any { it.id == notif.id })

        app.eventManager.launchEventIntent(notif)
        assertTrue(
            "Notification must stay active when launch fails",
            app.eventManager.state.value.activeEvents.any { it.id == notif.id },
        )

        val canceledIntent = PendingIntent.getActivity(
            app,
            9911,
            Intent("com.example.ACTION_CANCELED"),
            PendingIntent.FLAG_IMMUTABLE,
        )
        canceledIntent.cancel()
        val dispatcher = IslandActionDispatcher(app)
        dispatcher.onTriggerNotificationAction(
            eventId = notif.id,
            action = NotificationActionItem(
                label = "Open",
                actionIntent = canceledIntent,
            ),
        )
        assertTrue(
            "Notification must stay active when action PendingIntent fails",
            app.eventManager.state.value.activeEvents.any { it.id == notif.id },
        )
    }

    @Test
    fun `BUG_005 isCapsulePaused respects wall clock expiry`() {
        val expired = IslandState(capsulePausedUntilMs = System.currentTimeMillis() - 60_000L)
        assertFalse(expired.isCapsulePaused)

        val active = IslandState(capsulePausedUntilMs = System.currentTimeMillis() + 60_000L)
        assertTrue(active.isCapsulePaused)

        val none = IslandState(capsulePausedUntilMs = 0L)
        assertFalse(none.isCapsulePaused)
    }

    @Test
    fun `BUG_006 eventManager and app expose hasLoadedPreferences true after DataStore load`() = runBlocking {
        withTimeout(10_000L) {
            app.eventManager.hasLoadedPreferences.first { it }
            app.hasLoadedPreferences.first { it }
        }
        assertTrue(app.eventManager.hasLoadedPreferences.value)
        assertTrue(app.hasLoadedPreferences.value)
    }

    @Test
    fun `BUG_007 ProgressNotificationExtractor preserves fractional segment weight sum under 1`() {
        val extras = Bundle().apply {
            putInt(Notification.EXTRA_PROGRESS_MAX, 0)
            putFloatArray("android.progressSegments", floatArrayOf(0.3f, 0.5f))
            putIntArray("android.progressPoints", intArrayOf(0, 1))
        }
        val notification = Notification.Builder(app, "test")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Progress")
            .addExtras(extras)
            .build()

        val extracted = ProgressNotificationExtractor.extract(notification, extras)
        assertEquals(2, extracted.progressPoints.size)
        assertEquals(0f, extracted.progressPoints[0], 0.001f)
        // With total segment weight 0.8f preserved, 1 / 0.8f coerces to 1.0f (not 1 / 100f = 0.01f)
        assertEquals(1f, extracted.progressPoints[1], 0.001f)
    }

    @Test
    fun `BUG_009 setTorchStrengthLevel returns false when flash hardware is unavailable`() {
        val hw = app.systemHardwareController
        val camIdField = SystemHardwareController::class.java.getDeclaredField("backFlashCameraId").apply {
            isAccessible = true
        }
        val prevId = camIdField.get(hw)
        try {
            camIdField.set(hw, null)
            assertFalse(hw.setTorchStrengthLevel(2))
        } finally {
            camIdField.set(hw, prevId)
        }
    }

    @Test
    fun `BUG_011 multi-timer switcher displays live duration for running external timer`() {
        val now = System.currentTimeMillis()
        val internal = IslandEvent.TimerEvent(
            id = "int_1",
            label = "Tea",
            isStopwatch = false,
            totalMs = 180_000L,
            currentMs = 120_000L,
            isRunning = false,
        )
        val external = IslandEvent.TimerEvent(
            id = "ext_1",
            label = "Clock",
            isStopwatch = true,
            totalMs = 0L,
            currentMs = 0L,
            isRunning = true,
            isExternal = true,
            externalBaseTimeMs = now - 65_000L,
        )
        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = IslandState(
                        stage = IslandStage.INTERACTIVE_EXPANDED,
                        activeEvents = listOf(internal, external),
                        selectedEventId = internal.id,
                    ),
                    prefs = IslandPreferences(),
                    callbacks = noopCallbacks(),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timer_switch_ext_1", useUnmergedTree = true).assertExists()
        // Static currentMs was 0L (00:00); live calculation must show >= 01:05
        val matchesZero = composeRule.onAllNodes(
            androidx.compose.ui.test.hasText("00:00", substring = true),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("External running timer chip must not be stuck at 00:00", matchesZero.isEmpty())
    }

    private fun noopCallbacks(): IslandActionCallbacks = object : IslandActionCallbacks {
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
        override fun onTriggerNotificationAction(eventId: String, action: NotificationActionItem) = Unit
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
        override fun onCopyText(text: String, sourceLabel: String) = Unit
    }
}
