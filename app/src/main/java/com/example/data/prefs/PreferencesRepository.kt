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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dot_island_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val OVERLAY_RENDER_MODE = stringPreferencesKey("overlay_render_mode")

        val COMPACT_WIDTH_DP = floatPreferencesKey("compact_width_dp")
        val COMPACT_HEIGHT_DP = floatPreferencesKey("compact_height_dp")
        val VERTICAL_OFFSET_DP = floatPreferencesKey("vertical_offset_dp")
        val HORIZONTAL_OFFSET_DP = floatPreferencesKey("horizontal_offset_dp")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val TRANSPARENCY_ALPHA = floatPreferencesKey("transparency_alpha")
        val ACCENT_COLOR_ID = stringPreferencesKey("accent_color_id")
        val SHOW_CAMERA_CUTOUT = booleanPreferencesKey("show_camera_cutout")
        val EXPAND_BELOW_CAMERA = booleanPreferencesKey("expand_below_camera")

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
        val MULTI_EVENT_MODE = stringPreferencesKey("multi_event_mode")
        val NOTIFICATION_SUPPRESSION_MODE = stringPreferencesKey("notification_suppression_mode")
        val HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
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
        val QUICK_REPLY_PRESETS = stringPreferencesKey("quick_reply_presets")
        val EDGE_SWIPE_CONTROL = stringPreferencesKey("edge_swipe_control")
        val STANDBY_SHORTCUTS = stringPreferencesKey("standby_shortcuts")
        val ENABLE_GLYPH_SYNC = booleanPreferencesKey("enable_glyph_sync")
        val ENABLE_NETWORK_SPEED_MONITOR = booleanPreferencesKey("enable_network_speed_monitor")

        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val APP_NOTIFICATION_RULES = stringPreferencesKey("app_notification_rules")
    }

    val preferencesFlow: Flow<IslandPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { mapPrefs(it) }

    suspend fun update(transform: (IslandPreferences) -> IslandPreferences) {
        context.dataStore.edit { prefs ->
            val before = mapPrefs(prefs)
            val updated = transform(before)
            val normalizedPriority = (updated.priorityOrder + IslandEventCategory.DEFAULT_PRIORITY).distinct()

            val syncedRules = updated.appNotificationRules.toMutableMap()
            if (updated.appNotificationRules != before.appNotificationRules) {
                // Rule map changed explicitly: remove non-BLOCKED entries from blockedNotificationPackages
            } else if (updated.blockedNotificationPackages != before.blockedNotificationPackages) {
                // Legacy/direct update to blockedNotificationPackages: mirror additions and removals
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

            prefs[Keys.ISLAND_ENABLED] = updated.islandEnabled
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            prefs[Keys.OVERLAY_RENDER_MODE] = updated.overlayRenderMode.name
            prefs[Keys.COMPACT_WIDTH_DP] = updated.compactWidthDp
            prefs[Keys.COMPACT_HEIGHT_DP] = updated.compactHeightDp
            prefs[Keys.VERTICAL_OFFSET_DP] = updated.verticalOffsetDp
            prefs[Keys.HORIZONTAL_OFFSET_DP] = updated.horizontalOffsetDp
            prefs[Keys.CORNER_RADIUS_DP] = updated.cornerRadiusDp
            prefs[Keys.TRANSPARENCY_ALPHA] = updated.transparencyAlpha
            prefs[Keys.ACCENT_COLOR_ID] = updated.accentColorId
            prefs[Keys.SHOW_CAMERA_CUTOUT] = updated.showCameraCutoutHole
            prefs[Keys.EXPAND_BELOW_CAMERA] = updated.expandBelowCamera
            prefs[Keys.ANIMATION_PROFILE] = updated.animationProfile.name
            prefs[Keys.ANIMATION_SPEED] = updated.animationSpeed
            prefs[Keys.ANIMATION_INTENSITY] = updated.animationIntensity
            prefs[Keys.DOT_MATRIX_EFFECTS] = updated.enableDotMatrixEffects
            prefs[Keys.MICRO_INTERACTIONS] = updated.enableMicroInteractions
            prefs[Keys.HAPTICS_ENABLED] = updated.enableHaptics
            prefs[Keys.AUTO_EXPAND] = updated.autoExpandOnEvent
            prefs[Keys.NOTIFICATION_DURATION_SEC] = updated.notificationDurationSec
            prefs[Keys.AUTO_COLLAPSE_SEC] = updated.autoCollapseSec
            prefs[Keys.TAP_ACTION] = updated.tapAction.name
            prefs[Keys.LONG_PRESS_ACTION] = updated.longPressAction.name
            prefs[Keys.MULTI_EVENT_MODE] = updated.multiEventMode.name
            prefs[Keys.NOTIFICATION_SUPPRESSION_MODE] = updated.notificationSuppressionMode.name
            prefs[Keys.HIDE_LANDSCAPE] = updated.hideInLandscapeFullscreen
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
            prefs[Keys.QUICK_REPLY_PRESETS] = encodeStringList(updated.quickReplyPresets)
            prefs[Keys.EDGE_SWIPE_CONTROL] = updated.edgeSwipeControl.name
            prefs[Keys.STANDBY_SHORTCUTS] = encodeStringList(updated.standbyShortcuts)
            prefs[Keys.ENABLE_GLYPH_SYNC] = updated.enableGlyphSync
            prefs[Keys.ENABLE_NETWORK_SPEED_MONITOR] = updated.enableNetworkSpeedMonitor

            prefs[Keys.BLOCKED_PACKAGES] = syncedBlocked
            prefs[Keys.APP_NOTIFICATION_RULES] = encodeAppRules(syncedRules)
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

    suspend fun resetAppearanceDefaults() {
        update {
            it.copy(
                compactWidthDp = 136f,
                compactHeightDp = 36f,
                verticalOffsetDp = 0f,
                horizontalOffsetDp = 0f,
                cornerRadiusDp = 24f,
                transparencyAlpha = 0.94f,
                accentColorId = "nothing_red",
                showCameraCutoutHole = true,
                expandBelowCamera = true,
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
        return IslandPreferences(
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            overlayRenderMode = prefs[Keys.OVERLAY_RENDER_MODE]?.let { name ->
                OverlayRenderMode.entries.firstOrNull { it.name == name }
            } ?: OverlayRenderMode.AUTO_HYBRID,
            compactWidthDp = prefs[Keys.COMPACT_WIDTH_DP] ?: 136f,
            compactHeightDp = prefs[Keys.COMPACT_HEIGHT_DP] ?: 36f,
            verticalOffsetDp = prefs[Keys.VERTICAL_OFFSET_DP] ?: 0f,
            horizontalOffsetDp = prefs[Keys.HORIZONTAL_OFFSET_DP] ?: 0f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS_DP] ?: 24f,
            transparencyAlpha = prefs[Keys.TRANSPARENCY_ALPHA] ?: 0.94f,
            accentColorId = prefs[Keys.ACCENT_COLOR_ID] ?: "nothing_red",
            showCameraCutoutHole = prefs[Keys.SHOW_CAMERA_CUTOUT] ?: true,
            expandBelowCamera = prefs[Keys.EXPAND_BELOW_CAMERA] ?: true,
            enableSplitPill = prefs[Keys.ENABLE_SPLIT_PILL] ?: true,
            enableAlbumArtTinting = prefs[Keys.ENABLE_ALBUM_ART_TINT] ?: true,
            enableMarqueeText = prefs[Keys.ENABLE_MARQUEE_TEXT] ?: true,
            animationProfile = prefs[Keys.ANIMATION_PROFILE]?.let { name ->
                AnimationProfile.entries.firstOrNull { it.name == name }
            } ?: AnimationProfile.ULTRA,
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
            animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 1.0f,
            enableDotMatrixEffects = prefs[Keys.DOT_MATRIX_EFFECTS] ?: true,
            enableMicroInteractions = prefs[Keys.MICRO_INTERACTIONS] ?: true,
            enableHaptics = prefs[Keys.HAPTICS_ENABLED] ?: true,
            enableBounceFeedback = prefs[Keys.ENABLE_BOUNCE_FEEDBACK] ?: true,
            autoExpandOnEvent = prefs[Keys.AUTO_EXPAND] ?: true,
            notificationDurationSec = prefs[Keys.NOTIFICATION_DURATION_SEC] ?: 5,
            autoCollapseSec = prefs[Keys.AUTO_COLLAPSE_SEC] ?: 6,
            tapAction = prefs[Keys.TAP_ACTION]?.let { name ->
                IslandTapAction.entries.firstOrNull { it.name == name }
            } ?: IslandTapAction.EXPAND_INTERACTIVE,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { name ->
                IslandLongPressAction.entries.firstOrNull { it.name == name }
            } ?: IslandLongPressAction.OPEN_FULL_PANEL,
            multiEventMode = prefs[Keys.MULTI_EVENT_MODE]?.let { name ->
                MultiEventMode.entries.firstOrNull { it.name == name }
            } ?: MultiEventMode.SHOW_COUNT_BADGE,
            queueBehaviorMode = prefs[Keys.QUEUE_BEHAVIOR_MODE]?.let { name ->
                QueueBehaviorMode.entries.firstOrNull { it.name == name }
            } ?: QueueBehaviorMode.LATEST_FIRST,
            notificationSuppressionMode = prefs[Keys.NOTIFICATION_SUPPRESSION_MODE]?.let { name ->
                NotificationSuppressionMode.entries.firstOrNull { it.name == name }
            } ?: NotificationSuppressionMode.HEADS_UP_ONLY,
            hideInLandscapeFullscreen = prefs[Keys.HIDE_LANDSCAPE] ?: true,
            hideWhenIdle = prefs[Keys.HIDE_WHEN_IDLE] ?: false,
            privacyMaskNotifications = prefs[Keys.PRIVACY_MASK_NOTIFS] ?: false,
            privacyMaskOnLockscreen = prefs[Keys.PRIVACY_MASK_LOCKSCREEN] ?: true,
            hideOnLockscreen = prefs[Keys.HIDE_ON_LOCKSCREEN] ?: false,
            showSystemModeAlerts = prefs[Keys.SHOW_SYSTEM_MODE_ALERTS] ?: true,
            priorityOrder = decodePriorityOrder(prefs[Keys.PRIORITY_ORDER]),
            enableQuickReplies = prefs[Keys.ENABLE_QUICK_REPLIES] ?: true,
            quickReplyPresets = decodeStringList(
                prefs[Keys.QUICK_REPLY_PRESETS],
                fallback = StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES,
            ),
            edgeSwipeControl = prefs[Keys.EDGE_SWIPE_CONTROL]?.let { name ->
                EdgeSwipeControlMode.entries.firstOrNull { it.name == name }
            } ?: EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT,
            standbyShortcuts = decodeStringList(
                prefs[Keys.STANDBY_SHORTCUTS],
                fallback = StandbyShortcutCatalog.DEFAULT_SHORTCUTS,
            ),
            enableGlyphSync = prefs[Keys.ENABLE_GLYPH_SYNC] ?: false,
            enableNetworkSpeedMonitor = prefs[Keys.ENABLE_NETWORK_SPEED_MONITOR] ?: true,
            blockedNotificationPackages = blocked,
            appNotificationRules = decodedRules,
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
}
