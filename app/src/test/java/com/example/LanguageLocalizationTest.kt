package com.example

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.system.PermissionStatusSnapshot
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.PreferencesRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.i18n.AppStringsEn
import com.example.ui.i18n.AppStringsEs
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.theme.DotIslandTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageLocalizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `defaults use American English, Dragon56YT credits, Dragon56YT repo slug, and v1_3`() {
        val prefs = IslandPreferences()
        assertEquals(AppLanguage.ENGLISH, prefs.appLanguage)
        assertEquals("Dragon56YT/Dot-Island", prefs.updateRepoSlug)

        assertEquals("Dragon56YT", AppStringsEn.system.creditAuthorValue)
        assertEquals("Dragon56YT", AppStringsEs.system.creditAuthorValue)
        assertEquals("CC BY-NC 4.0", AppStringsEn.system.creditLicenseValue)
        assertEquals("CC BY-NC 4.0", AppStringsEs.system.creditLicenseValue)
        assertTrue(AppStringsEn.system.repoSlugHint.contains("Dragon56YT/Dot-Island"))
        assertTrue(AppStringsEs.system.repoSlugHint.contains("Dragon56YT/Dot-Island"))
        assertTrue(AppStringsEn.home.headerSubtitle.contains("v1.3.2"))
        assertTrue(AppStringsEs.home.headerSubtitle.contains("v1.3.2"))
        assertEquals("1.3.2", BuildConfig.VERSION_NAME.substringBefore("-"))
        assertTrue(BuildConfig.VERSION_CODE >= 9)
    }

    @Test
    fun `onboarding defaults to US English and switches dynamically to Spanish and back`() {
        composeRule.setContent {
            var selectedLanguage by remember { mutableStateOf(AppLanguage.ENGLISH) }
            DotIslandTheme(language = selectedLanguage) {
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
                    selectedLanguage = selectedLanguage,
                    onLanguageChange = { selectedLanguage = it },
                    onRefreshPermissions = {},
                    onComplete = {},
                )
            }
        }

        // Starts in US English
        composeRule.onNodeWithText(AppStringsEn.onboarding.heroHeadline).assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_lang_es").performClick()
        composeRule.waitForIdle()

        // Switches immediately to Spanish
        composeRule.onNodeWithText(AppStringsEs.onboarding.heroHeadline).assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_lang_en").performClick()
        composeRule.waitForIdle()

        // Switches back to US English
        composeRule.onNodeWithText(AppStringsEn.onboarding.heroHeadline).assertIsDisplayed()
    }

    @Test
    fun `system settings renders language switcher and updates live`() {
        composeRule.setContent {
            var prefs by remember { mutableStateOf(IslandPreferences(appLanguage = AppLanguage.ENGLISH)) }
            DotIslandTheme(language = prefs.appLanguage) {
                PermissionsScreen(
                    prefs = prefs,
                    permissions = PermissionStatusSnapshot(
                        overlayGranted = true,
                        accessibilityGranted = true,
                        notificationListenerGranted = true,
                        postNotificationsGranted = true,
                        bluetoothConnectGranted = true,
                        recordAudioGranted = true,
                        dndPolicyGranted = true,
                    ),
                    onLanguageChange = { lang -> prefs = prefs.copy(appLanguage = lang) },
                    onRefreshPermissions = {},
                    onRestartOverlay = {},
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithTag("system_lang_es").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(AppStringsEs.system.languageTitle).assertIsDisplayed()

        composeRule.onNodeWithTag("system_lang_en").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(AppStringsEn.system.languageTitle).assertIsDisplayed()
    }

    @Test
    fun `preferences repository persists appLanguage changes and updates service catalog`() {
        val app = ApplicationProvider.getApplicationContext<DotIslandApplication>()
        runBlocking {
            val repo = PreferencesRepository(app)
            repo.update { it.copy(appLanguage = AppLanguage.SPANISH) }
            val savedEs = withTimeout(10_000L) {
                repo.preferencesFlow.first { it.appLanguage == AppLanguage.SPANISH }
            }
            assertEquals("Temporizador", AppStringsCatalog.forLanguage(savedEs.appLanguage).service.timerDefaultLabel)

            repo.update { it.copy(appLanguage = AppLanguage.ENGLISH) }
            val savedEn = withTimeout(10_000L) {
                repo.preferencesFlow.first { it.appLanguage == AppLanguage.ENGLISH }
            }
            assertEquals("Timer", AppStringsCatalog.forLanguage(savedEn.appLanguage).service.timerDefaultLabel)
        }
    }
}
