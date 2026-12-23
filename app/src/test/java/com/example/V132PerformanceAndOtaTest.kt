package com.example

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.IslandEventManager
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.SigningCertOrigin
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.NetworkSpeedSnapshot
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.screens.DotIslandApp
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.DotIslandTheme
import com.example.ui.viewmodel.DotIslandViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
@Config(sdk = [36])
class V132PerformanceAndOtaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val app: DotIslandApplication
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun resetPrefsBefore() = runBlocking {
        app.preferencesRepository.update { IslandPreferences() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun cleanUpAfter() = runBlocking {
        app.timerEngine.stopAndClear()
        app.eventManager.clearDemoEvents()
        app.eventManager.clearRecentNotifications()
        app.preferencesRepository.update { IslandPreferences() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `signing cert classifier distinguishes canonical GitHub OTA key from external key`() {
        val canonicalLower = GitHubUpdateChecker.CANONICAL_GITHUB_OTA_CERT_SHA256.lowercase()
        val canonicalColons = canonicalLower.chunked(2).joinToString(":")
        assertEquals(
            SigningCertOrigin.GITHUB_OTA_COMPATIBLE,
            GitHubUpdateChecker.classifySigningCert(canonicalLower),
        )
        assertEquals(
            SigningCertOrigin.GITHUB_OTA_COMPATIBLE,
            GitHubUpdateChecker.classifySigningCert(canonicalColons),
        )
        assertEquals(
            SigningCertOrigin.EXTERNAL_KEY,
            GitHubUpdateChecker.classifySigningCert("8F7442B92550AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),
        )
        assertEquals(SigningCertOrigin.UNKNOWN, GitHubUpdateChecker.classifySigningCert(null))
        assertEquals(SigningCertOrigin.UNKNOWN, GitHubUpdateChecker.classifySigningCert(""))

        val formatted = GitHubUpdateChecker.formatSha256Colon(GitHubUpdateChecker.CANONICAL_GITHUB_OTA_CERT_SHA256)
        assertTrue(formatted.contains(":"))
        assertEquals(64, formatted.replace(":", "").length)
    }

    @Test
    fun `release notes parser separates APK SHA-256 and Signing Cert SHA-256`() {
        val apkDigest = "1111111111111111111111111111111111111111111111111111111111111111"
        val certDigest = GitHubUpdateChecker.CANONICAL_GITHUB_OTA_CERT_SHA256
        val notes = """
            ### Checksums & Verification
            - **APK File:** `DotIsland-v1.3.2.apk`
            - **APK SHA-256:** `$apkDigest`
            - **Signing Mode:** Consistent repository debug.keystore.base64
            - **Signing Cert SHA-256:** `$certDigest`
        """.trimIndent()

        assertEquals(apkDigest, GitHubUpdateChecker.extractSha256FromText(notes))
        assertEquals(certDigest, GitHubUpdateChecker.extractSigningCertSha256FromText(notes))
        assertNull(GitHubUpdateChecker.extractSigningCertSha256FromText("APK SHA-256: $apkDigest"))
    }

    @Test
    fun `audio visualizer updates isolate dedicated flow without mutating main IslandState`() {
        val manager = IslandEventManager(app, app.preferencesRepository)
        try {
            val initialState = manager.state.value
            val activeBands = listOf(0.2f, 0.55f, 0.8f, 0.4f, 0.6f, 0.3f)

            manager.updateAudioVisualizerBands(activeBands)
            assertEquals(activeBands, manager.audioVisualizerBandsFlow.value)
            assertEquals(initialState, manager.state.value)

            // Small jitter clears cleanly when empty
            manager.updateAudioVisualizerBands(emptyList())
            assertTrue(manager.audioVisualizerBandsFlow.value.isEmpty())
        } finally {
            manager.release()
        }
    }

    @Test
    fun `network speed monitor updates deduplicate identical snapshots cleanly`() {
        val manager = IslandEventManager(app, app.preferencesRepository)
        try {
            val first = NetworkSpeedSnapshot(rxBytesPerSec = 42_000L, txBytesPerSec = 8_000L, isConnected = true)
            val duplicate = NetworkSpeedSnapshot(rxBytesPerSec = 42_000L, txBytesPerSec = 8_000L, isConnected = true)
            val changed = NetworkSpeedSnapshot(rxBytesPerSec = 95_000L, txBytesPerSec = 12_000L, isConnected = true)

            manager.updateNetworkSpeed(first)
            val stateAfterFirst = manager.state.value
            assertEquals(first, stateAfterFirst.networkSpeed)

            manager.updateNetworkSpeed(duplicate)
            val stateAfterDuplicate = manager.state.value
            assertTrue(
                "Duplicate network snapshot should return the exact same IslandState reference",
                stateAfterFirst === stateAfterDuplicate,
            )

            manager.updateNetworkSpeed(changed)
            assertNotEquals(stateAfterFirst, manager.state.value)
            assertEquals(changed, manager.state.value.networkSpeed)
        } finally {
            manager.release()
        }
    }

    @Test
    fun `onboarding step 0 exposes Restore JSON Backup action and status banner`() {
        composeRule.setContent {
            DotIslandTheme(language = AppLanguage.ENGLISH) {
                OnboardingScreen(
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = false,
                        accessibilityGranted = false,
                        notificationListenerGranted = false,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = false,
                    ),
                    selectedLanguage = AppLanguage.ENGLISH,
                    onRefreshPermissions = {},
                    onComplete = {},
                    configTransferStatus = "Backup applied",
                )
            }
        }

        composeRule.onNodeWithTag("btn_onboarding_restore_json").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_restore_status").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `welcome feedback dialog shows once for existing user then never again after dismiss`() {
        runBlocking {
            app.preferencesRepository.update {
                it.copy(
                    onboardingCompleted = true,
                    hasShownWelcomeFeedbackPrompt = false,
                    autoCheckUpdates = false,
                )
            }
        }

        val firstVm = DotIslandViewModel(app)
        composeRule.setContent {
            DotIslandApp(viewModel = firstVm)
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("post_update_feedback_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("post_update_feedback_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_post_update_feedback_dismiss").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            firstVm.preferences.value.hasShownWelcomeFeedbackPrompt &&
                !firstVm.showPostUpdateFeedbackDialog.value
        }

        // Pump MainLooper while DataStore flushes to disk before opening a fresh session
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            app.eventManager.preferences.value.hasShownWelcomeFeedbackPrompt
        }

        // Second session after dismissal must NOT show welcome prompt again
        val secondVm = DotIslandViewModel(app)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            shadowOf(Looper.getMainLooper()).idle()
            secondVm.preferences.value.hasShownWelcomeFeedbackPrompt
        }
        assertFalse(secondVm.showPostUpdateFeedbackDialog.value)
    }

    @Test
    fun `all 6 languages define complete release strings and subtitles`() {
        AppLanguage.entries.forEach { lang ->
            val strings = AppStringsCatalog.forLanguage(lang)
            assertTrue("${lang.code} headerSubtitle must include v1.4", strings.home.headerSubtitle.contains("v1.4"))
            assertTrue("${lang.code} guideTrailing must include v1.4", strings.lab.guideTrailing.contains("v1.4"))
            assertTrue(strings.onboarding.restoreJsonBtn.isNotBlank())
            assertTrue(strings.onboarding.restoreJsonDesc.isNotBlank())
            assertTrue(strings.system.certCopyBtn.isNotBlank())
            assertTrue(strings.system.certCompatGithubBadge.isNotBlank())
            assertTrue(strings.system.welcomeFeedbackTitle.isNotBlank())
            assertTrue(strings.system.welcomeFeedbackBody.isNotBlank())
            assertTrue(strings.ota.dialogBackupAndSaveBtn.isNotBlank())
            assertTrue(strings.ota.preDownloadMismatchWarn("89D269D9", "8F7442B9").isNotBlank())
        }
    }
}
