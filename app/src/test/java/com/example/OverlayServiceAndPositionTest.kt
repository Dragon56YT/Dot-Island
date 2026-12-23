package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.IslandStage
import com.example.overlay.DotIslandOverlayService
import com.example.overlay.OverlayPositionCalculator
import com.example.overlay.OverlayWindowHost
import com.example.ui.viewmodel.DotIslandViewModel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OverlayServiceAndPositionTest {

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        app.eventManager.clearDemoEvents()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenInteractive(false)
        runBlocking {
            app.preferencesRepository.update { IslandPreferences(islandEnabled = true) }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled }
            }
        }
    }

    @After
    fun tearDown() {
        ShadowSettings.setCanDrawOverlays(false)
        runBlocking {
            app.preferencesRepository.update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun `overlay service stops safely without lifecycle crash when overlay permission is missing`() {
        ShadowSettings.setCanDrawOverlays(false)

        val controller = Robolectric.buildService(DotIslandOverlayService::class.java)
            .create()
            .startCommand(0, 0)
            .destroy()

        assertTrue(shadowOf(controller.get()).isStoppedBySelf)
    }

    @Test
    fun `overlay service attaches single window, handles repeated starts, ACTION_OUTSIDE collapse, and clean destroy`() {
        ShadowSettings.setCanDrawOverlays(true)

        val controller = Robolectric.buildService(DotIslandOverlayService::class.java)
            .create()
            .startCommand(0, 0)
        val service = controller.get()

        // Repeated startCommand calls must NOT attach duplicate overlay windows
        controller.startCommand(0, 1)
        controller.startCommand(0, 2)

        val wm = service.getSystemService(Context.WINDOW_SERVICE)
        val initialViewCount = getWindowViewCount(wm)
        assertEquals(1, initialViewCount)

        // Expand stage and verify ACTION_OUTSIDE collapses back to COMPACT
        app.eventManager.setStage(IslandStage.INTERACTIVE_EXPANDED, scheduleCollapse = false)
        assertEquals(IslandStage.INTERACTIVE_EXPANDED, app.eventManager.state.value.stage)

        val attachedView = getFirstAttachedView(wm)
        assertTrue(attachedView != null)
        val outsideEvent = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_OUTSIDE, 50f, 500f, 0)
        attachedView?.dispatchTouchEvent(outsideEvent)
        outsideEvent.recycle()
        assertEquals(IslandStage.COMPACT, app.eventManager.state.value.stage)

        // ACTION_REATTACH_OVERLAY must replace cleanly without accumulating windows
        val reattachIntent = Intent(app, DotIslandOverlayService::class.java).apply {
            action = DotIslandOverlayService.ACTION_REATTACH_OVERLAY
        }
        service.onStartCommand(reattachIntent, 0, 3)
        assertEquals(1, getWindowViewCount(wm))

        // Configuration change to landscape should keep service healthy
        val landscapeConfig = Configuration(service.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
        }
        service.onConfigurationChanged(landscapeConfig)

        // ACTION_STOP_OVERLAY triggers clean self-stop and destroy removes view
        val stopIntent = Intent(app, DotIslandOverlayService::class.java).apply {
            action = DotIslandOverlayService.ACTION_STOP_OVERLAY
        }
        service.onStartCommand(stopIntent, 0, 4)
        assertTrue(shadowOf(service).isStoppedBySelf)

        controller.destroy()
        assertEquals(0, getWindowViewCount(wm))
    }

    @Test
    fun `accessibility overlay host attaches single window and detaches cleanly without duplicates`() {
        val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
        val host = OverlayWindowHost(
            serviceContext = service,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        )
        val wm = service.getSystemService(Context.WINDOW_SERVICE)

        host.attach()
        host.attach() // Idempotent attach must never duplicate windows
        assertTrue(host.isAttached)
        assertEquals(1, getWindowViewCount(wm))

        host.reattach()
        assertEquals(1, getWindowViewCount(wm))

        host.destroy()
        assertFalse(host.isAttached)
        assertEquals(0, getWindowViewCount(wm))
    }

    @Test
    fun `application arbitrates cleanly between accessibility and standard overlay modes`() {
        ShadowSettings.setCanDrawOverlays(true)
        assertFalse(app.shouldUseAccessibilityHost(enabled = true, mode = OverlayRenderMode.AUTO_HYBRID))
        assertTrue(app.shouldRunStandardOverlayService())

        assertFalse(app.shouldUseAccessibilityHost(enabled = false, mode = OverlayRenderMode.ACCESSIBILITY_TOP))
    }

    @Test
    fun `position calculator aligns with portrait punch hole cutout across densities`() {
        // Nothing Phone (3a) style xxhdpi (density = 3.0) with centered top punch hole
        val result = OverlayPositionCalculator.calculate(
            displayWidthPx = 1080,
            displayHeightPx = 2400,
            density = 3.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = 66,
            cutoutTopRectCenterX = 540,
            cutoutTopRectHeight = 90,
            safeInsetTop = 111,
            statusBarTopInset = 111,
            navigationBarBottomInset = 72,
            isLandscape = false,
        )

        // Pill height = 36 * 3 = 108px -> centered around 66 -> 66 - 54 = 12px (min margin 4 * 3 = 12px)
        assertEquals(12, result.yPx)
        assertEquals(0, result.xPx)
        assertTrue(result.maxAvailableWidthDp in 340f..360f)
        assertTrue(result.maxAvailableHeightDp >= 300f)

        // When anchorBelowStatusBar=true, even on a punch-hole screen it anchors cleanly below statusBarTopInset
        val belowBarResult = OverlayPositionCalculator.calculate(
            displayWidthPx = 1080,
            displayHeightPx = 2400,
            density = 3.0f,
            verticalOffsetDp = -12f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = 66,
            cutoutTopRectCenterX = 540,
            cutoutTopRectHeight = 90,
            safeInsetTop = 111,
            statusBarTopInset = 111,
            navigationBarBottomInset = 72,
            isLandscape = false,
            anchorBelowStatusBar = true,
        )
        assertTrue(belowBarResult.yPx > 111)

        // Expanded panel with expandBelowCamera=true drops cleanly below the front camera punch hole
        val expandedBelowCamera = OverlayPositionCalculator.calculate(
            displayWidthPx = 1080,
            displayHeightPx = 2400,
            density = 3.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = 66,
            cutoutTopRectCenterX = 540,
            cutoutTopRectHeight = 90,
            cutoutTopRectBottom = 111,
            safeInsetTop = 111,
            statusBarTopInset = 111,
            navigationBarBottomInset = 72,
            isLandscape = false,
            isExpanded = true,
            expandBelowCamera = true,
        )
        assertTrue(expandedBelowCamera.yPx >= 111 + (6f * 3f).toInt())

        // With expandBelowCamera=false it remains aligned around the compact camera Y
        val expandedOverCamera = OverlayPositionCalculator.calculate(
            displayWidthPx = 1080,
            displayHeightPx = 2400,
            density = 3.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = 66,
            cutoutTopRectCenterX = 540,
            cutoutTopRectHeight = 90,
            cutoutTopRectBottom = 111,
            safeInsetTop = 111,
            statusBarTopInset = 111,
            navigationBarBottomInset = 72,
            isLandscape = false,
            isExpanded = true,
            expandBelowCamera = false,
        )
        assertEquals(12, expandedOverCamera.yPx)
    }

    @Test
    fun `position calculator clears status bar when no cutout exists and adapts in landscape`() {
        // Device without top cutout (e.g. tablet or bezel device)
        val noCutoutResult = OverlayPositionCalculator.calculate(
            displayWidthPx = 1080,
            displayHeightPx = 1920,
            density = 2.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 0f,
            compactHeightDp = 36f,
            cutoutTopRectCenterY = null,
            cutoutTopRectCenterX = null,
            cutoutTopRectHeight = 0,
            safeInsetTop = 0,
            statusBarTopInset = 48,
            navigationBarBottomInset = 96,
            isLandscape = false,
        )
        // Must sit below status bar (48 + 4*2 = 56px) so it does not cover status icons
        assertEquals(56, noCutoutResult.yPx)

        // Compact landscape phone (width 800dp, height 360dp at density 2.0)
        val landscapeResult = OverlayPositionCalculator.calculate(
            displayWidthPx = 1600,
            displayHeightPx = 720,
            density = 2.0f,
            verticalOffsetDp = 0f,
            horizontalOffsetDp = 999f, // Extreme horizontal offset should clamp safely
            compactHeightDp = 36f,
            cutoutTopRectCenterY = 66,
            cutoutTopRectCenterX = 200,
            cutoutTopRectHeight = 90,
            safeInsetTop = 0,
            statusBarTopInset = 48,
            navigationBarBottomInset = 0,
            isLandscape = true,
        )

        // Landscape ignores portrait cutout X/Y and clamps X to <= displayWidthPx / 6
        assertEquals(56, landscapeResult.yPx)
        assertTrue(landscapeResult.xPx <= 1600 / 6)
        // Height in landscape must clamp below screen height so full panel doesn't overflow off bottom
        assertTrue(landscapeResult.maxAvailableHeightDp < 340f)
    }

    private fun getWindowViewCount(wm: Any): Int {
        val shadow = runCatching {
            val clazz = Class.forName("org.robolectric.shadows.ShadowWindowManagerImpl")
            val m = wm::class.java
            shadowOf(wm as WindowManager)
        }.getOrNull()
        if (shadow != null) {
            val viewsField = runCatching {
                shadow.javaClass.getMethod("getViews").invoke(shadow) as? List<*>
            }.getOrNull()
            if (viewsField != null) return viewsField.size
        }
        return 0
    }

    private fun getFirstAttachedView(wm: Any): View? {
        val shadow = shadowOf(wm as WindowManager)
        val views = runCatching {
            shadow.javaClass.getMethod("getViews").invoke(shadow) as? List<*>
        }.getOrNull()
        return views?.firstOrNull() as? View
    }

    @Test
    fun `accessibility overlay ignores unreliable statusBars WindowInsets bounces while standard overlay debounces real fullscreen transitions`() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
        app.eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
        val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
        val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val a11yHost = OverlayWindowHost(
            serviceContext = service,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        )
        val statusBarHidden = WindowInsets.Builder()
            .setVisible(WindowInsets.Type.statusBars(), false)
            .build()
        val statusBarVisible = WindowInsets.Builder()
            .setVisible(WindowInsets.Type.statusBars(), true)
            .build()
        try {
            a11yHost.attach()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(View.VISIBLE, a11yHost.currentViewVisibility)

            val attachedA11yView = getFirstAttachedView(wm)!!
            // Even if statusBarVisible transiently bounces true -> false on TYPE_ACCESSIBILITY_OVERLAY, capsule must remain visible
            attachedA11yView.dispatchApplyWindowInsets(statusBarVisible)
            shadowOf(Looper.getMainLooper()).idle()
            attachedA11yView.dispatchApplyWindowInsets(statusBarHidden)
            shadowOf(Looper.getMainLooper()).idleFor(400, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(View.VISIBLE, a11yHost.currentViewVisibility)
        } finally {
            a11yHost.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }

        val stdHost = OverlayWindowHost(
            serviceContext = service,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        )
        try {
            stdHost.attach()
            shadowOf(Looper.getMainLooper()).idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            val attachedStdView = getFirstAttachedView(wm)!!

            attachedStdView.dispatchApplyWindowInsets(statusBarVisible)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(View.VISIBLE, stdHost.currentViewVisibility)

            // Transient brief statusBars=false pulse (<320ms) must NOT flicker capsule invisible
            attachedStdView.dispatchApplyWindowInsets(statusBarHidden)
            shadowOf(Looper.getMainLooper()).idleFor(100, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(View.VISIBLE, stdHost.currentViewVisibility)

            // Sustained statusBars=false (>320ms) hides capsule cleanly; returning true restores immediately
            shadowOf(Looper.getMainLooper()).idleFor(300, java.util.concurrent.TimeUnit.MILLISECONDS)
            assertEquals(View.INVISIBLE, stdHost.currentViewVisibility)

            attachedStdView.dispatchApplyWindowInsets(statusBarVisible)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(View.VISIBLE, stdHost.currentViewVisibility)
        } finally {
            stdHost.destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `viewmodel auto-enables island after permissions granted and restartOverlayService activates when ready`() {
        ShadowSettings.setCanDrawOverlays(false)
        runBlocking {
            app.preferencesRepository.update { it.copy(islandEnabled = false) }
            withTimeout(5_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        val viewModel = DotIslandViewModel(app)

        viewModel.requestActivationAfterPermissions()
        ShadowSettings.setCanDrawOverlays(true)
        viewModel.refreshPermissions()

        val deadline1 = System.currentTimeMillis() + 5_000L
        while (!app.eventManager.preferences.value.islandEnabled && System.currentTimeMillis() < deadline1) {
            shadowOf(Looper.getMainLooper()).idleFor(25, TimeUnit.MILLISECONDS)
            Thread.sleep(25)
        }
        assertTrue(app.eventManager.preferences.value.islandEnabled)

        runBlocking {
            app.preferencesRepository.update { it.copy(islandEnabled = false) }
            withTimeout(5_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }

        viewModel.restartOverlayService()
        val deadline2 = System.currentTimeMillis() + 5_000L
        while (!app.eventManager.preferences.value.islandEnabled && System.currentTimeMillis() < deadline2) {
            shadowOf(Looper.getMainLooper()).idleFor(25, TimeUnit.MILLISECONDS)
            Thread.sleep(25)
        }
        assertTrue(app.eventManager.preferences.value.islandEnabled)
    }
}
