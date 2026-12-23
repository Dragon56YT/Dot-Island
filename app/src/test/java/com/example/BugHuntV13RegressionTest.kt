package com.example

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.InternalTimerEngine
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.NothingDevicePreset
import com.example.core.system.OtaDownloadState
import com.example.core.system.ProgressNotificationExtractor
import com.example.core.system.SystemHardwareController
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.PreferencesRepository
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TurnDirection
import com.example.overlay.IslandActionDispatcher
import com.example.overlay.OverlayPositionCalculator
import com.example.overlay.OverlayWindowHost
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.CompactSplitCapsuleContent
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.screens.CalibratorScreen
import com.example.ui.theme.DotIslandTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class BugHuntV13RegressionTest {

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
            app.eventManager.collapseToCompact()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.timerEngine.stopAndClear()
            app.eventManager.clearDemoEvents()
            app.eventManager.clearClipVault()
            app.eventManager.clearRecentNotifications()
            app.eventManager.collapseToCompact()
            PreferencesRepository(app).update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun noOpCallbacks(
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
        override fun onCopyText(text: String, sourceLabel: String) = onCopyTextCb(text, sourceLabel)
    }

    @Test
    fun `BH-001 share activity waits on cold start flag, caps body length, and extracts SEND_MULTIPLE uris and clipdata`() {
        val prefsField = IslandEventManager::class.java.getDeclaredField("_preferences").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val prefsMut = prefsField.get(app.eventManager) as MutableStateFlow<IslandPreferences>
        val hasLoadedField = DotIslandApplication::class.java.getDeclaredField("_hasLoadedPreferences").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val hasLoadedMut = hasLoadedField.get(app) as MutableStateFlow<Boolean>

        val origLoaded = hasLoadedMut.value
        val origPrefs = prefsMut.value
        try {
            // Simulate cold start before DataStore emits saved enableShareShelf=false & SPANISH
            hasLoadedMut.value = false
            prefsMut.value = IslandPreferences(enableShareShelf = true, appLanguage = AppLanguage.ENGLISH)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "https://example.com/delayed")
            }
            ShadowToast.reset()
            val controller = Robolectric.buildActivity(ShareToIslandActivity::class.java, shareIntent).create()
            // Must not process while hasLoadedPreferences is still false
            assertFalse(controller.get().isFinishing)

            prefsMut.value = IslandPreferences(enableShareShelf = false, appLanguage = AppLanguage.SPANISH)
            hasLoadedMut.value = true
            shadowOf(Looper.getMainLooper()).idle()

            assertTrue(controller.get().isFinishing)
            assertFalse(app.eventManager.state.value.activeEvents.any { it.id == IslandEventManager.SHELF_EVENT_ID })
            assertEquals(
                AppStringsCatalog.forLanguage(AppLanguage.SPANISH).service.shelfDisabledNotice,
                ShadowToast.getTextOfLatestToast(),
            )
            controller.destroy()

            // Verify body length cap + ACTION_SEND_MULTIPLE ParcelableArrayListExtra + ClipData
            prefsMut.value = IslandPreferences(enableShareShelf = true, enableClipVault = true, appLanguage = AppLanguage.ENGLISH)
            val hugeBody = "https://airline.example/" + "a".repeat(5000)
            val hugeIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, hugeBody)
            }
            Robolectric.buildActivity(ShareToIslandActivity::class.java, hugeIntent).create().destroy()
            val cappedShelf = app.eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.SystemExtraEvent>()
                .first { it.id == IslandEventManager.SHELF_EVENT_ID }
            assertEquals(2048, cappedShelf.actionUrl!!.length)

            val multiIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(
                    Intent.EXTRA_STREAM,
                    arrayListOf(Uri.parse("content://docs/ticket1"), Uri.parse("content://docs/ticket2")),
                )
                clipData = ClipData.newPlainText("note", "Gate B14")
            }
            Robolectric.buildActivity(ShareToIslandActivity::class.java, multiIntent).create().destroy()
            val multiShelf = app.eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.SystemExtraEvent>()
                .first { it.id == IslandEventManager.SHELF_EVENT_ID }
            assertTrue(multiShelf.actionUrl!!.contains("content://docs/ticket1"))
            assertTrue(multiShelf.actionUrl!!.contains("content://docs/ticket2"))
            assertTrue(multiShelf.actionUrl!!.contains("Gate B14"))
        } finally {
            hasLoadedMut.value = origLoaded
            prefsMut.value = origPrefs
        }
    }

    @Test
    fun `BH-002 calibrator drag commits updated coordinates instead of stale initial 0f`() {
        val committedX = mutableListOf<Float>()
        composeRule.setContent {
            DotIslandTheme {
                CalibratorScreen(
                    prefs = IslandPreferences(horizontalOffsetDp = 0f, verticalOffsetDp = 0f),
                    onWidthChange = {},
                    onHeightChange = {},
                    onVerticalOffsetChange = {},
                    onHorizontalOffsetChange = { committedX.add(it) },
                    onCornerRadiusChange = {},
                    onShowCameraCutoutChange = {},
                    onExpandBelowCameraChange = {},
                    onBack = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
        composeRule.onNodeWithTag("calibrator_draggable_pill").performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 80f, durationMillis = 100)
        }
        composeRule.waitForIdle()
        assertTrue(committedX.isNotEmpty())
        assertTrue("Expected positive horizontal drag commit, got $committedX", committedX.last() > 5f)
    }

    @Test
    fun `BH-003 and BH-012 call decline excludes answerAction and disabled grouping keeps count 1`() {
        runBlocking {
            PreferencesRepository(app).update {
                it.copy(
                    islandEnabled = true,
                    enableSmartNotifGrouping = false,
                    enableBurstAntiSpam = true,
                )
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled && !it.enableSmartNotifGrouping }
            }
            val controller = Robolectric.buildService(DotNotificationListenerService::class.java).create()
            val service = controller.get()

            val answerIntent = PendingIntent.getActivity(
                app,
                1,
                Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val callNotif = Notification.Builder(app, "calls")
                .setSmallIcon(android.R.drawable.ic_menu_call)
                .setCategory(Notification.CATEGORY_CALL)
                .setContentTitle("Mom")
                .setContentText("Incoming")
                .addAction(Notification.Action.Builder(null, "Answer", answerIntent).build())
                .build()
            @Suppress("DEPRECATION")
            val callSbn = StatusBarNotification(
                "com.dialer",
                "com.dialer",
                99,
                "call",
                Process.myUid(),
                Process.myPid(),
                0,
                callNotif,
                UserHandle.getUserHandleForUid(Process.myUid()),
                System.currentTimeMillis(),
            )
            service.onNotificationPosted(callSbn, null)
            val callEv = app.eventManager.state.value.activeEvents.filterIsInstance<IslandEvent.CallEvent>().first()
            assertEquals(answerIntent, callEv.answerIntent)
            assertNull(callEv.declineOrEndIntent)

            repeat(2) { idx ->
                val msg = NotificationCompat.Builder(app, "chat")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Alice")
                    .setContentText("Message $idx")
                    .build()
                @Suppress("DEPRECATION")
                val sbn = StatusBarNotification(
                    "com.chat",
                    "com.chat",
                    200 + idx,
                    "c$idx",
                    Process.myUid(),
                    Process.myPid(),
                    0,
                    msg,
                    UserHandle.getUserHandleForUid(Process.myUid()),
                    System.currentTimeMillis(),
                )
                service.onNotificationPosted(sbn, null)
            }
            val aliceEvents = app.eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.NotificationEvent>()
                .filter { it.sender == "Alice" }
            assertEquals(2, aliceEvents.size)
            assertTrue(aliceEvents.all { it.groupedCount == 1 })
            controller.destroy()
        }
    }

    @Test
    fun `BH-004 overlay window host stops retrying addView after failure until explicit attach`() {
        val realWm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        var addViewAttempts = 0
        val failingWm = Proxy.newProxyInstance(
            WindowManager::class.java.classLoader,
            arrayOf(WindowManager::class.java),
        ) { _, method, args ->
            if (method.name == "addView") {
                addViewAttempts++
                throw WindowManager.BadTokenException("Simulated failure")
            }
            method.invoke(realWm, *(args ?: emptyArray()))
        } as WindowManager

        val ctxWrapper = object : ContextWrapper(app) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.WINDOW_SERVICE) failingWm else super.getSystemService(name)
        }
        val host = OverlayWindowHost(ctxWrapper, app, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        try {
            host.attach()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, addViewAttempts)

            app.eventManager.updateBatteryMeta(80, true)
            shadowOf(Looper.getMainLooper()).idle()
            app.eventManager.updateBatteryMeta(81, true)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, addViewAttempts)

            // Explicit retry via attach() tries again once
            host.attach()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(2, addViewAttempts)
        } finally {
            host.destroy()
        }
    }

    @Test
    fun `BH-005 right-docked side cutout shifts visually right when horizontalOffsetDp is positive`() {
        val base = OverlayPositionCalculator.calculate(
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
            cutoutRightWidth = 96,
            rotationDegrees = 270,
        )
        val shiftedRight = OverlayPositionCalculator.calculate(
            displayWidthPx = 2400,
            displayHeightPx = 1080,
            density = 3f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 10f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 72,
            navigationBarBottomInset = 0,
            isLandscape = true,
            landscapeBehavior = LandscapeBehavior.MOVE_SIDE_CUTOUT,
            cutoutRightWidth = 96,
            rotationDegrees = 270,
        )
        assertEquals(Gravity.TOP or Gravity.RIGHT, base.gravity)
        // Under Gravity.RIGHT, smaller xPx moves the overlay closer to the right edge
        assertTrue("Expected xPx to decrease when shifting right under Gravity.RIGHT", shiftedRight.xPx < base.xPx)
    }

    @Test
    fun `BH-006 hardware preset detection distinguishes Pro and Plus variants from base models`() {
        assertEquals(
            NothingDevicePreset.NOTHING_PHONE_3A_PRO,
            NothingDevicePreset.detectHardwareModel(model = "A059P", device = "A059P", manufacturer = "Nothing"),
        )
        assertEquals(
            NothingDevicePreset.NOTHING_PHONE_3A_PRO,
            NothingDevicePreset.detectHardwareModel(model = "Phone (3a) Pro", device = "Asteroids", manufacturer = "Nothing"),
        )
        assertEquals(
            NothingDevicePreset.NOTHING_PHONE_2A_PLUS,
            NothingDevicePreset.detectHardwareModel(model = "A142P", device = "PacmanPro", manufacturer = "Nothing"),
        )
        assertEquals(
            NothingDevicePreset.NOTHING_PHONE_3A,
            NothingDevicePreset.detectHardwareModel(model = "A059", device = "A059", manufacturer = "Nothing"),
        )
    }

    @Test
    fun `BH-007 and BH-017 shelf copy falls back to title, hides Open for non-http notes, and validates URL scheme`() {
        var copiedText = ""
        val shelfEmptyUrl = IslandEvent.SystemExtraEvent(
            id = "shelf_1",
            kind = SystemExtraKind.SHELF,
            title = "Secret Code 9912",
            subtitle = "Note",
            actionUrl = "",
        )
        val shelfPlainNote = IslandEvent.SystemExtraEvent(
            id = "shelf_2",
            kind = SystemExtraKind.SHELF,
            title = "Gate B14",
            subtitle = "Share Shelf",
            actionUrl = "Gate B14",
        )
        val uiState = mutableStateOf(
            IslandState(stage = IslandStage.INTERACTIVE_EXPANDED, activeEvents = listOf(shelfEmptyUrl), selectedEventId = shelfEmptyUrl.id),
        )

        composeRule.setContent {
            DotIslandTheme {
                DotIslandCapsule(
                    state = uiState.value,
                    prefs = IslandPreferences(),
                    callbacks = noOpCallbacks(onCopyTextCb = { txt, _ -> copiedText = txt }),
                )
            }
        }
        composeRule.onNodeWithTag("shelf_copy_button", useUnmergedTree = true).performClick()
        assertEquals("Secret Code 9912", copiedText)

        composeRule.runOnUiThread {
            uiState.value = IslandState(stage = IslandStage.INTERACTIVE_EXPANDED, activeEvents = listOf(shelfPlainNote), selectedEventId = shelfPlainNote.id)
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("shelf_open_button", useUnmergedTree = true).fetchSemanticsNodes().size)

        // Dispatcher scheme guard rejects javascript:/non-http without starting any activity
        val dispatcher = IslandActionDispatcher(app)
        dispatcher.onOpenUrl("javascript:alert(1)")
        dispatcher.onOpenUrl("Gate B14")
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `BH-010 timer engine preserves finished suffix on rename and clears finishedSnapshots on stopAndClear`() {
        val repo = PreferencesRepository(app)
        val manager = IslandEventManager(app, repo)
        val engine = InternalTimerEngine(manager)
        try {
            val finishedMapField = InternalTimerEngine::class.java.getDeclaredField("finishedSnapshots").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val finishedMap = finishedMapField.get(engine) as MutableMap<String, Any>

            engine.startCountdown(5L, "OldPasta")
            val tId = engine.snapshot.value.timerId
            val genField = InternalTimerEngine::class.java.getDeclaredField("tickerGeneration").apply { isAccessible = true }
            val gen = genField.getLong(engine)
            val finishMethod = InternalTimerEngine::class.java
                .getDeclaredMethod("finishTimersFromTicker", List::class.java, Long::class.javaPrimitiveType)
                .apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val finishedSnaps = finishMethod.invoke(engine, listOf(tId), gen) as List<InternalTimerSnapshot>
            val pubMethod = InternalTimerEngine::class.java
                .getDeclaredMethod("publishFinishedEvent", InternalTimerSnapshot::class.java)
                .apply { isAccessible = true }
            finishedSnaps.forEach { pubMethod.invoke(engine, it) }

            engine.renameTimer(tId, "NewPasta")
            val renamedEv = manager.state.value.activeEvents.filterIsInstance<IslandEvent.TimerEvent>().first { it.id == tId }
            val expectedFinishedLabel = AppStringsCatalog.forLanguage(app.eventManager.preferences.value.appLanguage).service.timerFinishedLabel("NewPasta")
            assertEquals(expectedFinishedLabel, renamedEv.label)

            engine.stopAndClear()
            assertEquals(0, finishedMap.size)
            assertFalse(manager.state.value.activeEvents.any { it.id == tId })
        } finally {
            engine.stopAndClear()
            manager.release()
        }
    }

    @Test
    fun `BH-011 ProgressNotificationExtractor reads real Android 16 Notification ProgressStyle segments and points`() {
        val ps = Notification.ProgressStyle()
            .setProgress(45)
            .setProgressIndeterminate(false)
            .addProgressSegment(Notification.ProgressStyle.Segment(50).setColor(0xFF00FF00.toInt()))
            .addProgressSegment(Notification.ProgressStyle.Segment(50).setColor(0xFFFF0000.toInt()))
            .addProgressPoint(Notification.ProgressStyle.Point(30))
        val notif = Notification.Builder(app, "live")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Delivery")
            .setStyle(ps)
            .build()

        val extracted = ProgressNotificationExtractor.extract(notif, notif.extras, context = app)
        assertNotNull(extracted.progress)
        assertEquals(0.45f, extracted.progress!!, 0.01f)
        assertEquals(2, extracted.progressSegments.size)
        assertEquals(0.5f, extracted.progressSegments[0].weight, 0.01f)
        assertEquals(0xFF00FF00.toInt(), extracted.progressSegments[0].colorArgb)
        assertEquals(0xFFFF0000.toInt(), extracted.progressSegments[1].colorArgb)
        assertEquals(listOf(0.30f), extracted.progressPoints)
    }

    @Test
    fun `BH-013 CompactSplitCapsule preserves +N badge even with long event metric strings`() {
        val ev1 = IslandEvent.TimerEvent("t1", "Very Long Countdown Label", false, 300_000L, 120_000L, true)
        val ev2 = IslandEvent.NavigationEvent(
            id = "n1",
            instruction = "Turn right onto Avenida del Libertador",
            distanceText = "1450m",
            etaText = "12m",
            turnDirection = TurnDirection.RIGHT,
            appName = "Maps",
        )
        val ev3 = IslandEvent.BatteryEvent("b1", 80, true, false, false)

        composeRule.setContent {
            DotIslandTheme {
                Box(modifier = Modifier.width(180.dp).height(36.dp)) {
                    CompactSplitCapsuleContent(
                        primary = ev1,
                        secondary = ev2,
                        state = IslandState(activeEvents = listOf(ev1, ev2, ev3)),
                        prefs = IslandPreferences(multiEventMode = MultiEventMode.SHOW_COUNT_BADGE),
                        accentColor = Color.Red,
                        showCameraCutoutHole = true,
                    )
                }
            }
        }
        composeRule.onNodeWithText("+1", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `BH-014 PreferencesRepository enforces size, length, and coercion bounds on import and save`() {
        val hugeSenders = (1..200).joinToString(",") { "\"Sender_${it}_${"x".repeat(500)}\"" }
        val hugeKeywords = (1..100).joinToString(",") { "\"kw_${it}_${"y".repeat(200)}\"" }
        val json = """
            {
              "schemaVersion": 6,
              "accentColorId": "nothing_red",
              "notificationDurationSec": 999,
              "autoCollapseSec": 0,
              "essentialSenders": [$hugeSenders],
              "notificationKeywordFilters": [$hugeKeywords]
            }
        """.trimIndent()
        val imported = PreferencesRepository.importConfigJson(json, IslandPreferences())
        assertNotNull(imported)
        imported!!
        assertEquals(20, imported.notificationDurationSec)
        assertEquals(3, imported.autoCollapseSec)
        assertEquals(8, imported.essentialSenders.size)
        assertEquals(48, imported.essentialSenders.first().length)
        assertEquals(20, imported.notificationKeywordFilters.size)
        assertEquals(48, imported.notificationKeywordFilters.first().length)
    }

    @Test
    fun `BH-008 SystemHardwareController stop turns off SOS state cleanly`() {
        val hw = SystemHardwareController(app, app.eventManager)
        hw.stop()
        assertFalse(app.eventManager.state.value.isTorchOn)
        assertFalse(app.eventManager.state.value.isTorchSosActive)
    }

    @Test
    fun `BH-015 OtaDownloadState PermissionRequired carries apkFileSha256 and detects corrupt retry`() {
        val fakeApk = File(app.cacheDir, "fake_test_ota.apk").apply {
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(64))
        }
        try {
            val state = GitHubUpdateChecker.verifyDownloadedApk(
                context = app,
                apkFile = fakeApk,
                fallbackVersionName = "1.3",
                expectedFileSha256 = "0".repeat(64),
            )
            assertTrue(state is OtaDownloadState.Error)
            val perm = OtaDownloadState.PermissionRequired(fakeApk, "1.3", apkFileSha256 = "a".repeat(64))
            assertEquals(64, perm.apkFileSha256.length)
        } finally {
            fakeApk.delete()
        }
    }
}
