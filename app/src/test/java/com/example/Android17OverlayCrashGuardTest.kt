package com.example

import android.app.Application
import android.os.Looper
import android.view.WindowManager
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.PermissionStatusSnapshot
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.overlay.DotIslandAccessibilityService
import com.example.overlay.DotIslandOverlayService
import com.example.overlay.OverlayWindowHost
import com.example.ui.island.computeMilestoneMarkerX
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Android17OverlayCrashGuardTest {

    private lateinit var app: DotIslandApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as DotIslandApplication
        app.eventManager.clearDemoEvents()
        app.eventManager.collapseToCompact()
        app.eventManager.setScreenInteractive(false)
        runBlocking {
            app.preferencesRepository.update {
                IslandPreferences(
                    islandEnabled = true,
                    overlayRenderMode = OverlayRenderMode.AUTO_HYBRID,
                    hideWhenIdle = false,
                )
            }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { it.islandEnabled && !it.hideWhenIdle }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        runBlocking {
            app.preferencesRepository.update { IslandPreferences() }
            withTimeout(10_000L) {
                app.eventManager.preferences.first { !it.islandEnabled }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `refreshOverlayHostStatus reports WAITING_ACCESSIBILITY_BIND when AUTO_HYBRID has a11y granted but unbound and no standard overlay attached`() {
        assertFalse(DotIslandAccessibilityService.isRunning)
        assertNull(DotIslandOverlayService.instance)

        val permissions = PermissionStatusSnapshot(
            overlayGranted = true,
            accessibilityGranted = true,
            notificationListenerGranted = true,
            postNotificationsGranted = true,
            bluetoothConnectGranted = true,
            recordAudioGranted = true,
            writeSettingsGranted = true,
            dndPolicyGranted = true,
        )

        app.refreshOverlayHostStatus(
            enabled = true,
            mode = OverlayRenderMode.AUTO_HYBRID,
            permissions = permissions,
        )

        assertEquals(OverlayHostStatus.WAITING_ACCESSIBILITY_BIND, app.overlayHostStatus.value)
        assertNull(app.overlayHostError.value)
    }

    @Test
    fun `refreshOverlayHostStatus reports STOPPED instead of ACTIVE_STANDARD when BELOW_STATUS_BAR has no attached overlay`() {
        assertNull(DotIslandOverlayService.instance)

        val permissions = PermissionStatusSnapshot(
            overlayGranted = true,
            accessibilityGranted = false,
            notificationListenerGranted = true,
            postNotificationsGranted = true,
            bluetoothConnectGranted = true,
            recordAudioGranted = true,
        )

        app.refreshOverlayHostStatus(
            enabled = true,
            mode = OverlayRenderMode.BELOW_STATUS_BAR,
            permissions = permissions,
        )

        assertEquals(OverlayHostStatus.STOPPED, app.overlayHostStatus.value)
        assertNull(app.overlayHostError.value)
    }

    @Test
    fun `reportOverlayHostAttachError surfaces ATTACH_ERROR with reason`() {
        app.reportOverlayHostAttachError("ForegroundServiceStartNotAllowedException")

        assertEquals(OverlayHostStatus.ATTACH_ERROR, app.overlayHostStatus.value)
        assertEquals("ForegroundServiceStartNotAllowedException", app.overlayHostError.value)
    }

    @Test
    fun `overlay window host detaches cleanly before lifecycle transitions to DESTROYED`() {
        val service = Robolectric.buildService(DotIslandOverlayService::class.java).get()
        val host = OverlayWindowHost(
            serviceContext = service,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        )

        host.attach()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(host.isAttached)
        assertEquals(Lifecycle.State.RESUMED, host.lifecycle.currentState)

        host.destroy()
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(host.isAttached)
        assertEquals(Lifecycle.State.DESTROYED, host.lifecycle.currentState)
    }

    @Test
    fun `computeMilestoneMarkerX handles narrow zero and non-finite inputs without throwing`() {
        assertEquals(0f, computeMilestoneMarkerX(0.5f, trackWidthPx = 0f, markerRadiusPx = 4f), 0.001f)
        assertEquals(0f, computeMilestoneMarkerX(0.5f, trackWidthPx = -10f, markerRadiusPx = 4f), 0.001f)
        assertEquals(3f, computeMilestoneMarkerX(0.8f, trackWidthPx = 6f, markerRadiusPx = 4f), 0.001f)
        assertEquals(4f, computeMilestoneMarkerX(0f, trackWidthPx = 100f, markerRadiusPx = 4f), 0.001f)
        assertEquals(96f, computeMilestoneMarkerX(1f, trackWidthPx = 100f, markerRadiusPx = 4f), 0.001f)
        assertEquals(4f, computeMilestoneMarkerX(Float.NaN, trackWidthPx = 100f, markerRadiusPx = 4f), 0.001f)
        assertEquals(0f, computeMilestoneMarkerX(0.5f, trackWidthPx = Float.NaN, markerRadiusPx = 4f), 0.001f)
        assertEquals(50f, computeMilestoneMarkerX(0.5f, trackWidthPx = 100f, markerRadiusPx = Float.NaN), 0.001f)
    }
}
