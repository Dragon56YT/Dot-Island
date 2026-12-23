package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.IslandEventCategory
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dot_island_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val OVERLAY_RENDER_MODE = stringPreferencesKey("overlay_render_mode")

        val CAPSULE_DENSITY = stringPreferencesKey("capsule_density")
        val COMPACT_WIDTH_DP = floatPreferencesKey("compact_width_dp")
        val COMPACT_HEIGHT_DP = floatPreferencesKey("compact_height_dp")
        val VERTICAL_OFFSET_DP = floatPreferencesKey("vertical_offset_dp")
        val HORIZONTAL_OFFSET_DP = floatPreferencesKey("horizontal_offset_dp")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val TRANSPARENCY_ALPHA = floatPreferencesKey("transparency_alpha")
        val ACCENT_COLOR_ID = stringPreferencesKey("accent_color_id")
        val SHOW_CAMERA_CUTOUT = booleanPreferencesKey("show_camera_cutout")
        val EXPAND_BELOW_CAMERA = booleanPreferencesKey("expand_below_camera")
        val ENABLE_LIQUID_METABALL = booleanPreferencesKey("enable_liquid_metaball")
        val ENABLE_REAL_AUDIO_VISUALIZER = booleanPreferencesKey("enable_real_audio_visualizer")

        val ANIMATION_PROFILE = stringPreferencesKey("animation_profile")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
        val DOT_MATRIX_EFFECTS = booleanPreferencesKey("dot_matrix_effects")
        val MICRO_INTERACTIONS = booleanPreferencesKey("micro_interactions")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")

        val AUTO_EXPAND = booleanPreferencesKey("auto_expand")
        val NOTIFICATION_DURATION_SEC = intPreferencesKey("notification_duration_sec")
        val AUTO_COLLAPSE_SEC = intPreferencesKey("auto_collapse_sec")
        val TAP_ACTION = stringPreferencesKey("tap_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val DISMISS_SWIPE_BEHAVIOR = stringPreferencesKey("dismiss_swipe_behavior")
        val MULTI_EVENT_MODE = stringPreferencesKey("multi_event_mode")
        val NOTIFICATION_SUPPRESSION_MODE = stringPreferencesKey("notification_suppression_mode")
        val HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
        val LANDSCAPE_BEHAVIOR = stringPreferencesKey("landscape_behavior")
        val HIDE_WHEN_STATUS_BAR_HIDDEN = booleanPreferencesKey("hide_when_status_bar_hidden")
        val HIDE_WHEN_IDLE = booleanPreferencesKey("hide_when_idle")
        val PRIVACY_MASK_NOTIFS = booleanPreferencesKey("privacy_mask_notifs")
        val PRIVACY_MASK_LOCKSCREEN = booleanPreferencesKey("privacy_mask_lockscreen")
        val HIDE_ON_LOCKSCREEN = booleanPreferencesKey("hide_on_lockscreen")
        val SHOW_SYSTEM_MODE_ALERTS = booleanPreferencesKey("show_system_mode_alerts")
        val PRIORITY_ORDER = stringPreferencesKey("priority_order")
        val QUEUE_BEHAVIOR_MODE = stringPreferencesKey("queue_behavior_mode")

        val ENABLE_SPLIT_PILL = booleanPreferencesKey("enable_split_pill")
        val ENABLE_ALBUM_ART_TINT = booleanPreferencesKey("enable_album_art_tint")
        val ENABLE_MARQUEE_TEXT = booleanPreferencesKey("enable_marquee_text")
        val ENABLE_BOUNCE_FEEDBACK = booleanPreferencesKey("enable_bounce_feedback")
        val ENABLE_QUICK_REPLIES = booleanPreferencesKey("enable_quick_replies")
        val ENABLE_VOICE_QUICK_REPLY = booleanPreferencesKey("enable_voice_quick_reply")
        val ENABLE_OTP_DETECTOR = booleanPreferencesKey("enable_otp_detector")
        val ENABLE_SMART_NOTIF_GROUPING = booleanPreferencesKey("enable_smart_notif_grouping")
        val AUTO_DND_ON_POMODORO = booleanPreferencesKey("auto_dnd_on_pomodoro")
        val SHOW_BT_AUDIO_BATTERY = booleanPreferencesKey("show_bt_audio_battery")
        val QUICK_REPLY_PRESETS = stringPreferencesKey("quick_reply_presets")
        val EDGE_SWIPE_CONTROL = stringPreferencesKey("edge_swipe_control")
        val STANDBY_SHORTCUTS = stringPreferencesKey("standby_shortcuts")
        val ENABLE_GLYPH_SYNC = booleanPreferencesKey("enable_glyph_sync")
        val ENABLE_GLYPH_PROGRESS_BAR = booleanPreferencesKey("enable_glyph_progress_bar")
        val ESSENTIAL_PACKAGES = stringSetPreferencesKey("essential_packages")
        val ESSENTIAL_SENDERS = stringPreferencesKey("essential_senders")
        val ENABLE_OPTIMAL_CHARGE_ALARM = booleanPreferencesKey("enable_optimal_charge_alarm")
        val OPTIMAL_CHARGE_TARGET_PERCENT = intPreferencesKey("optimal_charge_target_percent")
        val ENABLE_CLIP_VAULT = booleanPreferencesKey("enable_clip_vault")
        val ENABLE_BURST_ANTI_SPAM = booleanPreferencesKey("enable_burst_anti_spam")
        val ENABLE_LIVE_ACTIVITIES = booleanPreferencesKey("enable_live_activities")
        val ENABLE_NETWORK_SPEED_MONITOR = booleanPreferencesKey("enable_network_speed_monitor")
        val UPDATE_REPO_SLUG = stringPreferencesKey("update_repo_slug")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
        val GITHUB_UPDATE_TOKEN = stringPreferencesKey("github_update_token")

        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val APP_NOTIFICATION_RULES = stringPreferencesKey("app_notification_rules")
        val APP_CAPSULE_PROFILES = stringPreferencesKey("app_capsule_profiles")
        val NOTIFICATION_KEYWORD_FILTERS = stringPreferencesKey("notification_keyword_filters")

        val ENABLE_AOD_MINIMAL_MODE = booleanPreferencesKey("enable_aod_minimal_mode")
        val ENABLE_AOD_BURN_IN_SHIFT = booleanPreferencesKey("enable_aod_burn_in_shift")
        val ENABLE_CALLS_MODULE = booleanPreferencesKey("enable_calls_module")
        val ENABLE_NAVIGATION_MODULE = booleanPreferencesKey("enable_navigation_module")
        val ENABLE_MEDIA_MODULE = booleanPreferencesKey("enable_media_module")
        val ENABLE_TIMERS_MODULE = booleanPreferencesKey("enable_timers_module")
        val ENABLE_AUDIO_RECORDER_MODULE = booleanPreferencesKey("enable_audio_recorder_module")
        val ENABLE_BATTERY_BLUETOOTH_MODULE = booleanPreferencesKey("enable_battery_bluetooth_module")
        val DEVICE_PROFILE_ID = stringPreferencesKey("device_profile_id")
        val COMPACT_DOUBLE_TAP_ACTION = stringPreferencesKey("compact_double_tap_action")
        val COMPACT_HORIZONTAL_SWIPE_ACTION = stringPreferencesKey("compact_horizontal_swipe_action")

        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val ENABLE_EDGE_VIP_GLOW = booleanPreferencesKey("enable_edge_vip_glow")
        val ENABLE_CONTEXT_SMART_GESTURES = booleanPreferencesKey("enable_context_smart_gestures")
        val ENABLE_SMART_FULLSCREEN_SUPPRESSION = booleanPreferencesKey("enable_smart_fullscreen_suppression")
        val ENABLE_SHARE_SHELF = booleanPreferencesKey("enable_share_shelf")
        val ENABLE_OUTDOOR_HIGH_CONTRAST = booleanPreferencesKey("enable_outdoor_high_contrast")
        val LAST_SEEN_APP_VERSION_CODE = intPreferencesKey("last_seen_app_version_code")
        val LAST_FEEDBACK_PROMPT_VERSION_CODE = intPreferencesKey("last_feedback_prompt_version_code")
        val HAS_SHOWN_WELCOME_FEEDBACK_PROMPT = booleanPreferencesKey("has_shown_welcome_feedback_prompt")

        // v1.4 Full Panel Studio & Differentiated Glyph Patterns
        val FULL_PANEL_SHOW_HEADER_COUNT = booleanPreferencesKey("full_panel_show_header_count")
        val FULL_PANEL_SHOW_SUB_TABS = booleanPreferencesKey("full_panel_show_sub_tabs")
        val FULL_PANEL_SHOW_EVENT_SWITCHER = booleanPreferencesKey("full_panel_show_event_switcher")
        val FULL_PANEL_SHOW_PAUSE_BAR = booleanPreferencesKey("full_panel_show_pause_bar")
        val FULL_PANEL_SHOW_TIMER_PRESETS = booleanPreferencesKey("full_panel_show_timer_presets")
        val FULL_PANEL_SHOW_QUICK_TOOLS = booleanPreferencesKey("full_panel_show_quick_tools")
        val FULL_PANEL_TIMER_PRESETS_SEC = stringPreferencesKey("full_panel_timer_presets_sec")
        val FULL_PANEL_QUICK_TOOLS = stringPreferencesKey("full_panel_quick_tools")
        val GLYPH_CALL_PATTERN = stringPreferencesKey("glyph_call_pattern")
        val GLYPH_CALL_INTENSITY = floatPreferencesKey("glyph_call_intensity")
        val GLYPH_VIP_PATTERN = stringPreferencesKey("glyph_vip_pattern")
        val GLYPH_VIP_INTENSITY = floatPreferencesKey("glyph_vip_intensity")
        val GLYPH_DELIVERY_PATTERN = stringPreferencesKey("glyph_delivery_pattern")
        val GLYPH_DELIVERY_INTENSITY = floatPreferencesKey("glyph_delivery_intensity")
        val APP_GLYPH_PATTERNS = stringPreferencesKey("app_glyph_patterns")
    }

    val preferencesFlow: Flow<IslandPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { mapPrefs(it) }

    suspend fun update(transform: (IslandPreferences) -> IslandPreferences) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val before = mapPrefs(prefs)
            val updated = transform(before)
            val normalizedPriority = (updated.priorityOrder + IslandEventCategory.DEFAULT_PRIORITY).distinct()

            val syncedLandscapeBehavior = updated.landscapeBehavior

            val syncedRules = updated.appNotificationRules.toMutableMap()
            if (updated.appNotificationRules != before.appNotificationRules) {
                // Rule map changed explicitly
            } else if (updated.blockedNotificationPackages != before.blockedNotificationPackages) {
                val removed = before.blockedNotificationPackages - updated.blockedNotificationPackages
                removed.forEach { pkg ->
                    if (syncedRules[pkg] == AppNotificationRule.BLOCKED) {
                        syncedRules.remove(pkg)
                    }
                }
                val added = updated.blockedNotificationPackages - before.blockedNotificationPackages
                added.forEach { pkg ->
                    if (pkg !in syncedRules) {
                        syncedRules[pkg] = AppNotificationRule.BLOCKED
                    }
                }
            }
            val syncedBlocked = (updated.blockedNotificationPackages +
                syncedRules.filterValues { it == AppNotificationRule.BLOCKED }.keys)
                .filter { pkg ->
                    val rule = syncedRules[pkg]
                    rule == null || rule == AppNotificationRule.BLOCKED
                }
                .toSet()

            prefs[Keys.APP_LANGUAGE] = updated.appLanguage.code
            prefs[Keys.ISLAND_ENABLED] = updated.islandEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            prefs[Keys.OVERLAY_RENDER_MODE] = updated.overlayRenderMode.name
            prefs[Keys.CAPSULE_DENSITY] = updated.capsuleDensity.name
            prefs[Keys.COMPACT_WIDTH_DP] = safeFloat(updated.compactWidthDp, 136f, 96f, 200f)
            prefs[Keys.COMPACT_HEIGHT_DP] = safeFloat(updated.compactHeightDp, 36f, 28f, 48f)
            prefs[Keys.VERTICAL_OFFSET_DP] = safeFloat(updated.verticalOffsetDp, 0f, -30f, 32f)
            prefs[Keys.HORIZONTAL_OFFSET_DP] = safeFloat(updated.horizontalOffsetDp, 0f, -60f, 60f)
            prefs[Keys.CORNER_RADIUS_DP] = safeFloat(updated.cornerRadiusDp, 24f, 12f, 36f)
            prefs[Keys.TRANSPARENCY_ALPHA] = safeFloat(updated.transparencyAlpha, 0.94f, 0.6f, 1.0f)
            prefs[Keys.ACCENT_COLOR_ID] = updated.accentColorId
            prefs[Keys.SHOW_CAMERA_CUTOUT] = updated.showCameraCutoutHole
            prefs[Keys.EXPAND_BELOW_CAMERA] = updated.expandBelowCamera
            prefs[Keys.ENABLE_LIQUID_METABALL] = updated.enableLiquidMetaball
            prefs[Keys.ENABLE_REAL_AUDIO_VISUALIZER] = updated.enableRealAudioVisualizer
            prefs[Keys.ANIMATION_PROFILE] = updated.animationProfile.name
            prefs[Keys.ANIMATION_SPEED] = safeFloat(updated.animationSpeed, 1.0f, 0.6f, 1.6f)
            prefs[Keys.ANIMATION_INTENSITY] = safeFloat(updated.animationIntensity, 1.0f, 0.3f, 1.5f)
            prefs[Keys.DOT_MATRIX_EFFECTS] = updated.enableDotMatrixEffects
            prefs[Keys.MICRO_INTERACTIONS] = updated.enableMicroInteractions
            prefs[Keys.HAPTICS_ENABLED] = updated.enableHaptics
            prefs[Keys.AUTO_EXPAND] = updated.autoExpandOnEvent
            prefs[Keys.NOTIFICATION_DURATION_SEC] = updated.notificationDurationSec.coerceIn(2, 20)
            prefs[Keys.AUTO_COLLAPSE_SEC] = updated.autoCollapseSec.coerceIn(3, 25)
            prefs[Keys.TAP_ACTION] = updated.tapAction.name
            prefs[Keys.LONG_PRESS_ACTION] = updated.longPressAction.name
            prefs[Keys.DISMISS_SWIPE_BEHAVIOR] = updated.dismissSwipeBehavior.name
            prefs[Keys.MULTI_EVENT_MODE] = updated.multiEventMode.name
            prefs[Keys.NOTIFICATION_SUPPRESSION_MODE] = updated.notificationSuppressionMode.name
            prefs[Keys.LANDSCAPE_BEHAVIOR] = syncedLandscapeBehavior.name
            prefs[Keys.HIDE_WHEN_STATUS_BAR_HIDDEN] = updated.hideWhenStatusBarHidden
            prefs[Keys.HIDE_WHEN_IDLE] = updated.hideWhenIdle
            prefs[Keys.PRIVACY_MASK_NOTIFS] = updated.privacyMaskNotifications
            prefs[Keys.PRIVACY_MASK_LOCKSCREEN] = updated.privacyMaskOnLockscreen
            prefs[Keys.HIDE_ON_LOCKSCREEN] = updated.hideOnLockscreen
            prefs[Keys.SHOW_SYSTEM_MODE_ALERTS] = updated.showSystemModeAlerts
            prefs[Keys.PRIORITY_ORDER] = normalizedPriority.joinToString(",") { cat -> cat.name }
            prefs[Keys.QUEUE_BEHAVIOR_MODE] = updated.queueBehaviorMode.name

            prefs[Keys.ENABLE_SPLIT_PILL] = updated.enableSplitPill
            prefs[Keys.ENABLE_ALBUM_ART_TINT] = updated.enableAlbumArtTinting
            prefs[Keys.ENABLE_MARQUEE_TEXT] = updated.enableMarqueeText
            prefs[Keys.ENABLE_BOUNCE_FEEDBACK] = updated.enableBounceFeedback
            prefs[Keys.ENABLE_QUICK_REPLIES] = updated.enableQuickReplies
            prefs[Keys.ENABLE_VOICE_QUICK_REPLY] = updated.enableVoiceQuickReply
            prefs[Keys.ENABLE_OTP_DETECTOR] = updated.enableOtpDetector
            prefs[Keys.ENABLE_SMART_NOTIF_GROUPING] = updated.enableSmartNotifGrouping
            prefs[Keys.AUTO_DND_ON_POMODORO] = updated.autoDndOnPomodoro
            prefs[Keys.SHOW_BT_AUDIO_BATTERY] = updated.showBluetoothAudioBattery
            prefs[Keys.QUICK_REPLY_PRESETS] = encodeStringList(updated.quickReplyPresets)
            prefs[Keys.EDGE_SWIPE_CONTROL] = updated.edgeSwipeControl.name
            prefs[Keys.STANDBY_SHORTCUTS] = encodeStringList(updated.standbyShortcuts)
            prefs[Keys.ENABLE_GLYPH_SYNC] = updated.enableGlyphSync
            prefs[Keys.ENABLE_GLYPH_PROGRESS_BAR] = updated.enableGlyphProgressBar
            prefs[Keys.ESSENTIAL_PACKAGES] = updated.essentialPackages.filter { it.isNotBlank() }.toSet()
            prefs[Keys.ESSENTIAL_SENDERS] = encodeStringList(updated.essentialSenders)
            prefs[Keys.ENABLE_OPTIMAL_CHARGE_ALARM] = updated.enableOptimalChargeAlarm
            prefs[Keys.OPTIMAL_CHARGE_TARGET_PERCENT] = updated.optimalChargeTargetPercent.coerceIn(70, 100)
            prefs[Keys.ENABLE_CLIP_VAULT] = updated.enableClipVault
            prefs[Keys.ENABLE_BURST_ANTI_SPAM] = updated.enableBurstAntiSpam
            prefs[Keys.ENABLE_LIVE_ACTIVITIES] = updated.enableLiveActivities
            prefs[Keys.ENABLE_NETWORK_SPEED_MONITOR] = updated.enableNetworkSpeedMonitor
            prefs[Keys.UPDATE_REPO_SLUG] = updated.updateRepoSlug.trim().ifBlank { "Dragon56YT/Dot-Island" }
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckUpdates
            prefs[Keys.DISMISSED_UPDATE_VERSION] = updated.dismissedUpdateVersion.trim()
            prefs[Keys.GITHUB_UPDATE_TOKEN] = updated.githubUpdateToken.trim()

            prefs[Keys.ENABLE_AOD_MINIMAL_MODE] = updated.enableAodMinimalMode
            prefs[Keys.ENABLE_AOD_BURN_IN_SHIFT] = updated.enableAodBurnInShift
            prefs[Keys.ENABLE_CALLS_MODULE] = updated.enableCallsModule
            prefs[Keys.ENABLE_NAVIGATION_MODULE] = updated.enableNavigationModule
            prefs[Keys.ENABLE_MEDIA_MODULE] = updated.enableMediaModule
            prefs[Keys.ENABLE_TIMERS_MODULE] = updated.enableTimersModule
            prefs[Keys.ENABLE_AUDIO_RECORDER_MODULE] = updated.enableAudioRecorderModule
            prefs[Keys.ENABLE_BATTERY_BLUETOOTH_MODULE] = updated.enableBatteryBluetoothModule
            prefs[Keys.DEVICE_PROFILE_ID] = updated.deviceProfileId.trim().ifBlank { "auto" }
            prefs[Keys.COMPACT_DOUBLE_TAP_ACTION] = updated.compactDoubleTapAction.name
            prefs[Keys.COMPACT_HORIZONTAL_SWIPE_ACTION] = updated.compactHorizontalSwipeAction.name

            prefs[Keys.VISUALIZER_STYLE] = updated.visualizerStyle.name
            prefs[Keys.ENABLE_EDGE_VIP_GLOW] = updated.enableEdgeVipGlow
            prefs[Keys.ENABLE_CONTEXT_SMART_GESTURES] = updated.enableContextSmartGestures
            prefs[Keys.ENABLE_SMART_FULLSCREEN_SUPPRESSION] = updated.enableSmartFullscreenSuppression
            prefs[Keys.ENABLE_SHARE_SHELF] = updated.enableShareShelf
            prefs[Keys.ENABLE_OUTDOOR_HIGH_CONTRAST] = updated.enableOutdoorHighContrast
            prefs[Keys.LAST_SEEN_APP_VERSION_CODE] = updated.lastSeenAppVersionCode
            prefs[Keys.LAST_FEEDBACK_PROMPT_VERSION_CODE] = updated.lastFeedbackPromptVersionCode
            prefs[Keys.HAS_SHOWN_WELCOME_FEEDBACK_PROMPT] = updated.hasShownWelcomeFeedbackPrompt

            prefs[Keys.FULL_PANEL_SHOW_HEADER_COUNT] = updated.fullPanelShowHeaderCount
            prefs[Keys.FULL_PANEL_SHOW_SUB_TABS] = updated.fullPanelShowSubTabs
            prefs[Keys.FULL_PANEL_SHOW_EVENT_SWITCHER] = updated.fullPanelShowEventSwitcher
            prefs[Keys.FULL_PANEL_SHOW_PAUSE_BAR] = updated.fullPanelShowPauseBar
            prefs[Keys.FULL_PANEL_SHOW_TIMER_PRESETS] = updated.fullPanelShowTimerPresets
            prefs[Keys.FULL_PANEL_SHOW_QUICK_TOOLS] = updated.fullPanelShowQuickTools
            prefs[Keys.FULL_PANEL_TIMER_PRESETS_SEC] = encodeIntList(normalizeTimerPresetsSec(updated.fullPanelTimerPresetsSec))
            prefs[Keys.FULL_PANEL_QUICK_TOOLS] = encodeStringList(normalizeFullPanelTools(updated.fullPanelQuickTools))
            prefs[Keys.GLYPH_CALL_PATTERN] = updated.glyphCallPattern.name
            prefs[Keys.GLYPH_CALL_INTENSITY] = safeFloat(updated.glyphCallIntensity, 1.0f, 0.25f, 1.0f)
            prefs[Keys.GLYPH_VIP_PATTERN] = updated.glyphVipPattern.name
            prefs[Keys.GLYPH_VIP_INTENSITY] = safeFloat(updated.glyphVipIntensity, 0.85f, 0.25f, 1.0f)
            prefs[Keys.GLYPH_DELIVERY_PATTERN] = updated.glyphDeliveryPattern.name
            prefs[Keys.GLYPH_DELIVERY_INTENSITY] = safeFloat(updated.glyphDeliveryIntensity, 0.70f, 0.25f, 1.0f)
            prefs[Keys.APP_GLYPH_PATTERNS] = encodeAppGlyphPatterns(updated.appGlyphPatterns)

            prefs[Keys.BLOCKED_PACKAGES] = syncedBlocked
            prefs[Keys.APP_NOTIFICATION_RULES] = encodeAppRules(syncedRules)
            prefs[Keys.APP_CAPSULE_PROFILES] = encodeAppCapsuleProfiles(updated.appCapsuleProfiles)
            prefs[Keys.NOTIFICATION_KEYWORD_FILTERS] = encodeStringList(
                updated.notificationKeywordFilters.map { it.trim().lowercase() }.distinct(),
            )
            }
        }
    }

    suspend fun setAppNotificationEnabled(packageName: String, enabled: Boolean) {
        setAppNotificationRule(
            packageName = packageName,
            rule = if (enabled) AppNotificationRule.FOLLOW_GLOBAL else AppNotificationRule.BLOCKED,
        )
    }

    suspend fun setAppNotificationRule(packageName: String, rule: AppNotificationRule) {
        update { prefs ->
            val nextRules = prefs.appNotificationRules.toMutableMap()
            if (rule == AppNotificationRule.FOLLOW_GLOBAL) {
                nextRules.remove(packageName)
            } else {
                nextRules[packageName] = rule
            }
            val nextBlocked = if (rule == AppNotificationRule.BLOCKED) {
                prefs.blockedNotificationPackages + packageName
            } else {
                prefs.blockedNotificationPackages - packageName
            }
            prefs.copy(
                blockedNotificationPackages = nextBlocked,
                appNotificationRules = nextRules,
            )
        }
    }

    suspend fun setAppCapsuleProfile(packageName: String, profile: AppCapsuleProfile) {
        update { prefs ->
            val next = prefs.appCapsuleProfiles.toMutableMap()
            if (profile == AppCapsuleProfile.FOLLOW_GLOBAL) {
                next.remove(packageName)
            } else {
                next[packageName] = profile
            }
            prefs.copy(appCapsuleProfiles = next)
        }
    }

    suspend fun resetAppearanceDefaults() {
        update {
            it.copy(
                capsuleDensity = CapsuleDensity.STANDARD,
                compactWidthDp = 136f,
                compactHeightDp = 36f,
                verticalOffsetDp = 0f,
                horizontalOffsetDp = 0f,
                cornerRadiusDp = 24f,
                transparencyAlpha = 0.94f,
                accentColorId = "nothing_red",
                showCameraCutoutHole = true,
                expandBelowCamera = true,
                enableLiquidMetaball = true,
                enableRealAudioVisualizer = true,
            )
        }
    }

    private fun mapPrefs(prefs: Preferences): IslandPreferences {
        val blocked = prefs[Keys.BLOCKED_PACKAGES] ?: emptySet()
        val decodedRules = decodeAppRules(prefs[Keys.APP_NOTIFICATION_RULES]).toMutableMap()
        blocked.forEach { pkg ->
            if (pkg !in decodedRules) {
                decodedRules[pkg] = AppNotificationRule.BLOCKED
            }
        }
        val legacyHideLandscape = prefs[Keys.HIDE_LANDSCAPE] ?: true
        val decodedLandscape = prefs[Keys.LANDSCAPE_BEHAVIOR]?.let { name ->
            LandscapeBehavior.entries.firstOrNull { it.name == name }
        } ?: if (legacyHideLandscape) LandscapeBehavior.HIDE else LandscapeBehavior.STAY_TOP

        return IslandPreferences(
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            overlayRenderMode = prefs[Keys.OVERLAY_RENDER_MODE]?.let { name ->
                OverlayRenderMode.entries.firstOrNull { it.name == name }
            } ?: OverlayRenderMode.AUTO_HYBRID,
            capsuleDensity = prefs[Keys.CAPSULE_DENSITY]?.let { name ->
                CapsuleDensity.entries.firstOrNull { it.name == name }
            } ?: CapsuleDensity.STANDARD,
            compactWidthDp = safeFloat(prefs[Keys.COMPACT_WIDTH_DP] ?: 136f, 136f, 96f, 200f),
            compactHeightDp = safeFloat(prefs[Keys.COMPACT_HEIGHT_DP] ?: 36f, 36f, 28f, 48f),
            verticalOffsetDp = safeFloat(prefs[Keys.VERTICAL_OFFSET_DP] ?: 0f, 0f, -30f, 32f),
            horizontalOffsetDp = safeFloat(prefs[Keys.HORIZONTAL_OFFSET_DP] ?: 0f, 0f, -60f, 60f),
            cornerRadiusDp = safeFloat(prefs[Keys.CORNER_RADIUS_DP] ?: 24f, 24f, 12f, 36f),
            transparencyAlpha = safeFloat(prefs[Keys.TRANSPARENCY_ALPHA] ?: 0.94f, 0.94f, 0.6f, 1.0f),
            accentColorId = prefs[Keys.ACCENT_COLOR_ID] ?: "nothing_red",
            showCameraCutoutHole = prefs[Keys.SHOW_CAMERA_CUTOUT] ?: true,
            expandBelowCamera = prefs[Keys.EXPAND_BELOW_CAMERA] ?: true,
            enableSplitPill = prefs[Keys.ENABLE_SPLIT_PILL] ?: true,
            enableLiquidMetaball = prefs[Keys.ENABLE_LIQUID_METABALL] ?: true,
            enableRealAudioVisualizer = prefs[Keys.ENABLE_REAL_AUDIO_VISUALIZER] ?: true,
            enableAlbumArtTinting = prefs[Keys.ENABLE_ALBUM_ART_TINT] ?: true,
            enableMarqueeText = prefs[Keys.ENABLE_MARQUEE_TEXT] ?: true,
            animationProfile = prefs[Keys.ANIMATION_PROFILE]?.let { name ->
                AnimationProfile.entries.firstOrNull { it.name == name }
            } ?: AnimationProfile.ULTRA,
            animationSpeed = safeFloat(prefs[Keys.ANIMATION_SPEED] ?: 1.0f, 1.0f, 0.6f, 1.6f),
            animationIntensity = safeFloat(prefs[Keys.ANIMATION_INTENSITY] ?: 1.0f, 1.0f, 0.3f, 1.5f),
            enableDotMatrixEffects = prefs[Keys.DOT_MATRIX_EFFECTS] ?: true,
            enableMicroInteractions = prefs[Keys.MICRO_INTERACTIONS] ?: true,
            enableHaptics = prefs[Keys.HAPTICS_ENABLED] ?: true,
            enableBounceFeedback = prefs[Keys.ENABLE_BOUNCE_FEEDBACK] ?: true,
            autoExpandOnEvent = prefs[Keys.AUTO_EXPAND] ?: true,
            notificationDurationSec = (prefs[Keys.NOTIFICATION_DURATION_SEC] ?: 5).coerceIn(2, 20),
            autoCollapseSec = (prefs[Keys.AUTO_COLLAPSE_SEC] ?: 6).coerceIn(3, 25),
            tapAction = prefs[Keys.TAP_ACTION]?.let { name ->
                IslandTapAction.entries.firstOrNull { it.name == name }
            } ?: IslandTapAction.EXPAND_INTERACTIVE,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { name ->
                IslandLongPressAction.entries.firstOrNull { it.name == name }
            } ?: IslandLongPressAction.OPEN_FULL_PANEL,
            dismissSwipeBehavior = prefs[Keys.DISMISS_SWIPE_BEHAVIOR]?.let { name ->
                DismissSwipeBehavior.entries.firstOrNull { it.name == name }
            } ?: DismissSwipeBehavior.DISMISS_BOTH,
            multiEventMode = prefs[Keys.MULTI_EVENT_MODE]?.let { name ->
                MultiEventMode.entries.firstOrNull { it.name == name }
            } ?: MultiEventMode.SHOW_COUNT_BADGE,
            queueBehaviorMode = prefs[Keys.QUEUE_BEHAVIOR_MODE]?.let { name ->
                QueueBehaviorMode.entries.firstOrNull { it.name == name }
            } ?: QueueBehaviorMode.LATEST_FIRST,
            notificationSuppressionMode = prefs[Keys.NOTIFICATION_SUPPRESSION_MODE]?.let { name ->
                NotificationSuppressionMode.entries.firstOrNull { it.name == name }
            } ?: NotificationSuppressionMode.HEADS_UP_ONLY,
            landscapeBehavior = decodedLandscape,
            hideWhenStatusBarHidden = prefs[Keys.HIDE_WHEN_STATUS_BAR_HIDDEN] ?: true,
            hideWhenIdle = prefs[Keys.HIDE_WHEN_IDLE] ?: false,
            privacyMaskNotifications = prefs[Keys.PRIVACY_MASK_NOTIFS] ?: false,
            privacyMaskOnLockscreen = prefs[Keys.PRIVACY_MASK_LOCKSCREEN] ?: true,
            hideOnLockscreen = prefs[Keys.HIDE_ON_LOCKSCREEN] ?: false,
            showSystemModeAlerts = prefs[Keys.SHOW_SYSTEM_MODE_ALERTS] ?: true,
            priorityOrder = decodePriorityOrder(prefs[Keys.PRIORITY_ORDER]),
            enableQuickReplies = prefs[Keys.ENABLE_QUICK_REPLIES] ?: true,
            enableVoiceQuickReply = prefs[Keys.ENABLE_VOICE_QUICK_REPLY] ?: true,
            enableOtpDetector = prefs[Keys.ENABLE_OTP_DETECTOR] ?: true,
            enableSmartNotifGrouping = prefs[Keys.ENABLE_SMART_NOTIF_GROUPING] ?: true,
            autoDndOnPomodoro = prefs[Keys.AUTO_DND_ON_POMODORO] ?: true,
            showBluetoothAudioBattery = prefs[Keys.SHOW_BT_AUDIO_BATTERY] ?: true,
            quickReplyPresets = decodeStringList(
                prefs[Keys.QUICK_REPLY_PRESETS],
                fallback = StandbyShortcutCatalog.defaultQuickReplies(AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])),
            ),
            edgeSwipeControl = prefs[Keys.EDGE_SWIPE_CONTROL]?.let { name ->
                EdgeSwipeControlMode.entries.firstOrNull { it.name == name }
            } ?: EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT,
            standbyShortcuts = decodeStringList(
                prefs[Keys.STANDBY_SHORTCUTS],
                fallback = StandbyShortcutCatalog.DEFAULT_SHORTCUTS,
            ),
            enableGlyphSync = prefs[Keys.ENABLE_GLYPH_SYNC] ?: false,
            enableGlyphProgressBar = prefs[Keys.ENABLE_GLYPH_PROGRESS_BAR] ?: true,
            essentialPackages = prefs[Keys.ESSENTIAL_PACKAGES] ?: emptySet(),
            essentialSenders = decodeStringList(
                prefs[Keys.ESSENTIAL_SENDERS],
                fallback = emptyList(),
            ),
            enableOptimalChargeAlarm = prefs[Keys.ENABLE_OPTIMAL_CHARGE_ALARM] ?: true,
            optimalChargeTargetPercent = (prefs[Keys.OPTIMAL_CHARGE_TARGET_PERCENT] ?: 80).coerceIn(70, 100),
            enableClipVault = prefs[Keys.ENABLE_CLIP_VAULT] ?: true,
            enableBurstAntiSpam = prefs[Keys.ENABLE_BURST_ANTI_SPAM] ?: true,
            enableLiveActivities = prefs[Keys.ENABLE_LIVE_ACTIVITIES] ?: true,
            enableNetworkSpeedMonitor = prefs[Keys.ENABLE_NETWORK_SPEED_MONITOR] ?: false,
            updateRepoSlug = prefs[Keys.UPDATE_REPO_SLUG]?.takeIf { it.isNotBlank() } ?: "Dragon56YT/Dot-Island",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            dismissedUpdateVersion = prefs[Keys.DISMISSED_UPDATE_VERSION] ?: "",
            githubUpdateToken = prefs[Keys.GITHUB_UPDATE_TOKEN] ?: "",
            enableAodMinimalMode = prefs[Keys.ENABLE_AOD_MINIMAL_MODE] ?: true,
            enableAodBurnInShift = prefs[Keys.ENABLE_AOD_BURN_IN_SHIFT] ?: true,
            enableCallsModule = prefs[Keys.ENABLE_CALLS_MODULE] ?: true,
            enableNavigationModule = prefs[Keys.ENABLE_NAVIGATION_MODULE] ?: true,
            enableMediaModule = prefs[Keys.ENABLE_MEDIA_MODULE] ?: true,
            enableTimersModule = prefs[Keys.ENABLE_TIMERS_MODULE] ?: true,
            enableAudioRecorderModule = prefs[Keys.ENABLE_AUDIO_RECORDER_MODULE] ?: false,
            enableBatteryBluetoothModule = prefs[Keys.ENABLE_BATTERY_BLUETOOTH_MODULE] ?: true,
            deviceProfileId = prefs[Keys.DEVICE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: "auto",
            compactDoubleTapAction = prefs[Keys.COMPACT_DOUBLE_TAP_ACTION]?.let { name ->
                CompactDoubleTapAction.entries.firstOrNull { it.name == name }
            } ?: CompactDoubleTapAction.OFF,
            compactHorizontalSwipeAction = prefs[Keys.COMPACT_HORIZONTAL_SWIPE_ACTION]?.let { name ->
                CompactSwipeAction.entries.firstOrNull { it.name == name }
            } ?: CompactSwipeAction.AUTO_CYCLE_OR_MEDIA,
            visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { name ->
                VisualizerStyle.entries.firstOrNull { it.name == name }
            } ?: VisualizerStyle.DOT_MATRIX_EQ,
            enableEdgeVipGlow = prefs[Keys.ENABLE_EDGE_VIP_GLOW] ?: true,
            enableContextSmartGestures = prefs[Keys.ENABLE_CONTEXT_SMART_GESTURES] ?: true,
            enableSmartFullscreenSuppression = prefs[Keys.ENABLE_SMART_FULLSCREEN_SUPPRESSION] ?: true,
            enableShareShelf = prefs[Keys.ENABLE_SHARE_SHELF] ?: true,
            enableOutdoorHighContrast = prefs[Keys.ENABLE_OUTDOOR_HIGH_CONTRAST] ?: false,
            lastSeenAppVersionCode = prefs[Keys.LAST_SEEN_APP_VERSION_CODE] ?: 0,
            lastFeedbackPromptVersionCode = prefs[Keys.LAST_FEEDBACK_PROMPT_VERSION_CODE] ?: 0,
            hasShownWelcomeFeedbackPrompt = prefs[Keys.HAS_SHOWN_WELCOME_FEEDBACK_PROMPT] ?: false,
            fullPanelShowHeaderCount = prefs[Keys.FULL_PANEL_SHOW_HEADER_COUNT] ?: true,
            fullPanelShowSubTabs = prefs[Keys.FULL_PANEL_SHOW_SUB_TABS] ?: true,
            fullPanelShowEventSwitcher = prefs[Keys.FULL_PANEL_SHOW_EVENT_SWITCHER] ?: true,
            fullPanelShowPauseBar = prefs[Keys.FULL_PANEL_SHOW_PAUSE_BAR] ?: true,
            fullPanelShowTimerPresets = prefs[Keys.FULL_PANEL_SHOW_TIMER_PRESETS] ?: true,
            fullPanelShowQuickTools = prefs[Keys.FULL_PANEL_SHOW_QUICK_TOOLS] ?: true,
            fullPanelTimerPresetsSec = decodeIntList(
                prefs[Keys.FULL_PANEL_TIMER_PRESETS_SEC],
                fallback = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
            ).let(::normalizeTimerPresetsSec),
            fullPanelQuickTools = decodeStringList(
                prefs[Keys.FULL_PANEL_QUICK_TOOLS],
                fallback = FullPanelToolCatalog.DEFAULT_TOOLS,
            ).let(::normalizeFullPanelTools),
            glyphCallPattern = prefs[Keys.GLYPH_CALL_PATTERN]?.let { name ->
                GlyphPatternStyle.entries.firstOrNull { it.name == name }
            } ?: GlyphPatternStyle.STROBE,
            glyphCallIntensity = safeFloat(prefs[Keys.GLYPH_CALL_INTENSITY] ?: 1.0f, 1.0f, 0.25f, 1.0f),
            glyphVipPattern = prefs[Keys.GLYPH_VIP_PATTERN]?.let { name ->
                GlyphPatternStyle.entries.firstOrNull { it.name == name }
            } ?: GlyphPatternStyle.DOUBLE_BLINK,
            glyphVipIntensity = safeFloat(prefs[Keys.GLYPH_VIP_INTENSITY] ?: 0.85f, 0.85f, 0.25f, 1.0f),
            glyphDeliveryPattern = prefs[Keys.GLYPH_DELIVERY_PATTERN]?.let { name ->
                GlyphPatternStyle.entries.firstOrNull { it.name == name }
            } ?: GlyphPatternStyle.WAVE,
            glyphDeliveryIntensity = safeFloat(prefs[Keys.GLYPH_DELIVERY_INTENSITY] ?: 0.70f, 0.70f, 0.25f, 1.0f),
            appGlyphPatterns = decodeAppGlyphPatterns(prefs[Keys.APP_GLYPH_PATTERNS]),
            blockedNotificationPackages = blocked,
            appNotificationRules = decodedRules,
            appCapsuleProfiles = decodeAppCapsuleProfiles(prefs[Keys.APP_CAPSULE_PROFILES]),
            notificationKeywordFilters = decodeStringList(
                prefs[Keys.NOTIFICATION_KEYWORD_FILTERS],
                fallback = emptyList(),
            ),
        )
    }

    private fun decodePriorityOrder(raw: String?): List<IslandEventCategory> {
        if (raw.isNullOrBlank()) return IslandEventCategory.DEFAULT_PRIORITY
        val parsed = raw.split(",").mapNotNull { name ->
            IslandEventCategory.entries.firstOrNull { it.name == name }
        }
        val missing = IslandEventCategory.DEFAULT_PRIORITY.filterNot { it in parsed }
        return (parsed + missing).distinct()
    }

    private fun encodeStringList(list: List<String>): String =
        list.map { it.replace("|", " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("|")

    private fun decodeStringList(raw: String?, fallback: List<String>): List<String> {
        if (raw.isNullOrBlank()) return fallback
        val items = raw.split("|").map { it.trim() }.filter { it.isNotBlank() }
        return if (items.isEmpty()) fallback else items
    }

    private fun encodeAppRules(rules: Map<String, AppNotificationRule>): String =
        rules.entries
            .filter { it.key.isNotBlank() && it.value != AppNotificationRule.FOLLOW_GLOBAL }
            .joinToString(";") { "${it.key}=${it.value.name}" }

    private fun decodeAppRules(raw: String?): Map<String, AppNotificationRule> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = mutableMapOf<String, AppNotificationRule>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.lastIndex) {
                val pkg = entry.substring(0, idx).trim()
                val ruleName = entry.substring(idx + 1).trim()
                val rule = AppNotificationRule.entries.firstOrNull { it.name == ruleName }
                if (pkg.isNotBlank() && rule != null) {
                    map[pkg] = rule
                }
            }
        }
        return map
    }

    private fun encodeAppCapsuleProfiles(profiles: Map<String, AppCapsuleProfile>): String =
        profiles.entries
            .filter { it.key.isNotBlank() && it.value != AppCapsuleProfile.FOLLOW_GLOBAL }
            .joinToString(";") { "${it.key}=${it.value.name}" }

    private fun decodeAppCapsuleProfiles(raw: String?): Map<String, AppCapsuleProfile> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = mutableMapOf<String, AppCapsuleProfile>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.lastIndex) {
                val pkg = entry.substring(0, idx).trim()
                val profileName = entry.substring(idx + 1).trim()
                val profile = AppCapsuleProfile.entries.firstOrNull { it.name == profileName }
                if (pkg.isNotBlank() && profile != null) {
                    map[pkg] = profile
                }
            }
        }
        return map
    }

    private fun encodeIntList(list: List<Int>): String =
        list.joinToString(",")

    private fun decodeIntList(raw: String?, fallback: List<Int>): List<Int> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
        return if (parsed.isEmpty()) fallback else parsed
    }

    private fun encodeAppGlyphPatterns(patterns: Map<String, GlyphPatternStyle>): String =
        patterns.entries
            .filter { it.key.isNotBlank() }
            .joinToString(";") { "${it.key}=${it.value.name}" }

    private fun decodeAppGlyphPatterns(raw: String?): Map<String, GlyphPatternStyle> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = mutableMapOf<String, GlyphPatternStyle>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.lastIndex) {
                val pkg = entry.substring(0, idx).trim()
                val styleName = entry.substring(idx + 1).trim()
                val style = GlyphPatternStyle.entries.firstOrNull { it.name == styleName }
                if (pkg.isNotBlank() && style != null) {
                    map[pkg] = style
                }
            }
        }
        return map
    }

    companion object {
        internal fun normalizeTimerPresetsSec(raw: List<Int>): List<Int> {
            val cleaned = raw.map { it.coerceIn(60, 10800) }.distinct().take(4)
            return if (cleaned.isEmpty()) FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC else cleaned
        }

        internal fun normalizeFullPanelTools(raw: List<String>): List<String> {
            val validSet = FullPanelToolCatalog.ALL_TOOLS.toSet()
            val cleaned = raw.map { it.trim() }.filter { it in validSet }.distinct().take(4)
            return if (cleaned.isEmpty()) FullPanelToolCatalog.DEFAULT_TOOLS else cleaned
        }

        private fun safeFloat(value: Float, fallback: Float, min: Float, max: Float): Float =
            if (value.isFinite()) value.coerceIn(min, max) else fallback.coerceIn(min, max)

        private fun safeJsonFloat(
            obj: JSONObject,
            key: String,
            fallback: Float,
            min: Float,
            max: Float,
        ): Float {
            val raw = obj.optDouble(key, fallback.toDouble()).toFloat()
            return safeFloat(raw, fallback, min, max)
        }

        fun exportConfigJson(prefs: IslandPreferences): String {
            val root = JSONObject().apply {
                put("schemaVersion", 7)
                put("appLanguage", prefs.appLanguage.code)
                put("overlayRenderMode", prefs.overlayRenderMode.name)
                put("capsuleDensity", prefs.capsuleDensity.name)
                put("compactWidthDp", prefs.compactWidthDp.toDouble())
                put("compactHeightDp", prefs.compactHeightDp.toDouble())
                put("verticalOffsetDp", prefs.verticalOffsetDp.toDouble())
                put("horizontalOffsetDp", prefs.horizontalOffsetDp.toDouble())
                put("cornerRadiusDp", prefs.cornerRadiusDp.toDouble())
                put("transparencyAlpha", prefs.transparencyAlpha.toDouble())
                put("accentColorId", prefs.accentColorId)
                put("showCameraCutoutHole", prefs.showCameraCutoutHole)
                put("expandBelowCamera", prefs.expandBelowCamera)
                put("enableSplitPill", prefs.enableSplitPill)
                put("enableLiquidMetaball", prefs.enableLiquidMetaball)
                put("enableRealAudioVisualizer", prefs.enableRealAudioVisualizer)
                put("enableAlbumArtTinting", prefs.enableAlbumArtTinting)
                put("enableMarqueeText", prefs.enableMarqueeText)
                put("animationProfile", prefs.animationProfile.name)
                put("animationSpeed", prefs.animationSpeed.toDouble())
                put("animationIntensity", prefs.animationIntensity.toDouble())
                put("enableDotMatrixEffects", prefs.enableDotMatrixEffects)
                put("enableMicroInteractions", prefs.enableMicroInteractions)
                put("enableHaptics", prefs.enableHaptics)
                put("enableBounceFeedback", prefs.enableBounceFeedback)
                put("autoExpandOnEvent", prefs.autoExpandOnEvent)
                put("notificationDurationSec", prefs.notificationDurationSec)
                put("autoCollapseSec", prefs.autoCollapseSec)
                put("tapAction", prefs.tapAction.name)
                put("longPressAction", prefs.longPressAction.name)
                put("dismissSwipeBehavior", prefs.dismissSwipeBehavior.name)
                put("multiEventMode", prefs.multiEventMode.name)
                put("queueBehaviorMode", prefs.queueBehaviorMode.name)
                put("notificationSuppressionMode", prefs.notificationSuppressionMode.name)
                put("landscapeBehavior", prefs.effectiveLandscapeBehavior().name)
                put("hideWhenStatusBarHidden", prefs.hideWhenStatusBarHidden)
                put("hideWhenIdle", prefs.hideWhenIdle)
                put("privacyMaskNotifications", prefs.privacyMaskNotifications)
                put("privacyMaskOnLockscreen", prefs.privacyMaskOnLockscreen)
                put("hideOnLockscreen", prefs.hideOnLockscreen)
                put("showSystemModeAlerts", prefs.showSystemModeAlerts)
                put("enableQuickReplies", prefs.enableQuickReplies)
                put("enableVoiceQuickReply", prefs.enableVoiceQuickReply)
                put("enableOtpDetector", prefs.enableOtpDetector)
                put("enableSmartNotifGrouping", prefs.enableSmartNotifGrouping)
                put("autoDndOnPomodoro", prefs.autoDndOnPomodoro)
                put("showBluetoothAudioBattery", prefs.showBluetoothAudioBattery)
                put("edgeSwipeControl", prefs.edgeSwipeControl.name)
                put("enableGlyphSync", prefs.enableGlyphSync)
                put("enableGlyphProgressBar", prefs.enableGlyphProgressBar)
                put("essentialPackages", JSONArray(prefs.essentialPackages.toList()))
                put("essentialSenders", JSONArray(prefs.essentialSenders))
                put("enableOptimalChargeAlarm", prefs.enableOptimalChargeAlarm)
                put("optimalChargeTargetPercent", prefs.optimalChargeTargetPercent)
                put("enableClipVault", prefs.enableClipVault)
                put("enableBurstAntiSpam", prefs.enableBurstAntiSpam)
                put("enableLiveActivities", prefs.enableLiveActivities)
                put("enableNetworkSpeedMonitor", prefs.enableNetworkSpeedMonitor)
                put("updateRepoSlug", prefs.updateRepoSlug)
                put("autoCheckUpdates", prefs.autoCheckUpdates)
                put("priorityOrder", JSONArray(prefs.priorityOrder.map { it.name }))
                put("quickReplyPresets", JSONArray(prefs.quickReplyPresets))
                put("standbyShortcuts", JSONArray(prefs.standbyShortcuts))
                put("notificationKeywordFilters", JSONArray(prefs.notificationKeywordFilters))
                put("appNotificationRules", JSONObject().apply {
                    prefs.appNotificationRules.forEach { (pkg, rule) -> put(pkg, rule.name) }
                })
                put("enableAodMinimalMode", prefs.enableAodMinimalMode)
                put("enableAodBurnInShift", prefs.enableAodBurnInShift)
                put("enableCallsModule", prefs.enableCallsModule)
                put("enableNavigationModule", prefs.enableNavigationModule)
                put("enableMediaModule", prefs.enableMediaModule)
                put("enableTimersModule", prefs.enableTimersModule)
                put("enableAudioRecorderModule", prefs.enableAudioRecorderModule)
                put("enableBatteryBluetoothModule", prefs.enableBatteryBluetoothModule)
                put("deviceProfileId", prefs.deviceProfileId)
                put("compactDoubleTapAction", prefs.compactDoubleTapAction.name)
                put("compactHorizontalSwipeAction", prefs.compactHorizontalSwipeAction.name)
                put("visualizerStyle", prefs.visualizerStyle.name)
                put("enableEdgeVipGlow", prefs.enableEdgeVipGlow)
                put("enableContextSmartGestures", prefs.enableContextSmartGestures)
                put("enableSmartFullscreenSuppression", prefs.enableSmartFullscreenSuppression)
                put("enableShareShelf", prefs.enableShareShelf)
                put("enableOutdoorHighContrast", prefs.enableOutdoorHighContrast)
                put("appCapsuleProfiles", JSONObject().apply {
                    prefs.appCapsuleProfiles.forEach { (pkg, profile) -> put(pkg, profile.name) }
                })
                put("fullPanelShowHeaderCount", prefs.fullPanelShowHeaderCount)
                put("fullPanelShowSubTabs", prefs.fullPanelShowSubTabs)
                put("fullPanelShowEventSwitcher", prefs.fullPanelShowEventSwitcher)
                put("fullPanelShowPauseBar", prefs.fullPanelShowPauseBar)
                put("fullPanelShowTimerPresets", prefs.fullPanelShowTimerPresets)
                put("fullPanelShowQuickTools", prefs.fullPanelShowQuickTools)
                put("fullPanelTimerPresetsSec", JSONArray(normalizeTimerPresetsSec(prefs.fullPanelTimerPresetsSec)))
                put("fullPanelQuickTools", JSONArray(normalizeFullPanelTools(prefs.fullPanelQuickTools)))
                put("glyphCallPattern", prefs.glyphCallPattern.name)
                put("glyphCallIntensity", prefs.glyphCallIntensity.toDouble())
                put("glyphVipPattern", prefs.glyphVipPattern.name)
                put("glyphVipIntensity", prefs.glyphVipIntensity.toDouble())
                put("glyphDeliveryPattern", prefs.glyphDeliveryPattern.name)
                put("glyphDeliveryIntensity", prefs.glyphDeliveryIntensity.toDouble())
                put("appGlyphPatterns", JSONObject().apply {
                    prefs.appGlyphPatterns.forEach { (pkg, pattern) -> put(pkg, pattern.name) }
                })
            }
            return root.toString(2)
        }

        fun importConfigJson(
            rawJson: String,
            current: IslandPreferences = IslandPreferences(),
        ): IslandPreferences? = runCatching {
            val obj = JSONObject(rawJson)
            if (!obj.has("accentColorId") && !obj.has("capsuleDensity") && !obj.has("schemaVersion")) {
                return@runCatching null
            }

            fun readSafeString(key: String, fallback: String, maxLen: Int = 128): String {
                if (!obj.has(key) || obj.isNull(key)) return fallback
                return obj.optString(key).trim().take(maxLen).ifBlank { fallback }
            }

            fun readStringList(
                key: String,
                fallback: List<String>,
                maxItems: Int = 200,
                maxItemLength: Int = 128,
            ): List<String> {
                val arr = obj.optJSONArray(key) ?: return fallback
                val limit = arr.length().coerceAtMost(maxItems)
                val result = (0 until limit).mapNotNull { idx ->
                    if (arr.isNull(idx)) {
                        null
                    } else {
                        arr.optString(idx).trim().take(maxItemLength).takeIf { it.isNotBlank() }
                    }
                }
                return if (result.isEmpty() && fallback.isNotEmpty()) fallback else result
            }

            val parsedPriority = readStringList(
                "priorityOrder",
                current.priorityOrder.map { it.name },
                maxItems = 16,
                maxItemLength = 48,
            ).mapNotNull { name -> IslandEventCategory.entries.firstOrNull { it.name == name } }
            val normalizedPriority = (parsedPriority + IslandEventCategory.DEFAULT_PRIORITY).distinct()

            val rulesObj = obj.optJSONObject("appNotificationRules")
            val parsedRules = if (rulesObj != null) mutableMapOf<String, AppNotificationRule>() else current.appNotificationRules.toMutableMap()
            rulesObj?.let { mapObj ->
                val keys = mapObj.keys()
                var count = 0
                while (keys.hasNext() && count < 500) {
                    val rawKey = keys.next()
                    val pkg = rawKey.trim().take(160)
                    val ruleName = mapObj.optString(rawKey)
                    val rule = AppNotificationRule.entries.firstOrNull { it.name == ruleName }
                    if (pkg.isNotBlank() && rule != null) {
                        parsedRules[pkg] = rule
                        count++
                    }
                }
            }
            val parsedBlocked = if (rulesObj != null) {
                parsedRules.filterValues { it == AppNotificationRule.BLOCKED }.keys.toSet()
            } else {
                current.blockedNotificationPackages
            }

            val importedLandscape = obj.optString("landscapeBehavior").let { name ->
                LandscapeBehavior.entries.firstOrNull { it.name == name }
            } ?: if (obj.has("hideInLandscapeFullscreen")) {
                if (obj.optBoolean("hideInLandscapeFullscreen", true)) {
                    LandscapeBehavior.HIDE
                } else {
                    LandscapeBehavior.STAY_TOP
                }
            } else {
                current.effectiveLandscapeBehavior()
            }

                val capsuleProfilesObj = obj.optJSONObject("appCapsuleProfiles")
                val parsedCapsuleProfiles = if (capsuleProfilesObj != null) {
                    mutableMapOf<String, AppCapsuleProfile>()
                } else {
                    current.appCapsuleProfiles.toMutableMap()
                }
                capsuleProfilesObj?.let { profObj ->
                    val keys = profObj.keys()
                    var count = 0
                    while (keys.hasNext() && count < 500) {
                        val rawKey = keys.next()
                        val pkg = rawKey.trim().take(160)
                        val profName = profObj.optString(rawKey)
                        val profile = AppCapsuleProfile.entries.firstOrNull { it.name == profName }
                        if (pkg.isNotBlank() && profile != null) {
                            parsedCapsuleProfiles[pkg] = profile
                            count++
                        }
                    }
                }

                val glyphPatternsObj = obj.optJSONObject("appGlyphPatterns")
                val parsedGlyphPatterns = if (glyphPatternsObj != null) {
                    mutableMapOf<String, GlyphPatternStyle>()
                } else {
                    current.appGlyphPatterns.toMutableMap()
                }
                glyphPatternsObj?.let { glyphObj ->
                    val keys = glyphObj.keys()
                    var count = 0
                    while (keys.hasNext() && count < 500) {
                        val rawKey = keys.next()
                        val pkg = rawKey.trim().take(160)
                        val styleName = glyphObj.optString(rawKey)
                        val style = GlyphPatternStyle.entries.firstOrNull { it.name == styleName }
                        if (pkg.isNotBlank() && style != null) {
                            parsedGlyphPatterns[pkg] = style
                            count++
                        }
                    }
                }

                current.copy(
                    appLanguage = if (obj.has("appLanguage") && !obj.isNull("appLanguage")) {
                        val code = obj.optString("appLanguage").trim()
                        if (code.isNotBlank()) AppLanguage.fromCode(code) else current.appLanguage
                    } else {
                        current.appLanguage
                    },
                    overlayRenderMode = OverlayRenderMode.entries.firstOrNull {
                        it.name == obj.optString("overlayRenderMode")
                    } ?: current.overlayRenderMode,
                    capsuleDensity = CapsuleDensity.entries.firstOrNull {
                        it.name == obj.optString("capsuleDensity")
                    } ?: current.capsuleDensity,
                    compactWidthDp = safeJsonFloat(obj, "compactWidthDp", current.compactWidthDp, 96f, 200f),
                    compactHeightDp = safeJsonFloat(obj, "compactHeightDp", current.compactHeightDp, 28f, 48f),
                    verticalOffsetDp = safeJsonFloat(obj, "verticalOffsetDp", current.verticalOffsetDp, -30f, 32f),
                    horizontalOffsetDp = safeJsonFloat(obj, "horizontalOffsetDp", current.horizontalOffsetDp, -60f, 60f),
                    cornerRadiusDp = safeJsonFloat(obj, "cornerRadiusDp", current.cornerRadiusDp, 12f, 36f),
                    transparencyAlpha = safeJsonFloat(obj, "transparencyAlpha", current.transparencyAlpha, 0.6f, 1.0f),
                    accentColorId = readSafeString("accentColorId", current.accentColorId),
                    showCameraCutoutHole = obj.optBoolean("showCameraCutoutHole", current.showCameraCutoutHole),
                    expandBelowCamera = obj.optBoolean("expandBelowCamera", current.expandBelowCamera),
                    enableSplitPill = obj.optBoolean("enableSplitPill", current.enableSplitPill),
                    enableLiquidMetaball = obj.optBoolean("enableLiquidMetaball", current.enableLiquidMetaball),
                    enableRealAudioVisualizer = obj.optBoolean("enableRealAudioVisualizer", current.enableRealAudioVisualizer),
                    enableAlbumArtTinting = obj.optBoolean("enableAlbumArtTinting", current.enableAlbumArtTinting),
                    enableMarqueeText = obj.optBoolean("enableMarqueeText", current.enableMarqueeText),
                    animationProfile = AnimationProfile.entries.firstOrNull {
                        it.name == obj.optString("animationProfile")
                    } ?: current.animationProfile,
                    animationSpeed = safeJsonFloat(obj, "animationSpeed", current.animationSpeed, 0.6f, 1.6f),
                    animationIntensity = safeJsonFloat(obj, "animationIntensity", current.animationIntensity, 0.3f, 1.5f),
                    enableDotMatrixEffects = obj.optBoolean("enableDotMatrixEffects", current.enableDotMatrixEffects),
                    enableMicroInteractions = obj.optBoolean("enableMicroInteractions", current.enableMicroInteractions),
                    enableHaptics = obj.optBoolean("enableHaptics", current.enableHaptics),
                    enableBounceFeedback = obj.optBoolean("enableBounceFeedback", current.enableBounceFeedback),
                    autoExpandOnEvent = obj.optBoolean("autoExpandOnEvent", current.autoExpandOnEvent),
                    notificationDurationSec = obj.optInt("notificationDurationSec", current.notificationDurationSec).coerceIn(2, 20),
                    autoCollapseSec = obj.optInt("autoCollapseSec", current.autoCollapseSec).coerceIn(3, 25),
                    tapAction = IslandTapAction.entries.firstOrNull {
                        it.name == obj.optString("tapAction")
                    } ?: current.tapAction,
                    longPressAction = IslandLongPressAction.entries.firstOrNull {
                        it.name == obj.optString("longPressAction")
                    } ?: current.longPressAction,
                    dismissSwipeBehavior = DismissSwipeBehavior.entries.firstOrNull {
                        it.name == obj.optString("dismissSwipeBehavior")
                    } ?: current.dismissSwipeBehavior,
                    multiEventMode = MultiEventMode.entries.firstOrNull {
                        it.name == obj.optString("multiEventMode")
                    } ?: current.multiEventMode,
                    queueBehaviorMode = QueueBehaviorMode.entries.firstOrNull {
                        it.name == obj.optString("queueBehaviorMode")
                    } ?: current.queueBehaviorMode,
                    notificationSuppressionMode = NotificationSuppressionMode.entries.firstOrNull {
                        it.name == obj.optString("notificationSuppressionMode")
                    } ?: current.notificationSuppressionMode,
                    landscapeBehavior = importedLandscape,
                    hideWhenStatusBarHidden = obj.optBoolean("hideWhenStatusBarHidden", current.hideWhenStatusBarHidden),
                    hideWhenIdle = obj.optBoolean("hideWhenIdle", current.hideWhenIdle),
                    privacyMaskNotifications = obj.optBoolean("privacyMaskNotifications", current.privacyMaskNotifications),
                    privacyMaskOnLockscreen = obj.optBoolean("privacyMaskOnLockscreen", current.privacyMaskOnLockscreen),
                    hideOnLockscreen = obj.optBoolean("hideOnLockscreen", current.hideOnLockscreen),
                    showSystemModeAlerts = obj.optBoolean("showSystemModeAlerts", current.showSystemModeAlerts),
                    enableQuickReplies = obj.optBoolean("enableQuickReplies", current.enableQuickReplies),
                    enableVoiceQuickReply = obj.optBoolean("enableVoiceQuickReply", current.enableVoiceQuickReply),
                    enableOtpDetector = obj.optBoolean("enableOtpDetector", current.enableOtpDetector),
                    enableSmartNotifGrouping = obj.optBoolean("enableSmartNotifGrouping", current.enableSmartNotifGrouping),
                    autoDndOnPomodoro = obj.optBoolean("autoDndOnPomodoro", current.autoDndOnPomodoro),
                    showBluetoothAudioBattery = obj.optBoolean("showBluetoothAudioBattery", current.showBluetoothAudioBattery),
                    edgeSwipeControl = EdgeSwipeControlMode.entries.firstOrNull {
                        it.name == obj.optString("edgeSwipeControl")
                    } ?: current.edgeSwipeControl,
                    enableGlyphSync = obj.optBoolean("enableGlyphSync", current.enableGlyphSync),
                    enableGlyphProgressBar = obj.optBoolean("enableGlyphProgressBar", current.enableGlyphProgressBar),
                    essentialPackages = if (obj.has("essentialPackages")) {
                        readStringList("essentialPackages", emptyList(), maxItems = 200, maxItemLength = 160).toSet()
                    } else {
                        current.essentialPackages
                    },
                    essentialSenders = if (obj.has("essentialSenders")) {
                        readStringList("essentialSenders", emptyList(), maxItems = 64, maxItemLength = 48)
                            .distinctBy { it.lowercase() }
                            .take(8)
                    } else {
                        current.essentialSenders
                    },
                    enableOptimalChargeAlarm = obj.optBoolean("enableOptimalChargeAlarm", current.enableOptimalChargeAlarm),
                    optimalChargeTargetPercent = obj.optInt("optimalChargeTargetPercent", current.optimalChargeTargetPercent).coerceIn(70, 100),
                    enableClipVault = obj.optBoolean("enableClipVault", current.enableClipVault),
                    enableBurstAntiSpam = obj.optBoolean("enableBurstAntiSpam", current.enableBurstAntiSpam),
                    enableLiveActivities = obj.optBoolean("enableLiveActivities", current.enableLiveActivities),
                    enableNetworkSpeedMonitor = obj.optBoolean("enableNetworkSpeedMonitor", current.enableNetworkSpeedMonitor),
                    updateRepoSlug = readSafeString("updateRepoSlug", current.updateRepoSlug, maxLen = 128),
                    autoCheckUpdates = obj.optBoolean("autoCheckUpdates", current.autoCheckUpdates),
                    priorityOrder = normalizedPriority,
                    quickReplyPresets = readStringList("quickReplyPresets", current.quickReplyPresets, maxItems = 8, maxItemLength = 40).take(3),
                    standbyShortcuts = readStringList("standbyShortcuts", current.standbyShortcuts, maxItems = 8, maxItemLength = 48).take(4),
                    enableAodMinimalMode = obj.optBoolean("enableAodMinimalMode", current.enableAodMinimalMode),
                    enableAodBurnInShift = obj.optBoolean("enableAodBurnInShift", current.enableAodBurnInShift),
                    enableCallsModule = obj.optBoolean("enableCallsModule", current.enableCallsModule),
                    enableNavigationModule = obj.optBoolean("enableNavigationModule", current.enableNavigationModule),
                    enableMediaModule = obj.optBoolean("enableMediaModule", current.enableMediaModule),
                    enableTimersModule = obj.optBoolean("enableTimersModule", current.enableTimersModule),
                    enableAudioRecorderModule = obj.optBoolean("enableAudioRecorderModule", current.enableAudioRecorderModule),
                    enableBatteryBluetoothModule = obj.optBoolean("enableBatteryBluetoothModule", current.enableBatteryBluetoothModule),
                    deviceProfileId = readSafeString("deviceProfileId", current.deviceProfileId, maxLen = 48),
                    compactDoubleTapAction = CompactDoubleTapAction.entries.firstOrNull {
                        it.name == obj.optString("compactDoubleTapAction")
                    } ?: current.compactDoubleTapAction,
                    compactHorizontalSwipeAction = CompactSwipeAction.entries.firstOrNull {
                        it.name == obj.optString("compactHorizontalSwipeAction")
                    } ?: current.compactHorizontalSwipeAction,
                    visualizerStyle = VisualizerStyle.entries.firstOrNull {
                        it.name == obj.optString("visualizerStyle")
                    } ?: current.visualizerStyle,
                    enableEdgeVipGlow = obj.optBoolean("enableEdgeVipGlow", current.enableEdgeVipGlow),
                    enableContextSmartGestures = obj.optBoolean("enableContextSmartGestures", current.enableContextSmartGestures),
                    enableSmartFullscreenSuppression = obj.optBoolean("enableSmartFullscreenSuppression", current.enableSmartFullscreenSuppression),
                    enableShareShelf = obj.optBoolean("enableShareShelf", current.enableShareShelf),
                    enableOutdoorHighContrast = obj.optBoolean("enableOutdoorHighContrast", current.enableOutdoorHighContrast),
                    fullPanelShowHeaderCount = obj.optBoolean("fullPanelShowHeaderCount", current.fullPanelShowHeaderCount),
                    fullPanelShowSubTabs = obj.optBoolean("fullPanelShowSubTabs", current.fullPanelShowSubTabs),
                    fullPanelShowEventSwitcher = obj.optBoolean("fullPanelShowEventSwitcher", current.fullPanelShowEventSwitcher),
                    fullPanelShowPauseBar = obj.optBoolean("fullPanelShowPauseBar", current.fullPanelShowPauseBar),
                    fullPanelShowTimerPresets = obj.optBoolean("fullPanelShowTimerPresets", current.fullPanelShowTimerPresets),
                    fullPanelShowQuickTools = obj.optBoolean("fullPanelShowQuickTools", current.fullPanelShowQuickTools),
                    fullPanelTimerPresetsSec = obj.optJSONArray("fullPanelTimerPresetsSec")?.let { arr ->
                        (0 until arr.length().coerceAtMost(8)).mapNotNull { idx ->
                            val v = arr.optInt(idx, -1)
                            if (v > 0) v else null
                        }.let(::normalizeTimerPresetsSec)
                    } ?: current.fullPanelTimerPresetsSec,
                    fullPanelQuickTools = if (obj.has("fullPanelQuickTools")) {
                        readStringList("fullPanelQuickTools", current.fullPanelQuickTools, maxItems = 8, maxItemLength = 32)
                            .let(::normalizeFullPanelTools)
                    } else {
                        current.fullPanelQuickTools
                    },
                    glyphCallPattern = GlyphPatternStyle.entries.firstOrNull {
                        it.name == obj.optString("glyphCallPattern")
                    } ?: current.glyphCallPattern,
                    glyphCallIntensity = safeJsonFloat(obj, "glyphCallIntensity", current.glyphCallIntensity, 0.25f, 1.0f),
                    glyphVipPattern = GlyphPatternStyle.entries.firstOrNull {
                        it.name == obj.optString("glyphVipPattern")
                    } ?: current.glyphVipPattern,
                    glyphVipIntensity = safeJsonFloat(obj, "glyphVipIntensity", current.glyphVipIntensity, 0.25f, 1.0f),
                    glyphDeliveryPattern = GlyphPatternStyle.entries.firstOrNull {
                        it.name == obj.optString("glyphDeliveryPattern")
                    } ?: current.glyphDeliveryPattern,
                    glyphDeliveryIntensity = safeJsonFloat(obj, "glyphDeliveryIntensity", current.glyphDeliveryIntensity, 0.25f, 1.0f),
                    appGlyphPatterns = parsedGlyphPatterns,
                    notificationKeywordFilters = if (obj.has("notificationKeywordFilters")) {
                        readStringList("notificationKeywordFilters", emptyList(), maxItems = 64, maxItemLength = 48)
                            .map { it.lowercase() }
                            .distinct()
                            .take(20)
                    } else {
                        current.notificationKeywordFilters
                    },
                    appNotificationRules = parsedRules,
                    appCapsuleProfiles = parsedCapsuleProfiles,
                    blockedNotificationPackages = parsedBlocked,
                )
            }.getOrNull()
    }
}
