package com.example

import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.OtaDownloadState
import com.example.core.system.UpdateCheckResult
import com.example.overlay.DotIslandAccessibilityService
import com.example.ui.screens.OtaUpdatePromptDialog
import com.example.ui.theme.DotIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V131StabilityHotfixTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val app: DotIslandApplication
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `normal full-screen Android activities do not trigger fullscreen capsule suppression`() {
        val controller = Robolectric.buildService(DotIslandAccessibilityService::class.java).create()
        val service = controller.get()
        try {
            val chromeEvent = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
                packageName = "com.android.chrome"
                className = "org.chromium.chrome.browser.ChromeTabbedActivity"
                isFullScreen = true
            }
            service.onAccessibilityEvent(chromeEvent)
            assertEquals("com.android.chrome", app.eventManager.state.value.foregroundPackage)
            assertFalse(app.eventManager.state.value.isFullscreenMediaOrGame)

            val whatsappEvent = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
                packageName = "com.whatsapp"
                className = "com.whatsapp.HomeActivity"
                isFullScreen = true
            }
            service.onAccessibilityEvent(whatsappEvent)
            assertEquals("com.whatsapp", app.eventManager.state.value.foregroundPackage)
            assertFalse(app.eventManager.state.value.isFullscreenMediaOrGame)
        } finally {
            app.eventManager.setFullscreenMediaOrGame(false)
            controller.destroy()
        }
    }

    @Test
    fun `transient dialogs popups and splash windows do not hijack foreground package or toggle fullscreen`() {
        assertNull(
            DotIslandAccessibilityService.classifyWindowEvent(
                pkg = "com.whatsapp",
                className = "android.app.AlertDialog",
                packageNameSelf = app.packageName,
            ),
        )
        assertNull(
            DotIslandAccessibilityService.classifyWindowEvent(
                pkg = "com.whatsapp",
                className = "android.widget.PopupWindow",
                packageNameSelf = app.packageName,
            ),
        )
        assertNull(
            DotIslandAccessibilityService.classifyWindowEvent(
                pkg = "com.whatsapp",
                className = "android.window.SplashScreenView",
                packageNameSelf = app.packageName,
            ),
        )
        assertNull(
            DotIslandAccessibilityService.classifyWindowEvent(
                pkg = "android",
                className = "com.android.internal.app.ResolverActivity",
                packageNameSelf = app.packageName,
            ),
        )
    }

    @Test
    fun `genuine PiP and dedicated game activities suppress capsule and reset cleanly on launcher return`() {
        val pipClass = DotIslandAccessibilityService.classifyWindowEvent(
            pkg = "com.google.android.youtube",
            className = "com.android.wm.shell.pip.PipMenuActivity",
            packageNameSelf = app.packageName,
        )
        assertNotNull(pipClass)
        assertTrue(pipClass!!.isFullscreenMediaOrGame)

        val gameClass = DotIslandAccessibilityService.classifyWindowEvent(
            pkg = "com.example.game",
            className = "com.unity3d.player.UnityPlayerActivity",
            packageNameSelf = app.packageName,
        )
        assertNotNull(gameClass)
        assertTrue(gameClass!!.isFullscreenMediaOrGame)

        // Note: regular classes containing substring "pip" (like PipeActivity) must NOT false-match PiP
        val falsePipClass = DotIslandAccessibilityService.classifyWindowEvent(
            pkg = "com.example.work",
            className = "com.example.work.PipelineActivity",
            packageNameSelf = app.packageName,
        )
        assertNotNull(falsePipClass)
        assertFalse(falsePipClass!!.isFullscreenMediaOrGame)

        val homeClass = DotIslandAccessibilityService.classifyWindowEvent(
            pkg = "com.nothing.launcher",
            className = "com.nothing.launcher.Launcher",
            packageNameSelf = app.packageName,
        )
        assertNotNull(homeClass)
        assertFalse(homeClass!!.isFullscreenMediaOrGame)
    }

    @Test
    fun `signature mismatch dialog exposes Save to Downloads, Share, Uninstall, and Try Installer actions`() {
        val fakeApk = File(app.cacheDir, "DotIsland-v1.3.1-test.apk").apply { writeBytes(ByteArray(256)) }
        var saved = false
        var shared = false
        var uninstalled = false
        var triedInstaller = false
        try {
            val update = UpdateCheckResult.UpdateAvailable(
                latestVersion = "1.3.1",
                releaseUrl = "https://github.com/Dragon56YT/Dot-Island/releases/tag/v1.3.1",
                releaseNotes = "Hotfix v1.3.1",
            )
            val mismatch = OtaDownloadState.SignatureMismatch(
                apkCertSha256 = "89D269D95F9C",
                installedCertSha256 = "112233445566",
                detailMessage = "Signature differs",
                apkFile = fakeApk,
                versionName = "1.3.1",
                apkFileSha256 = "F".repeat(64),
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
                        onSaveApkToDownloads = { _, _ -> saved = true },
                        onShareApk = { _, _ -> shared = true },
                        onUninstallCurrentApp = { uninstalled = true },
                        onForceInstallApk = { triedInstaller = true },
                    )
                }
            }

            composeRule.onNodeWithTag("ota_dialog_save_apk").performScrollTo().performClick()
            composeRule.onNodeWithTag("ota_dialog_share_apk").performScrollTo().performClick()
            composeRule.onNodeWithTag("ota_dialog_uninstall_app").performScrollTo().performClick()
            composeRule.onNodeWithTag("ota_dialog_force_install").performScrollTo().performClick()
            assertTrue(saved)
            assertTrue(shared)
            assertTrue(uninstalled)
            assertTrue(triedInstaller)
        } finally {
            fakeApk.delete()
        }
    }

    @Test
    fun `launchAppUninstall dispatches ACTION_DELETE for installed package`() {
        val ok = GitHubUpdateChecker.launchAppUninstall(app)
        assertTrue(ok)
        val launched = shadowOf(app).nextStartedActivity
        assertNotNull(launched)
        assertEquals(Intent.ACTION_DELETE, launched.action)
        assertEquals("package:${app.packageName}", launched.dataString)
    }
}
