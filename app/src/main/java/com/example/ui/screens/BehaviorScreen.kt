package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.system.InstalledAppInfo
import com.example.core.system.NothingDevicePreset
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.FullPanelToolCatalog
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.QueueBehaviorMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEventCategory
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingOptionChips
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.components.UnifiedSearchFilterBar
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.BehaviorStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotIslandMotion
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class BehaviorQuickFilter {
    ALL,
    MODIFIED;

    fun label(strings: BehaviorStrings): String = when (this) {
        ALL -> strings.filterAllCategories
        MODIFIED -> strings.filterModifiedOnly
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BehaviorScreen(
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
    isGlyphHardwareAvailable: Boolean,
    customRulesCount: Int,
    onAutoExpandChange: (Boolean) -> Unit,
    onNotificationDurationChange: (Int) -> Unit,
    onAutoCollapseChange: (Int) -> Unit,
    onTapActionChange: (IslandTapAction) -> Unit,
    onLongPressActionChange: (IslandLongPressAction) -> Unit,
    onDismissSwipeBehaviorChange: (DismissSwipeBehavior) -> Unit,
    onMultiEventModeChange: (MultiEventMode) -> Unit,
    onQueueBehaviorModeChange: (QueueBehaviorMode) -> Unit,
    onNotificationSuppressionModeChange: (NotificationSuppressionMode) -> Unit,
    onOverlayRenderModeChange: (OverlayRenderMode) -> Unit,
    onLandscapeBehaviorChange: (LandscapeBehavior) -> Unit,
    onHideWhenStatusBarHiddenChange: (Boolean) -> Unit,
    onHideWhenIdleChange: (Boolean) -> Unit,
    onPrivacyMaskChange: (Boolean) -> Unit,
    onPrivacyMaskLockscreenChange: (Boolean) -> Unit,
    onHideOnLockscreenChange: (Boolean) -> Unit,
    onSystemModeAlertsChange: (Boolean) -> Unit,
    onEnableQuickRepliesChange: (Boolean) -> Unit,
    onEnableVoiceQuickReplyChange: (Boolean) -> Unit,
    onEnableOtpDetectorChange: (Boolean) -> Unit,
    onEnableSmartNotifGroupingChange: (Boolean) -> Unit,
    onAutoDndOnPomodoroChange: (Boolean) -> Unit,
    onShowBluetoothAudioBatteryChange: (Boolean) -> Unit,
    onUpdateQuickReplyPresets: (List<String>) -> Unit,
    onEdgeSwipeControlChange: (EdgeSwipeControlMode) -> Unit,
    onToggleStandbyShortcut: (String) -> Unit,
    installedApps: List<InstalledAppInfo> = emptyList(),
    onSetStandbyShortcutAtSlot: (Int, String) -> Unit = { _, _ -> },
    onMoveStandbyShortcut: (Int, Int) -> Unit = { _, _ -> },
    onResetStandbyShortcuts: () -> Unit = {},
    onEnableGlyphSyncChange: (Boolean) -> Unit,
    onTestGlyphPulse: () -> Unit,
    onEnableNetworkSpeedMonitorChange: (Boolean) -> Unit,
    onEnableGlyphProgressBarChange: (Boolean) -> Unit = {},
    onAddEssentialSender: (String) -> Unit = {},
    onRemoveEssentialSender: (String) -> Unit = {},
    onEnableOptimalChargeAlarmChange: (Boolean) -> Unit = {},
    onOptimalChargeTargetPercentChange: (Int) -> Unit = {},
    onEnableClipVaultChange: (Boolean) -> Unit = {},
    onEnableBurstAntiSpamChange: (Boolean) -> Unit = {},
    onEnableLiveActivitiesChange: (Boolean) -> Unit = {},
    onMovePriorityUp: (IslandEventCategory) -> Unit,
    onMovePriorityDown: (IslandEventCategory) -> Unit,
    onOpenAppsFilter: () -> Unit,
    contentPadding: PaddingValues,
    onDoubleTapActionChange: (CompactDoubleTapAction) -> Unit = {},
    onHorizontalSwipeActionChange: (CompactSwipeAction) -> Unit = {},
    onCallsModuleChange: (Boolean) -> Unit = {},
    onNavigationModuleChange: (Boolean) -> Unit = {},
    onMediaModuleChange: (Boolean) -> Unit = {},
    onTimersModuleChange: (Boolean) -> Unit = {},
    onAudioRecorderModuleChange: (Boolean) -> Unit = {},
    onBatteryBluetoothModuleChange: (Boolean) -> Unit = {},
    onContextSmartGesturesChange: (Boolean) -> Unit = {},
    onSmartFullscreenSuppressionChange: (Boolean) -> Unit = {},
    onShareShelfChange: (Boolean) -> Unit = {},
    onGlyphCallPatternChange: (GlyphPatternStyle) -> Unit = {},
    onGlyphCallIntensityChange: (Float) -> Unit = {},
    onGlyphVipPatternChange: (GlyphPatternStyle) -> Unit = {},
    onGlyphVipIntensityChange: (Float) -> Unit = {},
    onGlyphDeliveryPatternChange: (GlyphPatternStyle) -> Unit = {},
    onGlyphDeliveryIntensityChange: (Float) -> Unit = {},
    onTestGlyphContextPreview: (GlyphPatternStyle, Float) -> Unit = { _, _ -> },
    onFullPanelShowHeaderCountChange: (Boolean) -> Unit = {},
    onFullPanelShowSubTabsChange: (Boolean) -> Unit = {},
    onFullPanelShowEventSwitcherChange: (Boolean) -> Unit = {},
    onFullPanelShowPauseBarChange: (Boolean) -> Unit = {},
    onFullPanelShowTimerPresetsChange: (Boolean) -> Unit = {},
    onFullPanelShowQuickToolsChange: (Boolean) -> Unit = {},
    onToggleFullPanelTimerPresetSec: (Int) -> Unit = {},
    onToggleFullPanelQuickTool: (String) -> Unit = {},
    onMoveFullPanelQuickTool: (Int, Int) -> Unit = { _, _ -> },
    onResetFullPanelDefaults: () -> Unit = {},
) {
    val accent = LocalIslandAccent.current
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.behavior
    val islandStrings = appStrings.island
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    var showPresetsEditor by remember { mutableStateOf(false) }
    var editingShortcutSlot by remember { mutableStateOf<Int?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf(BehaviorQuickFilter.ALL) }
    var essentialSenderDraft by remember { mutableStateOf("") }
    var glyphPulseSent by remember { mutableStateOf(false) }
    var quickRepliesSaved by remember { mutableStateOf(false) }
    var advancedAlertsExpanded by rememberSaveable { mutableStateOf(false) }
    var advancedGesturesExpanded by rememberSaveable { mutableStateOf(false) }
    var advancedDisplayExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val defPrefs = remember { IslandPreferences() }

    val behaviorTabs = remember(strings) {
        listOf(
            strings.tabQueueAlerts,
            strings.tabGesturesReplies,
            strings.tabHardwareFocus,
            strings.tabDisplayPrivacy,
        )
    }

    LaunchedEffect(glyphPulseSent) {
        if (glyphPulseSent) {
            delay(1500L)
            glyphPulseSent = false
        }
    }

    LaunchedEffect(quickRepliesSaved) {
        if (quickRepliesSaved) {
            delay(2200L)
            quickRepliesSaved = false
        }
    }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.appName }
    }
    val appInfoMap = remember(installedApps) {
        installedApps.associateBy { it.packageName }
    }

    if (showPresetsEditor) {
        QuickReplyPresetsEditorDialog(
            initialPresets = prefs.quickReplyPresets,
            language = lang,
            strings = strings,
            onDismiss = { showPresetsEditor = false },
            onSave = { updated ->
                onUpdateQuickReplyPresets(updated)
                showPresetsEditor = false
                quickRepliesSaved = true
            },
        )
    }

    editingShortcutSlot?.let { slotIdx ->
        StandbyShortcutPickerDialog(
            slotIndex = slotIdx,
            currentShortcutId = prefs.standbyShortcuts.getOrNull(slotIdx),
            installedApps = installedApps,
            appLabelMap = appLabelMap,
            language = lang,
            strings = strings,
            onDismiss = { editingShortcutSlot = null },
            onSelectShortcut = { chosenId ->
                onSetStandbyShortcutAtSlot(slotIdx, chosenId)
                editingShortcutSlot = null
            },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val focusManager = LocalFocusManager.current
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("behavior_lazy_column"),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        text = strings.title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = strings.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            val q = searchQuery.trim()
            val isSearching = q.isNotEmpty()
            val isModifiedOnly = quickFilter == BehaviorQuickFilter.MODIFIED
            val isFilteredMode = isSearching || isModifiedOnly
            fun matchesQuery(vararg texts: String): Boolean =
                !isSearching || texts.any { it.contains(q, ignoreCase = true) }

            val showTab0 = isFilteredMode || selectedTab == 0
            val showTab1 = isFilteredMode || selectedTab == 1
            val showTab2 = isFilteredMode || selectedTab == 2
            val showTab3 = isFilteredMode || selectedTab == 3

            val showAppsCard = showTab0 &&
                (!isModifiedOnly || customRulesCount > 0 || prefs.notificationKeywordFilters.isNotEmpty()) &&
                matchesQuery(strings.appsCardTitle, strings.appsCardGlobalMode, strings.appRulesTitle, "apps", "filter", "reglas")
            val showIntel = showTab0 &&
                (!isModifiedOnly ||
                    prefs.enableOtpDetector != defPrefs.enableOtpDetector ||
                    prefs.enableSmartNotifGrouping != defPrefs.enableSmartNotifGrouping ||
                    prefs.enableBurstAntiSpam != defPrefs.enableBurstAntiSpam ||
                    prefs.enableLiveActivities != defPrefs.enableLiveActivities ||
                    prefs.enableClipVault != defPrefs.enableClipVault ||
                    prefs.enableShareShelf != defPrefs.enableShareShelf ||
                    prefs.autoExpandOnEvent != defPrefs.autoExpandOnEvent ||
                    prefs.notificationDurationSec != defPrefs.notificationDurationSec) &&
                matchesQuery(strings.intelligenceTitle, strings.otpLabel, strings.otpDesc, strings.groupingLabel, strings.burstAntiSpamLabel, strings.liveActivitiesLabel, strings.clipVaultLabel, strings.shareShelfLabel, strings.shareShelfDesc, strings.autoExpandLabel, strings.durationLabel, "otp", "clip", "shelf", "share")
            val showVip = showTab0 &&
                (!isModifiedOnly || prefs.essentialSenders.isNotEmpty() || prefs.essentialPackages.isNotEmpty()) &&
                matchesQuery(strings.vipSectionTitle, strings.vipCardTitle, strings.vipCardSub, strings.vipSendersTitle, "vip", "essential")
            val showQueue = showTab0 &&
                (!isModifiedOnly || prefs.queueBehaviorMode != defPrefs.queueBehaviorMode || prefs.priorityOrder != defPrefs.priorityOrder) &&
                matchesQuery(strings.queueSectionTitle, strings.priorityTitle, QueueBehaviorMode.entries.joinToString { it.label(lang) }, IslandEventCategory.entries.joinToString { it.displayName(lang) })
            val showSuppression = showTab0 &&
                (!isModifiedOnly || prefs.notificationSuppressionMode != defPrefs.notificationSuppressionMode) &&
                matchesQuery(strings.suppressionTitle, NotificationSuppressionMode.entries.joinToString { it.label(lang) + " " + it.description(lang) })

            val showGestures = showTab1 &&
                (!isModifiedOnly ||
                    prefs.tapAction != defPrefs.tapAction ||
                    prefs.longPressAction != defPrefs.longPressAction ||
                    prefs.compactDoubleTapAction != defPrefs.compactDoubleTapAction ||
                    prefs.compactHorizontalSwipeAction != defPrefs.compactHorizontalSwipeAction ||
                    prefs.dismissSwipeBehavior != defPrefs.dismissSwipeBehavior ||
                    prefs.multiEventMode != defPrefs.multiEventMode ||
                    prefs.enableContextSmartGestures != defPrefs.enableContextSmartGestures) &&
                matchesQuery(strings.gesturesSectionTitle, strings.tapActionTitle, strings.longPressTitle, strings.doubleTapTitle, strings.horizontalSwipeTitle, strings.dismissSwipeTitle, strings.multiEventTitle, strings.contextSmartGesturesLabel, strings.contextSmartGesturesDesc, CompactDoubleTapAction.entries.joinToString { it.label(lang) }, CompactSwipeAction.entries.joinToString { it.label(lang) }, "smart", "call", "timer")
            val showPresets = showTab1 &&
                (!isModifiedOnly ||
                    prefs.enableQuickReplies != defPrefs.enableQuickReplies ||
                    prefs.enableVoiceQuickReply != defPrefs.enableVoiceQuickReply ||
                    prefs.quickReplyPresets != StandbyShortcutCatalog.defaultQuickReplies(lang)) &&
                matchesQuery(strings.presetsSectionTitle, strings.quickRepliesEnableLabel, strings.voiceReplyLabel, strings.editPresetsBtn, prefs.quickReplyPresets.joinToString())
            val showEdge = showTab1 &&
                (!isModifiedOnly || prefs.edgeSwipeControl != defPrefs.edgeSwipeControl) &&
                matchesQuery(strings.edgeSectionTitle, strings.edgeSwipeTitle, EdgeSwipeControlMode.entries.joinToString { it.label(lang) + " " + it.description(lang) })

            val showPomodoro = showTab2 &&
                (!isModifiedOnly || prefs.autoDndOnPomodoro != defPrefs.autoDndOnPomodoro || prefs.showBluetoothAudioBattery != defPrefs.showBluetoothAudioBattery) &&
                matchesQuery(strings.pomodoroAudioHeader, strings.autoDndLabel, strings.autoDndDesc, strings.btBatteryLabel, strings.btBatteryDesc, "dnd", "bluetooth")
            val showStandby = showTab2 &&
                (!isModifiedOnly || prefs.standbyShortcuts != defPrefs.standbyShortcuts) &&
                matchesQuery(strings.standbySlotsHeader, strings.standbySubtitle, "standby", "shortcuts", "atajos")
            val showGlyph = showTab2 &&
                (!isModifiedOnly ||
                    prefs.enableGlyphSync != defPrefs.enableGlyphSync ||
                    prefs.enableGlyphProgressBar != defPrefs.enableGlyphProgressBar ||
                    prefs.glyphCallPattern != defPrefs.glyphCallPattern ||
                    prefs.glyphVipPattern != defPrefs.glyphVipPattern ||
                    prefs.glyphDeliveryPattern != defPrefs.glyphDeliveryPattern ||
                    kotlin.math.abs(prefs.glyphCallIntensity - defPrefs.glyphCallIntensity) > 0.02f ||
                    kotlin.math.abs(prefs.glyphVipIntensity - defPrefs.glyphVipIntensity) > 0.02f ||
                    kotlin.math.abs(prefs.glyphDeliveryIntensity - defPrefs.glyphDeliveryIntensity) > 0.02f ||
                    prefs.enableNetworkSpeedMonitor != defPrefs.enableNetworkSpeedMonitor) &&
                matchesQuery(
                    strings.glyphSectionHeader,
                    strings.glyphEnableLabel,
                    strings.glyphProgressLabel,
                    strings.glyphCallPatternLabel,
                    strings.glyphVipPatternLabel,
                    strings.glyphDeliveryPatternLabel,
                    strings.networkSpeedLabel,
                    "glyph", "led", "pattern", "patron",
                )
            val showCharge = showTab2 &&
                (!isModifiedOnly || prefs.enableOptimalChargeAlarm != defPrefs.enableOptimalChargeAlarm || prefs.optimalChargeTargetPercent != defPrefs.optimalChargeTargetPercent) &&
                matchesQuery(strings.chargeAlarmHeader, strings.chargeCardHeader, strings.chargeAlarmLabel, strings.chargeAlarmDesc, "charge", "bateria", "battery")
            val showPlugins = showTab2 &&
                (!isModifiedOnly ||
                    prefs.enableCallsModule != defPrefs.enableCallsModule ||
                    prefs.enableNavigationModule != defPrefs.enableNavigationModule ||
                    prefs.enableMediaModule != defPrefs.enableMediaModule ||
                    prefs.enableTimersModule != defPrefs.enableTimersModule ||
                    prefs.enableAudioRecorderModule != defPrefs.enableAudioRecorderModule ||
                    prefs.enableBatteryBluetoothModule != defPrefs.enableBatteryBluetoothModule) &&
                matchesQuery(strings.pluginPacksTitle, strings.pluginPacksSubtitle, strings.moduleCallsLabel, strings.moduleNavLabel, strings.moduleMediaLabel, strings.moduleTimersLabel, strings.moduleRecorderLabel, strings.moduleBatteryBtLabel, "plugin", "module")

            val showFullPanelStudio = showTab3 &&
                (!isModifiedOnly ||
                    prefs.fullPanelShowHeaderCount != defPrefs.fullPanelShowHeaderCount ||
                    prefs.fullPanelShowSubTabs != defPrefs.fullPanelShowSubTabs ||
                    prefs.fullPanelShowEventSwitcher != defPrefs.fullPanelShowEventSwitcher ||
                    prefs.fullPanelShowPauseBar != defPrefs.fullPanelShowPauseBar ||
                    prefs.fullPanelShowTimerPresets != defPrefs.fullPanelShowTimerPresets ||
                    prefs.fullPanelShowQuickTools != defPrefs.fullPanelShowQuickTools ||
                    prefs.fullPanelTimerPresetsSec != defPrefs.fullPanelTimerPresetsSec ||
                    prefs.fullPanelQuickTools != defPrefs.fullPanelQuickTools) &&
                matchesQuery(
                    strings.fullPanelStudioHeader,
                    strings.fullPanelStudioTitle,
                    strings.fullPanelStudioSub,
                    strings.fullPanelTimerDurationsTitle,
                    strings.fullPanelQuickToolsTitle,
                    "full panel", "panel completo", "pause", "timer", "tools", "estudio",
                )
            val showLandscape = showTab3 &&
                (!isModifiedOnly ||
                    prefs.effectiveLandscapeBehavior() != defPrefs.effectiveLandscapeBehavior() ||
                    prefs.hideWhenStatusBarHidden != defPrefs.hideWhenStatusBarHidden ||
                    prefs.enableSmartFullscreenSuppression != defPrefs.enableSmartFullscreenSuppression) &&
                matchesQuery(strings.landscapeSectionTitle, strings.landscapeTitle, strings.hideStatusBarLabel, strings.smartFullscreenLabel, strings.smartFullscreenDesc, LandscapeBehavior.entries.joinToString { it.label(lang) }, "fullscreen", "game", "pip", "cutout")
            val showPrivacy = showTab3 &&
                (!isModifiedOnly ||
                    prefs.privacyMaskNotifications != defPrefs.privacyMaskNotifications ||
                    prefs.privacyMaskOnLockscreen != defPrefs.privacyMaskOnLockscreen ||
                    prefs.hideOnLockscreen != defPrefs.hideOnLockscreen ||
                    prefs.showSystemModeAlerts != defPrefs.showSystemModeAlerts ||
                    prefs.autoCollapseSec != defPrefs.autoCollapseSec ||
                    prefs.hideWhenIdle != defPrefs.hideWhenIdle) &&
                matchesQuery(strings.privacyTitle, strings.maskNotifsLabel, strings.maskLockscreenLabel, strings.hideLockscreenLabel, strings.systemAlertsLabel, strings.autoCollapseLabel, strings.hideIdleLabel, "privacy", "lockscreen")
            val showOverlayLayer = showTab3 &&
                (!isModifiedOnly || prefs.overlayRenderMode != defPrefs.overlayRenderMode) &&
                matchesQuery(strings.overlayLayerHeader, strings.overlayRenderTitle, OverlayRenderMode.entries.joinToString { it.label(lang) }, "overlay", "accessibility")

            val visibleSectionCount = listOf(
                showAppsCard, showIntel, showVip, showQueue, showSuppression,
                showGestures, showPresets, showEdge,
                showPomodoro, showStandby, showGlyph, showCharge, showPlugins,
                showFullPanelStudio, showLandscape, showPrivacy, showOverlayLayer,
            ).count { it }
            val hasAnyMatch = visibleSectionCount > 0

            item {
                UnifiedSearchFilterBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = strings.searchPlaceholder,
                    clearCd = appStrings.apps.clearSearchCd,
                    matchesCountText = strings.searchMatchesCount(visibleSectionCount),
                    searchTestTag = "behavior_search_input",
                    matchesCountTestTag = "behavior_search_matches_count",
                    filters = BehaviorQuickFilter.entries.map { it to it.label(strings) },
                    selectedFilter = quickFilter,
                    onSelectFilter = { quickFilter = it },
                    chipTagOf = { "behavior_filter_${it.name.lowercase()}" },
                )
            }

            // 4-tab clean category bar (hidden while cross-tab search or modified-only filter is active)
            if (!isFilteredMode) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        behaviorTabs.forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedTab = idx }
                                    .testTag("behavior_tab_$idx"),
                                shape = RoundedCornerShape(50),
                                color = if (active) accent else NothingCharcoal,
                                border = BorderStroke(1.dp, if (active) accent else NothingBorder),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (active && accent == NothingWhite) NothingObsidian else NothingWhite,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isFilteredMode && !hasAnyMatch) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("behavior_search_empty"),
                        shape = RoundedCornerShape(20.dp),
                        color = NothingCharcoal,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (isSearching) strings.searchEmptyState(searchQuery) else strings.searchEmptyState(quickFilter.label(strings)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NothingGrayLight,
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    quickFilter = BehaviorQuickFilter.ALL
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("behavior_clear_search_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Text(strings.clearFiltersBtn, color = NothingWhite)
                            }
                        }
                    }
                }
            }

            if (showTab0) {
                if (showAppsCard) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_apps_filter_card")
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onOpenAppsFilter),
                            shape = RoundedCornerShape(24.dp),
                            color = NothingSurfaceElevated,
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.appsCardTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                    val filterSummary = buildString {
                                        append(
                                            if (customRulesCount == 0) strings.appsCardGlobalMode
                                            else strings.appsCardCount(customRulesCount),
                                        )
                                        if (prefs.notificationKeywordFilters.isNotEmpty()) {
                                            append(strings.appsCardWords(prefs.notificationKeywordFilters.size))
                                        }
                                    }
                                    Text(
                                        text = filterSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight)
                            }
                        }
                    }
                }
                if (showIntel) {
                    item { NothingSectionHeader(title = strings.intelligenceTitle, trailing = "v${BuildConfig.VERSION_NAME}") }

                    item {
                        NothingCard {
                            NothingSwitchRow(
                                title = strings.otpLabel,
                                subtitle = strings.otpDesc,
                                checked = prefs.enableOtpDetector,
                                onCheckedChange = onEnableOtpDetectorChange,
                                testTag = "switch_otp_detector",
                            )
                            NothingSwitchRow(
                                title = strings.groupingLabel,
                                subtitle = strings.groupingDesc,
                                checked = prefs.enableSmartNotifGrouping,
                                onCheckedChange = onEnableSmartNotifGroupingChange,
                                testTag = "switch_smart_grouping",
                            )
                            NothingSwitchRow(
                                title = strings.liveActivitiesLabel,
                                subtitle = strings.liveActivitiesDesc,
                                checked = prefs.enableLiveActivities,
                                onCheckedChange = onEnableLiveActivitiesChange,
                                testTag = "switch_live_activities",
                            )
                            NothingSwitchRow(
                                title = strings.autoExpandLabel,
                                subtitle = strings.autoExpandDesc,
                                checked = prefs.autoExpandOnEvent,
                                onCheckedChange = onAutoExpandChange,
                            )
                            NothingSliderRow(
                                label = strings.durationLabel,
                                valueText = strings.secondsFmt(prefs.notificationDurationSec),
                                value = prefs.notificationDurationSec.toFloat(),
                                valueRange = 3f..15f,
                                steps = 11,
                                onValueChange = { onNotificationDurationChange(it.roundToInt()) },
                            )
                            BehaviorAdvancedDividerToggle(
                                title = strings.advancedSectionLabel,
                                subtitle = strings.advancedAlertsSub,
                                expanded = advancedAlertsExpanded || isFilteredMode,
                                accent = accent,
                                testTag = "behavior_advanced_alerts_toggle",
                                onToggle = { advancedAlertsExpanded = !advancedAlertsExpanded },
                            )
                            AnimatedVisibility(
                                visible = advancedAlertsExpanded || isFilteredMode,
                                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    NothingSwitchRow(
                                        title = strings.burstAntiSpamLabel,
                                        subtitle = strings.burstAntiSpamDesc,
                                        checked = prefs.enableBurstAntiSpam,
                                        onCheckedChange = onEnableBurstAntiSpamChange,
                                        testTag = "switch_burst_anti_spam",
                                    )
                                    NothingSwitchRow(
                                        title = strings.clipVaultLabel,
                                        subtitle = strings.clipVaultDesc,
                                        checked = prefs.enableClipVault,
                                        onCheckedChange = onEnableClipVaultChange,
                                        testTag = "switch_clip_vault",
                                    )
                                    NothingSwitchRow(
                                        title = strings.shareShelfLabel,
                                        subtitle = strings.shareShelfDesc,
                                        checked = prefs.enableShareShelf,
                                        onCheckedChange = onShareShelfChange,
                                        testTag = "switch_share_shelf",
                                    )
                                }
                            }
                        }
                    }
                }
                if (showVip) {
                    item { NothingSectionHeader(title = strings.vipSectionTitle, trailing = strings.vipSectionTrailing(prefs.essentialPackages.size)) }

                    item {
                        NothingCard(borderColor = accent.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.vipCardTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                    Text(
                                        text = strings.vipCardSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = essentialSenderDraft,
                                    onValueChange = { essentialSenderDraft = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("essential_sender_input"),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (essentialSenderDraft.isNotBlank() && prefs.essentialSenders.size < 8) {
                                                onAddEssentialSender(essentialSenderDraft)
                                                essentialSenderDraft = ""
                                            }
                                            focusManager.clearFocus()
                                        },
                                    ),
                                    placeholder = { Text(strings.vipSenderPlaceholder, color = NothingGrayLight) },
                                    shape = RoundedCornerShape(50),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = NothingBorder,
                                        focusedContainerColor = NothingSurfaceElevated,
                                        unfocusedContainerColor = NothingSurfaceElevated,
                                        focusedTextColor = NothingWhite,
                                        unfocusedTextColor = NothingWhite,
                                    ),
                                )
                                val canAddVip = prefs.essentialSenders.size < 8
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = canAddVip) {
                                            if (essentialSenderDraft.isNotBlank()) {
                                                onAddEssentialSender(essentialSenderDraft)
                                                essentialSenderDraft = ""
                                                focusManager.clearFocus()
                                            }
                                        }
                                        .testTag("essential_sender_add_button"),
                                    shape = RoundedCornerShape(50),
                                    color = if (canAddVip) accent else NothingSurfaceElevated,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = strings.vipAddCd,
                                            tint = if (!canAddVip) NothingGrayLight else if (accent == NothingWhite) NothingObsidian else NothingWhite,
                                        )
                                    }
                                }
                            }
                            if (prefs.essentialSenders.size >= 8) {
                                Text(
                                    text = strings.vipMaxLimitReached,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingGrayLight,
                                )
                            }
                            if (prefs.essentialSenders.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    prefs.essentialSenders.forEach { sender ->
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onRemoveEssentialSender(sender) }
                                                .testTag("essential_sender_chip_$sender"),
                                            shape = RoundedCornerShape(50),
                                            color = accent.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text("★ $sender", style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                                                Icon(Icons.Rounded.Close, contentDescription = strings.vipRemoveCd(sender), tint = accent, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenAppsFilter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_open_vip_apps"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = if (prefs.essentialPackages.isEmpty()) strings.vipAppsBtnEmpty else strings.vipAppsBtnCount(prefs.essentialPackages.size),
                                    color = NothingWhite,
                                )
                            }
                        }
                    }
                }
                if (showQueue) {
                    item { NothingSectionHeader(title = strings.queueSectionTitle, trailing = strings.queueSectionTrailing) }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            QueueBehaviorMode.entries.forEach { mode ->
                                val selected = prefs.queueBehaviorMode == mode
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("queue_mode_${mode.name.lowercase()}")
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onQueueBehaviorModeChange(mode) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(mode.label(lang), style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                                if (mode == QueueBehaviorMode.LATEST_FIRST) {
                                                    RecommendedBadge(accent, strings.recommendedBadge)
                                                }
                                            }
                                            Text(mode.description(lang), style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                                        }
                                        SelectionDot(selected, accent)
                                    }
                                }
                            }

                            NothingCard {
                                val displayOrder = remember(prefs.priorityOrder) {
                                    listOf(IslandEventCategory.CALL) +
                                        prefs.priorityOrder.filter { it != IslandEventCategory.CALL }
                                }
                                Text(
                                    text = if (prefs.queueBehaviorMode == QueueBehaviorMode.CUSTOM_FALLBACK) {
                                        strings.queueStrictOrderNote
                                    } else {
                                        strings.queueDefaultNote
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    displayOrder.forEachIndexed { index, category ->
                                        val isCall = category == IslandEventCategory.CALL
                                        val categoryLabel = category.displayName(lang)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NothingSurfaceElevated)
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text(
                                                    text = "0${index + 1}",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = DotoFontFamily,
                                                        color = if (isCall) NothingEmerald else if (index < 3) accent else NothingGrayLight,
                                                    ),
                                                )
                                                Text(
                                                    text = categoryLabel,
                                                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                                                )
                                                if (isCall) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = NothingEmerald.copy(alpha = 0.16f),
                                                        border = BorderStroke(0.8.dp, NothingEmerald.copy(alpha = 0.6f)),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = NothingEmerald, modifier = Modifier.size(11.dp))
                                                            Text(strings.protectedCallBadge, style = MaterialTheme.typography.labelSmall.copy(color = NothingEmerald))
                                                        }
                                                    }
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { onMovePriorityUp(category) }, enabled = !isCall && index > 1) {
                                                    Icon(
                                                        Icons.Rounded.ArrowUpward,
                                                        contentDescription = "${strings.moveUpCd}: $categoryLabel",
                                                        tint = if (!isCall && index > 1) NothingWhite else NothingGray.copy(alpha = 0.28f),
                                                    )
                                                }
                                                IconButton(onClick = { onMovePriorityDown(category) }, enabled = !isCall && index < displayOrder.lastIndex) {
                                                    Icon(
                                                        Icons.Rounded.ArrowDownward,
                                                        contentDescription = "${strings.moveDownCd}: $categoryLabel",
                                                        tint = if (!isCall && index < displayOrder.lastIndex) NothingWhite else NothingGray.copy(alpha = 0.28f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (showSuppression) {
                    item { NothingSectionHeader(title = strings.suppressionTitle, trailing = strings.suppressionTrailing) }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            NotificationSuppressionMode.entries.forEach { mode ->
                                val selected = prefs.notificationSuppressionMode == mode
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("suppression_mode_${mode.name.lowercase()}")
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onNotificationSuppressionModeChange(mode) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(mode.label(lang), style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                                if (mode == NotificationSuppressionMode.HEADS_UP_ONLY) {
                                                    RecommendedBadge(accent, strings.recommendedBadge)
                                                }
                                            }
                                            Text(mode.description(lang), style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                                        }
                                        SelectionDot(selected, accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showTab1) {
                if (showGestures) {
                    item { NothingSectionHeader(title = strings.gesturesSectionTitle) }

                    item {
                        NothingCard {
                            Text(strings.tapActionTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = IslandTapAction.entries,
                                selected = prefs.tapAction,
                                labelOf = { it.label(lang) },
                                onSelect = onTapActionChange,
                            )

                            Text(strings.longPressTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = IslandLongPressAction.entries,
                                selected = prefs.longPressAction,
                                labelOf = { it.label(lang) },
                                onSelect = onLongPressActionChange,
                            )

                            Text(strings.dismissSwipeTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = DismissSwipeBehavior.entries,
                                selected = prefs.dismissSwipeBehavior,
                                labelOf = { it.label(lang) },
                                onSelect = onDismissSwipeBehaviorChange,
                            )
                            Text(
                                text = prefs.dismissSwipeBehavior.description(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )

                            Text(strings.multiEventTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = MultiEventMode.entries,
                                selected = prefs.multiEventMode,
                                labelOf = { it.label(lang) },
                                onSelect = onMultiEventModeChange,
                            )
                            Text(
                                text = prefs.multiEventMode.description(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )

                            BehaviorAdvancedDividerToggle(
                                title = strings.advancedSectionLabel,
                                subtitle = strings.advancedGesturesSub,
                                expanded = advancedGesturesExpanded || isFilteredMode,
                                accent = accent,
                                testTag = "behavior_advanced_gestures_toggle",
                                onToggle = { advancedGesturesExpanded = !advancedGesturesExpanded },
                            )
                            AnimatedVisibility(
                                visible = advancedGesturesExpanded || isFilteredMode,
                                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(strings.doubleTapTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                    NothingOptionChips(
                                        options = CompactDoubleTapAction.entries,
                                        selected = prefs.compactDoubleTapAction,
                                        labelOf = { it.label(lang) },
                                        onSelect = onDoubleTapActionChange,
                                    )

                                    Text(strings.horizontalSwipeTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                    NothingOptionChips(
                                        options = CompactSwipeAction.entries,
                                        selected = prefs.compactHorizontalSwipeAction,
                                        labelOf = { it.label(lang) },
                                        onSelect = onHorizontalSwipeActionChange,
                                    )
                                    Text(
                                        text = prefs.compactHorizontalSwipeAction.description(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )

                                    NothingSwitchRow(
                                        title = strings.contextSmartGesturesLabel,
                                        subtitle = strings.contextSmartGesturesDesc,
                                        checked = prefs.enableContextSmartGestures,
                                        onCheckedChange = onContextSmartGesturesChange,
                                        testTag = "switch_context_smart_gestures",
                                    )
                                }
                            }
                        }
                    }
                }
                if (showPresets) {
                    item { NothingSectionHeader(title = strings.presetsSectionTitle, trailing = strings.presetsSectionTrailing) }

                    item {
                        NothingCard {
                            NothingSwitchRow(
                                title = strings.quickRepliesEnableLabel,
                                subtitle = strings.quickRepliesEnableDesc,
                                checked = prefs.enableQuickReplies,
                                onCheckedChange = onEnableQuickRepliesChange,
                                testTag = "switch_quick_replies",
                            )
                            NothingSwitchRow(
                                title = strings.voiceReplyLabel,
                                subtitle = strings.voiceReplyDesc,
                                checked = prefs.enableVoiceQuickReply,
                                onCheckedChange = onEnableVoiceQuickReplyChange,
                                testTag = "switch_voice_quick_reply",
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                prefs.quickReplyPresets.forEach { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = NothingSurfaceElevated,
                                        border = BorderStroke(1.dp, NothingBorder),
                                    ) {
                                        Text(
                                            text = chip,
                                            style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showPresetsEditor = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_edit_quick_replies"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.editPresetsBtn, color = NothingWhite)
                            }
                            AnimatedVisibility(
                                visible = quickRepliesSaved,
                                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_replies_saved_banner"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = NothingEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.5f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = NothingEmerald,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = strings.quickRepliesSavedBanner,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = NothingWhite,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (showEdge) {
                    item { NothingSectionHeader(title = strings.edgeSectionTitle, trailing = strings.edgeSectionTrailing) }

                    item {
                        NothingCard {
                            Text(strings.edgeSwipeTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = EdgeSwipeControlMode.entries,
                                selected = prefs.edgeSwipeControl,
                                labelOf = { it.label(lang) },
                                onSelect = onEdgeSwipeControlChange,
                            )
                            Text(prefs.edgeSwipeControl.description(lang), style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                            if (prefs.edgeSwipeControl == EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT && !permissions.writeSettingsGranted) {
                                PermissionHintBox(
                                    icon = Icons.Rounded.Brightness6,
                                    message = strings.missingWriteSettingsMsg,
                                    actionLabel = strings.grantBrightnessBtn,
                                    accent = accent,
                                ) {
                                    context.startActivity(PermissionsChecker.writeSettingsIntent(context))
                                }
                            }
                        }
                    }
                }
            }

            if (showTab2) {
                if (showPomodoro) {
                    item { NothingSectionHeader(title = strings.pomodoroAudioHeader, trailing = "v${BuildConfig.VERSION_NAME}") }

                    item {
                        NothingCard {
                            NothingSwitchRow(
                                title = strings.autoDndLabel,
                                subtitle = strings.autoDndDesc,
                                checked = prefs.autoDndOnPomodoro,
                                onCheckedChange = onAutoDndOnPomodoroChange,
                                testTag = "switch_auto_dnd_pomodoro",
                            )
                            if (prefs.autoDndOnPomodoro && !permissions.dndPolicyGranted) {
                                PermissionHintBox(
                                    icon = Icons.Rounded.DoNotDisturbOn,
                                    message = strings.missingDndMsg,
                                    actionLabel = strings.grantDndBtn,
                                    accent = accent,
                                ) {
                                    context.startActivity(PermissionsChecker.dndPolicySettingsIntent())
                                }
                            }
                            NothingSwitchRow(
                                title = strings.btBatteryLabel,
                                subtitle = strings.btBatteryDesc,
                                checked = prefs.showBluetoothAudioBattery,
                                onCheckedChange = onShowBluetoothAudioBatteryChange,
                                testTag = "switch_bt_audio_battery",
                            )
                        }
                    }
                }
                if (showStandby) {
                    item {
                        val slotCount = prefs.standbyShortcuts.ifEmpty { StandbyShortcutCatalog.DEFAULT_SHORTCUTS }.take(4).size
                        NothingSectionHeader(title = strings.standbySlotsHeader, trailing = strings.standbySlotsTrailing(slotCount))
                    }

                    item {
                        val activeSlots = remember(prefs.standbyShortcuts) {
                            val current = prefs.standbyShortcuts.ifEmpty { StandbyShortcutCatalog.DEFAULT_SHORTCUTS }.take(4).toMutableList()
                            while (current.size < 4) {
                                val nextDefault = StandbyShortcutCatalog.ALL_BUILT_IN_TOOLS.firstOrNull { it !in current }
                                    ?: StandbyShortcutCatalog.DEFAULT_SHORTCUTS.first()
                                current.add(nextDefault)
                            }
                            current.toList()
                        }
                        NothingCard(modifier = Modifier.testTag("standby_shortcuts_card")) {
                            Text(
                                text = strings.standbySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeSlots.forEachIndexed { idx, shortcutId ->
                                    val isAppShortcut = shortcutId.startsWith("app:")
                                    val appInfo = if (isAppShortcut) appInfoMap[shortcutId.removePrefix("app:")] else null
                                    val label = StandbyShortcutCatalog.labelFor(shortcutId, appLabelMap, lang)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { editingShortcutSlot = idx }
                                            .testTag("standby_slot_$idx"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = NothingSurfaceElevated,
                                        border = BorderStroke(1.dp, NothingBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = "0${idx + 1}",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = DotoFontFamily,
                                                    color = accent,
                                                ),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(accent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                val iconBmp = appInfo?.icon?.takeIf { !it.isRecycled }
                                                if (iconBmp != null) {
                                                    Image(
                                                        bitmap = iconBmp.asImageBitmap(),
                                                        contentDescription = label,
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(RoundedCornerShape(6.dp)),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = com.example.ui.island.shortcutIcon(shortcutId),
                                                        contentDescription = label,
                                                        tint = accent,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = NothingWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (isAppShortcut) strings.standbySlotAppDesc else strings.standbySlotToolDesc,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NothingGrayLight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onMoveStandbyShortcut(idx, idx - 1) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.testTag("standby_slot_left_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                        contentDescription = "${strings.moveLeftCd}: $label",
                                                        tint = if (idx > 0) NothingWhite else NothingGray.copy(alpha = 0.3f),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMoveStandbyShortcut(idx, idx + 1) },
                                                    enabled = idx < activeSlots.lastIndex,
                                                    modifier = Modifier.testTag("standby_slot_right_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = "${strings.moveRightCd}: $label",
                                                        tint = if (idx < activeSlots.lastIndex) NothingWhite else NothingGray.copy(alpha = 0.3f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onResetStandbyShortcuts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_reset_standby_shortcuts"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.resetShortcutsBtn, color = NothingWhite)
                            }
                        }
                    }
                }
                if (showGlyph) {
                    item {
                        val activeDeviceBadge = remember(prefs.deviceProfileId) {
                            (NothingDevicePreset.fromId(prefs.deviceProfileId)
                                ?: NothingDevicePreset.detectHardwareModel())
                                .displayName
                                .uppercase()
                        }
                        NothingSectionHeader(title = strings.glyphSectionHeader, trailing = activeDeviceBadge)
                    }

                    item {
                        NothingCard {
                            NothingSwitchRow(
                                title = strings.glyphEnableLabel,
                                subtitle = if (isGlyphHardwareAvailable) {
                                    strings.glyphSdkDetectedSub
                                } else {
                                    strings.glyphSdkMissingSub
                                },
                                checked = prefs.enableGlyphSync,
                                onCheckedChange = onEnableGlyphSyncChange,
                                testTag = "switch_glyph_sync",
                            )
                            NothingSwitchRow(
                                title = strings.glyphProgressLabel,
                                subtitle = strings.glyphProgressDesc,
                                checked = prefs.enableGlyphProgressBar,
                                onCheckedChange = onEnableGlyphProgressBarChange,
                                testTag = "switch_glyph_progress_bar",
                            )
                            OutlinedButton(
                                onClick = {
                                    onTestGlyphPulse()
                                    glyphPulseSent = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_test_glyph_pulse"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (glyphPulseSent) NothingEmerald.copy(alpha = 0.7f) else accent.copy(alpha = 0.65f),
                                ),
                            ) {
                                Icon(
                                    imageVector = if (glyphPulseSent) Icons.Rounded.Check else Icons.Rounded.Flare,
                                    contentDescription = null,
                                    tint = if (glyphPulseSent) NothingEmerald else accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (glyphPulseSent) strings.glyphSentText else strings.glyphTestBtn,
                                    color = if (glyphPulseSent) NothingEmerald else NothingWhite,
                                )
                            }
                            NothingSwitchRow(
                                title = strings.networkSpeedLabel,
                                subtitle = strings.networkSpeedDesc,
                                checked = prefs.enableNetworkSpeedMonitor,
                                onCheckedChange = onEnableNetworkSpeedMonitorChange,
                                testTag = "switch_network_monitor",
                            )
                        }
                    }

                    item {
                        NothingCard(
                            borderColor = accent.copy(alpha = 0.35f),
                            modifier = Modifier.testTag("glyph_patterns_card"),
                        ) {
                            GlyphContextPatternSelector(
                                label = strings.glyphCallPatternLabel,
                                intensityLabel = strings.glyphIntensityLabel,
                                testBtnLabel = strings.glyphTestContextBtn,
                                selectedStyle = prefs.glyphCallPattern,
                                intensity = prefs.glyphCallIntensity,
                                lang = lang,
                                accent = accent,
                                tagPrefix = "glyph_call",
                                onSelectStyle = onGlyphCallPatternChange,
                                onIntensityChange = onGlyphCallIntensityChange,
                                onTestPreview = {
                                    onTestGlyphContextPreview(prefs.glyphCallPattern, prefs.glyphCallIntensity)
                                },
                            )
                            GlyphContextPatternSelector(
                                label = strings.glyphVipPatternLabel,
                                intensityLabel = strings.glyphIntensityLabel,
                                testBtnLabel = strings.glyphTestContextBtn,
                                selectedStyle = prefs.glyphVipPattern,
                                intensity = prefs.glyphVipIntensity,
                                lang = lang,
                                accent = accent,
                                tagPrefix = "glyph_vip",
                                onSelectStyle = onGlyphVipPatternChange,
                                onIntensityChange = onGlyphVipIntensityChange,
                                onTestPreview = {
                                    onTestGlyphContextPreview(prefs.glyphVipPattern, prefs.glyphVipIntensity)
                                },
                            )
                            GlyphContextPatternSelector(
                                label = strings.glyphDeliveryPatternLabel,
                                intensityLabel = strings.glyphIntensityLabel,
                                testBtnLabel = strings.glyphTestContextBtn,
                                selectedStyle = prefs.glyphDeliveryPattern,
                                intensity = prefs.glyphDeliveryIntensity,
                                lang = lang,
                                accent = accent,
                                tagPrefix = "glyph_delivery",
                                onSelectStyle = onGlyphDeliveryPatternChange,
                                onIntensityChange = onGlyphDeliveryIntensityChange,
                                onTestPreview = {
                                    onTestGlyphContextPreview(prefs.glyphDeliveryPattern, prefs.glyphDeliveryIntensity)
                                },
                            )
                        }
                    }
                }
                if (showCharge) {
                    item { NothingSectionHeader(title = strings.chargeAlarmHeader, trailing = "${prefs.optimalChargeTargetPercent}%") }

                    item {
                        NothingCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = NothingEmerald, modifier = Modifier.size(18.dp))
                                Text(strings.chargeCardHeader, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            }
                            NothingSwitchRow(
                                title = strings.chargeAlarmLabel,
                                subtitle = strings.chargeAlarmDesc,
                                checked = prefs.enableOptimalChargeAlarm,
                                onCheckedChange = onEnableOptimalChargeAlarmChange,
                                testTag = "switch_optimal_charge_alarm",
                            )
                            if (prefs.enableOptimalChargeAlarm) {
                                NothingSliderRow(
                                    label = strings.chargeTargetLabel,
                                    valueText = "${prefs.optimalChargeTargetPercent}%",
                                    value = prefs.optimalChargeTargetPercent.toFloat(),
                                    valueRange = 70f..100f,
                                    steps = 29,
                                    onValueChange = { onOptimalChargeTargetPercentChange(it.roundToInt()) },
                                    modifier = Modifier.testTag("optimal_charge_slider"),
                                )
                            }
                        }
                    }
                }
                if (showPlugins) {
                    val activePluginCount = listOf(
                        prefs.enableCallsModule,
                        prefs.enableNavigationModule,
                        prefs.enableMediaModule,
                        prefs.enableTimersModule,
                        prefs.enableAudioRecorderModule,
                        prefs.enableBatteryBluetoothModule,
                    ).count { it }

                    item {
                        NothingSectionHeader(
                            title = strings.pluginPacksTitle,
                            trailing = strings.pluginPacksTrailing(activePluginCount, 6),
                        )
                    }

                    item {
                        NothingCard(borderColor = accent.copy(alpha = 0.35f)) {
                            Text(
                                text = strings.pluginPacksSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                            NothingSwitchRow(
                                title = strings.moduleCallsLabel,
                                subtitle = strings.moduleCallsDesc,
                                checked = prefs.enableCallsModule,
                                onCheckedChange = onCallsModuleChange,
                                testTag = "switch_plugin_calls",
                            )
                            NothingSwitchRow(
                                title = strings.moduleNavLabel,
                                subtitle = strings.moduleNavDesc,
                                checked = prefs.enableNavigationModule,
                                onCheckedChange = onNavigationModuleChange,
                                testTag = "switch_plugin_navigation",
                            )
                            NothingSwitchRow(
                                title = strings.moduleMediaLabel,
                                subtitle = strings.moduleMediaDesc,
                                checked = prefs.enableMediaModule,
                                onCheckedChange = onMediaModuleChange,
                                testTag = "switch_plugin_media",
                            )
                            NothingSwitchRow(
                                title = strings.moduleTimersLabel,
                                subtitle = strings.moduleTimersDesc,
                                checked = prefs.enableTimersModule,
                                onCheckedChange = onTimersModuleChange,
                                testTag = "switch_plugin_timers",
                            )
                            NothingSwitchRow(
                                title = strings.moduleRecorderLabel,
                                subtitle = strings.moduleRecorderDesc,
                                checked = prefs.enableAudioRecorderModule,
                                onCheckedChange = onAudioRecorderModuleChange,
                                testTag = "switch_plugin_recorder",
                            )
                            NothingSwitchRow(
                                title = strings.moduleBatteryBtLabel,
                                subtitle = strings.moduleBatteryBtDesc,
                                checked = prefs.enableBatteryBluetoothModule,
                                onCheckedChange = onBatteryBluetoothModuleChange,
                                testTag = "switch_plugin_battery_bt",
                            )
                        }
                    }
                }
            }

            if (showTab3) {
                if (showFullPanelStudio) {
                    item {
                        NothingSectionHeader(
                            title = strings.fullPanelStudioHeader,
                            trailing = "${prefs.fullPanelQuickTools.size}/${FullPanelToolCatalog.ALL_TOOLS.size}",
                        )
                    }

                    item {
                        NothingCard(
                            borderColor = accent.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("full_panel_studio_card"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.fullPanelStudioTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                    Text(strings.fullPanelStudioSub, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                                }
                            }

                            NothingSwitchRow(
                                title = islandStrings.fullSectionHeaderCount,
                                checked = prefs.fullPanelShowHeaderCount,
                                onCheckedChange = onFullPanelShowHeaderCountChange,
                                testTag = "switch_fp_header_count",
                            )
                            NothingSwitchRow(
                                title = islandStrings.fullSectionSubTabs,
                                checked = prefs.fullPanelShowSubTabs,
                                onCheckedChange = onFullPanelShowSubTabsChange,
                                testTag = "switch_fp_sub_tabs",
                            )
                            NothingSwitchRow(
                                title = islandStrings.fullSectionEventSwitcher,
                                checked = prefs.fullPanelShowEventSwitcher,
                                onCheckedChange = onFullPanelShowEventSwitcherChange,
                                testTag = "switch_fp_event_switcher",
                            )
                            NothingSwitchRow(
                                title = islandStrings.fullSectionPauseBar,
                                checked = prefs.fullPanelShowPauseBar,
                                onCheckedChange = onFullPanelShowPauseBarChange,
                                testTag = "switch_fp_pause_bar",
                            )
                            NothingSwitchRow(
                                title = islandStrings.fullSectionTimerPresets,
                                checked = prefs.fullPanelShowTimerPresets,
                                onCheckedChange = onFullPanelShowTimerPresetsChange,
                                testTag = "switch_fp_timer_presets",
                            )
                            NothingSwitchRow(
                                title = islandStrings.fullSectionQuickTools,
                                checked = prefs.fullPanelShowQuickTools,
                                onCheckedChange = onFullPanelShowQuickToolsChange,
                                testTag = "switch_fp_quick_tools",
                            )

                            Text(
                                text = strings.fullPanelTimerDurationsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = NothingWhite,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FullPanelToolCatalog.AVAILABLE_TIMER_DURATIONS_SEC.forEach { sec ->
                                    val selected = sec in prefs.fullPanelTimerPresetsSec
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onToggleFullPanelTimerPresetSec(sec) }
                                            .testTag("fp_duration_chip_$sec"),
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) accent else NothingSurfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = FullPanelToolCatalog.formatDurationChip(sec),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = strings.fullPanelQuickToolsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = NothingWhite,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FullPanelToolCatalog.ALL_TOOLS.forEach { toolId ->
                                    val selected = toolId in prefs.fullPanelQuickTools
                                    val slug = toolId.removePrefix("tool:")
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onToggleFullPanelQuickTool(toolId) }
                                            .testTag("fp_tool_chip_$slug"),
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) accent.copy(alpha = 0.2f) else NothingSurfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = FullPanelToolCatalog.labelFor(toolId, lang),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = NothingWhite,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            if (prefs.fullPanelQuickTools.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    prefs.fullPanelQuickTools.forEachIndexed { idx, toolId ->
                                        val toolLabel = FullPanelToolCatalog.labelFor(toolId, lang)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(NothingSurfaceElevated)
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = "0${idx + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = DotoFontFamily,
                                                        color = accent,
                                                    ),
                                                )
                                                Text(
                                                    text = toolLabel,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = NothingWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Row {
                                                IconButton(
                                                    onClick = { onMoveFullPanelQuickTool(idx, idx - 1) },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.testTag("fp_tool_left_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                        contentDescription = "${strings.moveLeftCd}: $toolLabel",
                                                        tint = if (idx > 0) NothingWhite else NothingGray.copy(alpha = 0.3f),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMoveFullPanelQuickTool(idx, idx + 1) },
                                                    enabled = idx < prefs.fullPanelQuickTools.lastIndex,
                                                    modifier = Modifier.testTag("fp_tool_right_$idx"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = "${strings.moveRightCd}: $toolLabel",
                                                        tint = if (idx < prefs.fullPanelQuickTools.lastIndex) NothingWhite else NothingGray.copy(alpha = 0.3f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onResetFullPanelDefaults,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("full_panel_reset_button"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(islandStrings.fullEditorResetBtn, color = NothingWhite)
                            }
                        }
                    }
                }
                if (showLandscape) {
                    item { NothingSectionHeader(title = strings.landscapeSectionTitle, trailing = strings.landscapeSectionTrailing) }

                    item {
                        NothingCard {
                            Text(strings.landscapeTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            NothingOptionChips(
                                options = LandscapeBehavior.entries,
                                selected = prefs.effectiveLandscapeBehavior(),
                                labelOf = { it.label(lang) },
                                onSelect = onLandscapeBehaviorChange,
                            )
                            Text(
                                text = prefs.effectiveLandscapeBehavior().description(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }
                }
                if (showPrivacy) {
                    item { NothingSectionHeader(title = strings.privacyTitle) }

                    item {
                        NothingCard {
                            NothingSwitchRow(
                                title = strings.maskNotifsLabel,
                                subtitle = strings.maskNotifsDesc,
                                checked = prefs.privacyMaskNotifications,
                                onCheckedChange = onPrivacyMaskChange,
                            )
                            NothingSwitchRow(
                                title = strings.maskLockscreenLabel,
                                subtitle = strings.maskLockscreenDesc,
                                checked = prefs.privacyMaskOnLockscreen,
                                onCheckedChange = onPrivacyMaskLockscreenChange,
                                testTag = "switch_privacy_lockscreen",
                            )
                            NothingSwitchRow(
                                title = strings.hideLockscreenLabel,
                                subtitle = strings.hideLockscreenDesc,
                                checked = prefs.hideOnLockscreen,
                                onCheckedChange = onHideOnLockscreenChange,
                                testTag = "switch_hide_lockscreen",
                            )
                            NothingSliderRow(
                                label = strings.autoCollapseLabel,
                                valueText = strings.secondsFmt(prefs.autoCollapseSec),
                                value = prefs.autoCollapseSec.toFloat(),
                                valueRange = 3f..20f,
                                steps = 16,
                                onValueChange = { onAutoCollapseChange(it.roundToInt()) },
                            )
                        }
                    }
                }
                if (showLandscape || showPrivacy) {
                    item {
                        NothingCard(borderColor = if (advancedDisplayExpanded || isFilteredMode) accent.copy(alpha = 0.45f) else NothingBorder) {
                            BehaviorAdvancedDividerToggle(
                                title = strings.advancedSectionLabel,
                                subtitle = strings.advancedDisplaySub,
                                expanded = advancedDisplayExpanded || isFilteredMode,
                                accent = accent,
                                testTag = "behavior_advanced_display_toggle",
                                onToggle = { advancedDisplayExpanded = !advancedDisplayExpanded },
                                showTopSpacing = false,
                            )
                            AnimatedVisibility(
                                visible = advancedDisplayExpanded || isFilteredMode,
                                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    NothingSwitchRow(
                                        title = strings.hideStatusBarLabel,
                                        subtitle = strings.hideStatusBarDesc,
                                        checked = prefs.hideWhenStatusBarHidden,
                                        onCheckedChange = onHideWhenStatusBarHiddenChange,
                                        testTag = "switch_hide_status_bar_hidden",
                                    )
                                    NothingSwitchRow(
                                        title = strings.smartFullscreenLabel,
                                        subtitle = strings.smartFullscreenDesc,
                                        checked = prefs.enableSmartFullscreenSuppression,
                                        onCheckedChange = onSmartFullscreenSuppressionChange,
                                        testTag = "switch_smart_fullscreen_suppression",
                                    )
                                    NothingSwitchRow(
                                        title = strings.hideIdleLabel,
                                        subtitle = strings.hideIdleDesc,
                                        checked = prefs.hideWhenIdle,
                                        onCheckedChange = onHideWhenIdleChange,
                                        testTag = "switch_hide_when_idle",
                                    )
                                    NothingSwitchRow(
                                        title = strings.systemAlertsLabel,
                                        subtitle = strings.systemAlertsDesc,
                                        checked = prefs.showSystemModeAlerts,
                                        onCheckedChange = onSystemModeAlertsChange,
                                    )
                                }
                            }
                        }
                    }
                }
                if (showOverlayLayer) {
                    item { NothingSectionHeader(title = strings.overlayLayerHeader, trailing = "ANDROID 14–17") }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OverlayRenderMode.entries.forEach { mode ->
                                val selected = prefs.overlayRenderMode == mode
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onOverlayRenderModeChange(mode) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(mode.label(lang), style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                                if (mode == OverlayRenderMode.AUTO_HYBRID) {
                                                    RecommendedBadge(accent, strings.recommendedBadge)
                                                }
                                            }
                                            Text(mode.description(lang), style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                                        }
                                        SelectionDot(selected, accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isFilteredMode && selectedTab in 0..2) {
                item {
                    val nextIndex = selectedTab + 1
                    OutlinedButton(
                        onClick = {
                            selectedTab = nextIndex
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("behavior_next_tab_button"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NothingWhite),
                    ) {
                        Text(
                            text = strings.nextTabFmt(behaviorTabs[nextIndex]),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BehaviorAdvancedDividerToggle(
    title: String,
    subtitle: String,
    expanded: Boolean,
    accent: Color,
    testTag: String,
    onToggle: () -> Unit,
    showTopSpacing: Boolean = true,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (showTopSpacing) Modifier.padding(top = 4.dp) else Modifier)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = NothingSurfaceElevated,
        border = BorderStroke(1.dp, if (expanded) accent.copy(alpha = 0.5f) else NothingBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = NothingWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = title,
                tint = accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlyphContextPatternSelector(
    label: String,
    intensityLabel: String,
    testBtnLabel: String,
    selectedStyle: GlyphPatternStyle,
    intensity: Float,
    lang: AppLanguage,
    accent: Color,
    tagPrefix: String,
    onSelectStyle: (GlyphPatternStyle) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onTestPreview: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = NothingWhite,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onTestPreview,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_test_$tagPrefix"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            ) {
                Icon(Icons.Rounded.Flare, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(testBtnLabel, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GlyphPatternStyle.entries.forEach { style ->
                val selected = selectedStyle == style
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectStyle(style) }
                        .testTag("${tagPrefix}_${style.name.lowercase()}"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accent else NothingSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.label(lang),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }
        Text(
            text = selectedStyle.description(lang),
            style = MaterialTheme.typography.bodySmall,
            color = NothingGrayLight,
        )
        NothingSliderRow(
            label = intensityLabel,
            valueText = "${(intensity * 100).roundToInt()}%",
            value = intensity,
            valueRange = 0.25f..1.0f,
            onValueChange = onIntensityChange,
            modifier = Modifier.testTag("${tagPrefix}_intensity"),
        )
    }
}

@Composable
private fun RecommendedBadge(accent: Color, label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = accent),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SelectionDot(selected: Boolean, accent: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(if (selected) accent else NothingBorder),
    )
}

@Composable
private fun PermissionHintBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    actionLabel: String,
    accent: Color,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(message, style = MaterialTheme.typography.labelMedium, color = NothingWhite)
            }
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
            ) {
                Text(actionLabel, color = NothingWhite)
            }
        }
    }
}

@Composable
internal fun QuickReplyPresetsEditorDialog(
    initialPresets: List<String>,
    language: AppLanguage,
    strings: BehaviorStrings,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val accent = LocalIslandAccent.current
    val focusManager = LocalFocusManager.current
    val defaults = remember(language) { StandbyShortcutCatalog.defaultQuickReplies(language) }
    var chip1 by remember { mutableStateOf(initialPresets.getOrElse(0) { defaults[0] }) }
    var chip2 by remember { mutableStateOf(initialPresets.getOrElse(1) { defaults[1] }) }
    var chip3 by remember { mutableStateOf(initialPresets.getOrElse(2) { defaults[2] }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 420.dp),
        containerColor = NothingCharcoal,
        titleContentColor = NothingWhite,
        textContentColor = NothingGrayLight,
        title = {
            Text(
                text = strings.editorDialogTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.editorDialogSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
                val fields = listOf(
                    strings.editorChipLabel(1) to Pair(chip1, { v: String -> chip1 = v }),
                    strings.editorChipLabel(2) to Pair(chip2, { v: String -> chip2 = v }),
                    strings.editorChipLabel(3) to Pair(chip3, { v: String -> chip3 = v }),
                )
                fields.forEachIndexed { idx, (label, pair) ->
                    val isLast = idx == fields.lastIndex
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                            )
                            Text(
                                text = "${pair.first.length}/28",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NothingGrayLight,
                                ),
                            )
                        }
                        OutlinedTextField(
                            value = pair.first,
                            onValueChange = { if (it.length <= 28) pair.second(it) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() },
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NothingWhite,
                                unfocusedTextColor = NothingWhite,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = NothingBorder,
                                focusedContainerColor = NothingSurfaceElevated,
                                unfocusedContainerColor = NothingSurfaceElevated,
                            ),
                        )
                    }
                }
                Text(
                    text = strings.editorPreviewTitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_reply_editor_preview"),
                    shape = RoundedCornerShape(22.dp),
                    color = NothingObsidian,
                    border = BorderStroke(1.dp, NothingBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val previewChips = listOf(
                            chip1.trim().ifBlank { defaults[0] },
                            chip2.trim().ifBlank { defaults[1] },
                            chip3.trim().ifBlank { defaults[2] },
                        )
                        previewChips.forEachIndexed { idx, chipText ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("quick_reply_editor_preview_chip_$idx"),
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            color = NothingWhite,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(listOf(chip1, chip2, chip3)) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                ),
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.cancelBtn, color = NothingGrayLight)
            }
        },
    )
}

@Composable
private fun StandbyShortcutPickerDialog(
    slotIndex: Int,
    currentShortcutId: String?,
    installedApps: List<InstalledAppInfo>,
    appLabelMap: Map<String, String>,
    language: AppLanguage,
    strings: BehaviorStrings,
    onDismiss: () -> Unit,
    onSelectShortcut: (String) -> Unit,
) {
    val accent = LocalIslandAccent.current
    var query by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) installedApps
        else installedApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NothingCharcoal,
        titleContentColor = NothingWhite,
        textContentColor = NothingGrayLight,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.pickerSlotTitle(slotIndex),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
                if (!currentShortcutId.isNullOrBlank()) {
                    Text(
                        text = strings.pickerCurrentPrefix(
                            StandbyShortcutCatalog.labelFor(currentShortcutId, appLabelMap, language),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val clearSearchCd = LocalAppStrings.current.apps.clearSearchCd
                    val pickerFocusManager = LocalFocusManager.current
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcut_picker_search"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { pickerFocusManager.clearFocus() }),
                        placeholder = { Text(strings.pickerSearchPlaceholder, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingGrayLight) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = clearSearchCd, tint = NothingGrayLight)
                                }
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NothingWhite,
                        unfocusedTextColor = NothingWhite,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = NothingBorder,
                        focusedContainerColor = NothingSurfaceElevated,
                        unfocusedContainerColor = NothingSurfaceElevated,
                    ),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val tools = StandbyShortcutCatalog.ALL_BUILT_IN_TOOLS.filter { toolId ->
                        val q = query.trim().lowercase()
                        q.isBlank() || StandbyShortcutCatalog.labelFor(toolId, emptyMap(), language).lowercase().contains(q)
                    }
                    if (tools.isNotEmpty()) {
                        item {
                            Text(
                                text = strings.pickerToolsHeader,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NothingGrayLight,
                                    fontSize = 10.sp,
                                ),
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                            )
                        }
                        items(tools, key = { it }) { toolId ->
                            val selected = toolId == currentShortcutId
                            val label = StandbyShortcutCatalog.labelFor(toolId, emptyMap(), language)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectShortcut(toolId) }
                                    .testTag("picker_option_${toolId.removePrefix("tool:")}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.16f) else NothingSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = com.example.ui.island.shortcutIcon(toolId),
                                        contentDescription = label,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NothingWhite,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = strings.pickerSelectedCd, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.pickerAppsHeader,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NothingGrayLight,
                                fontSize = 10.sp,
                            ),
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }

                    if (filteredApps.isEmpty()) {
                        item {
                            Text(
                                text = if (installedApps.isEmpty()) strings.pickerLoadingApps else strings.pickerNoMatches(query),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { appInfo ->
                            val id = "app:${appInfo.packageName}"
                            val selected = id == currentShortcutId
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectShortcut(id) }
                                    .testTag("picker_app_${appInfo.packageName}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.16f) else NothingSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val iconBmp = appInfo.icon?.takeIf { !it.isRecycled }
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp.asImageBitmap(),
                                            contentDescription = appInfo.appName,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Apps, contentDescription = appInfo.appName, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = appInfo.appName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NothingWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = appInfo.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NothingGrayLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = strings.pickerSelectedCd, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.closeBtn, color = NothingWhite)
            }
        },
    )
}
