package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.FullPanelToolCatalog
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.IslandStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

private enum class FullPanelSubTab {
    EVENT,
    HISTORY,
    CLIPS,
    RECORDINGS,
}

private data class FullPanelCenterKey(
    val isEditing: Boolean,
    val tab: FullPanelSubTab,
    val eventId: String?,
    val event: IslandEvent?,
)

@Composable
internal fun FullPanelContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
    recorderSnapshot: RecorderSnapshot = RecorderSnapshot(),
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    mediaExpandMode: Int = 0,
    onChangeMediaExpandMode: (Int) -> Unit = {},
    isRenamingTimer: Boolean = false,
    onChangeRenamingTimer: (Boolean) -> Unit = {},
) {
    var activeSubTab by remember { mutableStateOf(FullPanelSubTab.EVENT) }
    var isEditingLayout by remember { mutableStateOf(false) }
    val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
    val hasHistoryTab = state.recentNotifications.isNotEmpty()
    val hasRecsTab = prefs.enableAudioRecorderModule
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.island

    LaunchedEffect(redactLockscreen, prefs.enableClipVault, hasHistoryTab, hasRecsTab) {
        if (redactLockscreen && activeSubTab != FullPanelSubTab.EVENT) {
            activeSubTab = FullPanelSubTab.EVENT
        } else if (!prefs.enableClipVault && activeSubTab == FullPanelSubTab.CLIPS) {
            activeSubTab = FullPanelSubTab.EVENT
        } else if (!hasHistoryTab && activeSubTab == FullPanelSubTab.HISTORY) {
            activeSubTab = FullPanelSubTab.EVENT
        } else if (!hasRecsTab && activeSubTab == FullPanelSubTab.RECORDINGS) {
            activeSubTab = FullPanelSubTab.EVENT
        }
    }

    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val tabContentSpec = remember(prefs.animationProfile, prefs.animationSpeed, reducedMotion) {
        DotIslandMotion.contentTween(prefs, reducedMotion)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DotMatrixLedPulse(
                    color = accentColor,
                    isPulsing = prefs.enableMicroInteractions && state.isScreenInteractive,
                    showHalo = true,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "DOT ISLAND",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                        fontSize = 14.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (prefs.fullPanelShowHeaderCount && state.activeEvents.size > 1) {
                    Surface(
                        modifier = Modifier.testTag("full_panel_header_count_badge"),
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Text(
                            text = strings.fullActiveCount(state.activeEvents.size),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                color = accentColor,
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (state.hasDemoEvents) DemoChip()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IslandRoundControlButton(
                    icon = if (isEditingLayout) Icons.Rounded.Check else Icons.Rounded.Tune,
                    contentDescription = strings.fullCustomizeCd,
                    containerColor = if (isEditingLayout) accentColor else NothingSurfaceElevated,
                    iconTint = if (isEditingLayout && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                    size = 30.dp,
                    modifier = Modifier.testTag("full_panel_customize_button"),
                    onClick = { isEditingLayout = !isEditingLayout },
                )
                IslandRoundControlButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = strings.settingsCd,
                    size = 30.dp,
                    onClick = callbacks::onOpenAppSettings,
                )
                IslandRoundControlButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = strings.collapseLabel,
                    size = 30.dp,
                    onClick = callbacks::onCollapse,
                )
            }
        }

        // Dedicated Sub-Tabs Strip (Event / Recs / Clips / Alerts)
        val showSubTabs = prefs.fullPanelShowSubTabs &&
            !redactLockscreen &&
            (hasRecsTab || prefs.enableClipVault || state.recentNotifications.isNotEmpty())
        if (showSubTabs) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("full_panel_sub_tabs_row"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val eventSelected = activeSubTab == FullPanelSubTab.EVENT && !isEditingLayout
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            isEditingLayout = false
                            activeSubTab = FullPanelSubTab.EVENT
                        }
                        .testTag("full_panel_event_tab"),
                    shape = RoundedCornerShape(50),
                    color = if (eventSelected) accentColor else NothingSurfaceElevated,
                    border = BorderStroke(1.dp, if (eventSelected) accentColor else NothingBorder),
                ) {
                    Text(
                        text = strings.fullEventTab,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = if (eventSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (eventSelected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (hasRecsTab) {
                    val recsSelected = activeSubTab == FullPanelSubTab.RECORDINGS && !isEditingLayout
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                isEditingLayout = false
                                activeSubTab = if (recsSelected) FullPanelSubTab.EVENT else FullPanelSubTab.RECORDINGS
                            }
                            .testTag("full_panel_recordings_tab"),
                        shape = RoundedCornerShape(50),
                        color = if (recsSelected) accentColor else NothingSurfaceElevated,
                        border = BorderStroke(1.dp, if (recsSelected) accentColor else NothingBorder),
                    ) {
                        Text(
                            text = strings.fullRecsTab(recorderSnapshot.savedFiles.size),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = if (recsSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (recsSelected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (prefs.enableClipVault) {
                    val clipsSelected = activeSubTab == FullPanelSubTab.CLIPS && !isEditingLayout
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                isEditingLayout = false
                                activeSubTab = if (clipsSelected) FullPanelSubTab.EVENT else FullPanelSubTab.CLIPS
                            }
                            .testTag("full_panel_clips_tab"),
                        shape = RoundedCornerShape(50),
                        color = if (clipsSelected) accentColor else NothingSurfaceElevated,
                        border = BorderStroke(1.dp, if (clipsSelected) accentColor else NothingBorder),
                    ) {
                        Text(
                            text = strings.fullClipsTab(state.clipVault.size),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = if (clipsSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (clipsSelected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (state.recentNotifications.isNotEmpty()) {
                    val histSelected = activeSubTab == FullPanelSubTab.HISTORY && !isEditingLayout
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                isEditingLayout = false
                                activeSubTab = if (histSelected) FullPanelSubTab.EVENT else FullPanelSubTab.HISTORY
                            }
                            .testTag("full_panel_alerts_tab"),
                        shape = RoundedCornerShape(50),
                        color = if (histSelected) accentColor else NothingSurfaceElevated,
                        border = BorderStroke(1.dp, if (histSelected) accentColor else NothingBorder),
                    ) {
                        Text(
                            text = strings.fullAlertsTab(state.recentNotifications.size),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = if (histSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (histSelected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        // Concurrent Active Events Switcher
        if (prefs.fullPanelShowEventSwitcher && state.activeEvents.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("full_panel_event_switcher_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.activeEvents.forEach { ev ->
                    val selected = activeSubTab == FullPanelSubTab.EVENT && ev.id == state.primaryEvent?.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                isEditingLayout = false
                                activeSubTab = FullPanelSubTab.EVENT
                                callbacks.onSelectEvent(ev.id)
                            },
                        color = if (selected) accentColor else NothingCharcoal,
                        border = BorderStroke(1.dp, if (selected) accentColor else NothingBorder),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected && accentColor == NothingWhite) NothingObsidian
                                        else if (selected) NothingWhite
                                        else accentColor,
                                    ),
                            )
                            Text(
                                text = ev.category.shortCode + if (ev.isDemo) "·D" else "",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Center Content Card: Inline Layout Editor or Primary / Sub-tab View
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = NothingCharcoal.copy(alpha = 0.88f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            val primary = state.primaryEvent
            val resolvedTab = when {
                activeSubTab == FullPanelSubTab.RECORDINGS && hasRecsTab && !redactLockscreen -> FullPanelSubTab.RECORDINGS
                activeSubTab == FullPanelSubTab.CLIPS && prefs.enableClipVault && !redactLockscreen -> FullPanelSubTab.CLIPS
                activeSubTab == FullPanelSubTab.HISTORY && !redactLockscreen && state.recentNotifications.isNotEmpty() -> FullPanelSubTab.HISTORY
                else -> FullPanelSubTab.EVENT
            }
            val animKey = FullPanelCenterKey(
                isEditing = isEditingLayout,
                tab = resolvedTab,
                eventId = primary?.id,
                event = primary,
            )
            AnimatedContent(
                targetState = animKey,
                contentKey = { key ->
                    if (key.isEditing) "inline_editor" else "${key.tab.name}:${key.eventId ?: "standby"}"
                },
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tabContentSpec) + scaleIn(initialScale = 0.97f, animationSpec = tabContentSpec)) togetherWith
                        (fadeOut(tabContentSpec) + scaleOut(targetScale = 0.98f, animationSpec = tabContentSpec))
                },
                label = "full_panel_center_card",
            ) { targetKey ->
                val targetPrimary = targetKey.event
                when {
                    targetKey.isEditing -> {
                        FullPanelInlineEditorCard(
                            prefs = prefs,
                            accentColor = accentColor,
                            strings = strings,
                            callbacks = callbacks,
                            onDone = { isEditingLayout = false },
                        )
                    }
                    targetKey.tab == FullPanelSubTab.RECORDINGS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            RecordingsHistoryCard(
                                snapshot = recorderSnapshot,
                                accentColor = accentColor,
                                onToggleRecord = callbacks::onToggleRecording,
                                onStopRecord = callbacks::onStopRecording,
                                onTogglePlayback = callbacks::onToggleRecordingPlayback,
                                onShare = callbacks::onShareRecording,
                                onDelete = callbacks::onDeleteRecording,
                                maxVisibleItems = 8,
                                compactHeader = true,
                            )
                        }
                    }
                    targetKey.tab == FullPanelSubTab.CLIPS -> {
                        ClipVaultPanelCard(
                            items = state.clipVault,
                            pendingUndoItems = state.pendingClipVaultUndo,
                            accentColor = accentColor,
                            redactLockscreen = redactLockscreen,
                            callbacks = callbacks,
                            onDone = { activeSubTab = FullPanelSubTab.EVENT },
                        )
                    }
                    targetKey.tab == FullPanelSubTab.HISTORY -> {
                        RecentNotificationsHistoryCard(
                            notifications = state.recentNotifications,
                            accentColor = accentColor,
                            redactLockscreen = false,
                            callbacks = callbacks,
                            onDone = { activeSubTab = FullPanelSubTab.EVENT },
                        )
                    }
                    targetPrimary != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            InteractiveExpandedContent(
                                event = targetPrimary,
                                state = state,
                                prefs = prefs,
                                accentColor = accentColor,
                                callbacks = callbacks,
                                forceFullVisualizer = forceFullVisualizer,
                                visualizerBandsFlow = visualizerBandsFlow,
                                mediaExpandMode = mediaExpandMode,
                                onChangeMediaExpandMode = onChangeMediaExpandMode,
                                isRenamingTimer = isRenamingTimer,
                                onChangeRenamingTimer = onChangeRenamingTimer,
                                allowInternalScroll = false,
                            )
                        }
                    }
                    else -> {
                        StandbyTelemetryCard(
                            state = state,
                            prefs = prefs,
                            accentColor = accentColor,
                            onExecuteShortcut = callbacks::onExecuteStandbyShortcut,
                            onShowHistory = if (state.recentNotifications.isNotEmpty() && !redactLockscreen) {
                                { activeSubTab = FullPanelSubTab.HISTORY }
                            } else {
                                null
                            },
                            onSelectRingerProfile = callbacks::onSelectRingerProfile,
                            onToggleDnd = callbacks::onToggleDnd,
                        )
                    }
                }
            }
        }

        // Quick quiet-pause bar
        if (prefs.fullPanelShowPauseBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_panel_pause_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (state.isCapsulePaused) accentColor else NothingGrayLight,
                        modifier = Modifier.size(13.dp),
                    )
                    var nowPauseMs by remember(state.capsulePausedUntilMs) { mutableLongStateOf(System.currentTimeMillis()) }
                    val pauseActive = state.capsulePausedUntilMs > nowPauseMs
                    LaunchedEffect(state.capsulePausedUntilMs) {
                        if (state.capsulePausedUntilMs <= 0L) return@LaunchedEffect
                        while (true) {
                            val current = System.currentTimeMillis()
                            nowPauseMs = current
                            val remaining = state.capsulePausedUntilMs - current
                            if (remaining <= 0L) {
                                callbacks.onResumeCapsule()
                                break
                            }
                            delay(remaining.coerceAtMost(15_000L))
                        }
                    }
                    val remainingMinutes = if (pauseActive) {
                        (((state.capsulePausedUntilMs - nowPauseMs) + 59_999L) / 60_000L)
                            .toInt()
                            .coerceAtLeast(1)
                    } else {
                        0
                    }
                    Text(
                        text = if (pauseActive) {
                            strings.pauseActiveBadge(remainingMinutes)
                        } else {
                            strings.pauseCapsuleTitle
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = if (pauseActive) accentColor else NothingGrayLight,
                        ),
                        maxLines = 1,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.capsulePausedUntilMs > System.currentTimeMillis()) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { callbacks.onResumeCapsule() }
                                .testTag("panel_resume_capsule_button"),
                            shape = RoundedCornerShape(50),
                            color = accentColor,
                        ) {
                            Text(
                                text = strings.resumeNowBtn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { callbacks.onPauseCapsule(15) }
                                .testTag("panel_pause_15m_button"),
                            shape = RoundedCornerShape(50),
                            color = NothingSurfaceElevated,
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Text(
                                text = strings.pause15mBtn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NothingWhite,
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { callbacks.onPauseCapsule(60) }
                                .testTag("panel_pause_1h_button"),
                            shape = RoundedCornerShape(50),
                            color = NothingSurfaceElevated,
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Text(
                                text = strings.pause1hBtn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NothingWhite,
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // 1-Tap Quick Timer / Pomodoro Presets strip (configurable durations + repeat last)
        if (prefs.fullPanelShowTimerPresets) {
            val hasLastTimer = state.lastTimerDurationSec > 0L
            val timerPresets = remember(prefs.fullPanelTimerPresetsSec) {
                prefs.fullPanelTimerPresetsSec.ifEmpty { FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC }.take(4)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (hasLastTimer || timerPresets.size > 4) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                    .testTag("full_panel_timer_presets_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasLastTimer) {
                    val lastChipLabel = state.lastTimerLabel.ifBlank {
                        InternalTimerEngine.formatDuration(state.lastTimerDurationSec * 1000L)
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { callbacks.onRepeatLastTimer() }
                            .testTag("timer_repeat_last_button"),
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.2f),
                        border = BorderStroke(0.9.dp, accentColor),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = strings.timerRepeatLastBtn(lastChipLabel),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NothingWhite,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
                timerPresets.forEach { sec ->
                    val chipLabel = when (sec) {
                        60 -> strings.timerPreset1m
                        300 -> strings.timerPreset5m
                        600 -> strings.timerPreset10m
                        1500 -> strings.timerPreset25m
                        else -> FullPanelToolCatalog.formatDurationChip(sec)
                    }
                    val tag = when (sec) {
                        60 -> "panel_timer_preset_1m"
                        300 -> "panel_timer_preset_5m"
                        600 -> "panel_timer_preset_10m"
                        1500 -> "panel_timer_preset_25m"
                        else -> "panel_timer_preset_${sec}s"
                    }
                    Surface(
                        modifier = Modifier
                            .then(if (hasLastTimer) Modifier else Modifier.weight(1f))
                            .clip(RoundedCornerShape(50))
                            .clickable { callbacks.onStartQuickTimer(sec.toLong(), "${strings.timerFallbackLabel} $chipLabel") }
                            .testTag(tag),
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(0.8.dp, NothingBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (hasLastTimer) 10.dp else 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NothingWhite,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Configurable Quick Tools Row
        if (prefs.fullPanelShowQuickTools) {
            val activeTools = remember(prefs.fullPanelQuickTools) {
                prefs.fullPanelQuickTools.ifEmpty { FullPanelToolCatalog.DEFAULT_TOOLS }.take(4)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_panel_quick_tools_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                activeTools.forEach { toolId ->
                    val (label, icon, isHighlighted) = resolveFullPanelToolUi(
                        toolId = toolId,
                        state = state,
                        strings = strings,
                        lang = lang,
                    )
                    val bgColor = if (isHighlighted) accentColor else NothingSurfaceElevated
                    val contentColor = when {
                        isHighlighted && accentColor == NothingWhite -> NothingObsidian
                        isHighlighted -> NothingWhite
                        toolId == FullPanelToolCatalog.TOOL_REC -> accentColor
                        else -> NothingWhite
                    }
                    IslandPillActionButton(
                        label = label,
                        icon = icon,
                        backgroundColor = bgColor,
                        contentColor = contentColor,
                        height = 34.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("panel_quick_tool_${toolId.removePrefix("tool:")}"),
                        onClick = { callbacks.onExecuteFullPanelTool(toolId) },
                    )
                }
            }
        }
    }
}

private fun resolveFullPanelToolUi(
    toolId: String,
    state: IslandState,
    strings: IslandStrings,
    lang: AppLanguage,
): Triple<String, ImageVector, Boolean> = when (toolId) {
    FullPanelToolCatalog.TOOL_FOCUS -> Triple(strings.standbyQuickFocus, Icons.Rounded.Bolt, false)
    FullPanelToolCatalog.TOOL_TORCH -> Triple(
        strings.standbyQuickTorch,
        if (state.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
        state.isTorchOn,
    )
    FullPanelToolCatalog.TOOL_SOS -> Triple(
        FullPanelToolCatalog.labelFor(toolId, lang),
        Icons.Rounded.Bolt,
        state.isTorchSosActive,
    )
    FullPanelToolCatalog.TOOL_REC -> Triple(strings.standbyQuickRec, Icons.Rounded.Mic, false)
    FullPanelToolCatalog.TOOL_CLIP_NOTE -> Triple(
        FullPanelToolCatalog.labelFor(toolId, lang),
        Icons.Rounded.ContentCopy,
        false,
    )
    FullPanelToolCatalog.TOOL_DND -> Triple(
        FullPanelToolCatalog.labelFor(toolId, lang),
        Icons.Rounded.DoNotDisturbOn,
        state.isDndActive,
    )
    FullPanelToolCatalog.TOOL_SETTINGS -> Triple(
        FullPanelToolCatalog.labelFor(toolId, lang),
        Icons.Rounded.Settings,
        false,
    )
    FullPanelToolCatalog.TOOL_COLLAPSE -> Triple(
        FullPanelToolCatalog.labelFor(toolId, lang),
        Icons.Rounded.Close,
        false,
    )
    else -> Triple(FullPanelToolCatalog.labelFor(toolId, lang), Icons.Rounded.Bolt, false)
}

@Composable
private fun FullPanelInlineEditorCard(
    prefs: IslandPreferences,
    accentColor: Color,
    strings: IslandStrings,
    callbacks: IslandActionCallbacks,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("full_panel_inline_editor"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.fullEditorTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { callbacks.onResetFullPanelDefaults() }
                        .testTag("full_panel_edit_reset"),
                    shape = RoundedCornerShape(50),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(0.8.dp, NothingBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(12.dp))
                        Text(
                            text = strings.fullEditorResetBtn,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                color = NothingWhite,
                            ),
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDone),
                    shape = RoundedCornerShape(50),
                    color = accentColor,
                ) {
                    Text(
                        text = strings.closeBtn,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }

        val toggleItems = listOf(
            Triple("header_count", strings.fullSectionHeaderCount, prefs.fullPanelShowHeaderCount),
            Triple("sub_tabs", strings.fullSectionSubTabs, prefs.fullPanelShowSubTabs),
            Triple("event_switcher", strings.fullSectionEventSwitcher, prefs.fullPanelShowEventSwitcher),
            Triple("pause_bar", strings.fullSectionPauseBar, prefs.fullPanelShowPauseBar),
            Triple("timer_presets", strings.fullSectionTimerPresets, prefs.fullPanelShowTimerPresets),
            Triple("quick_tools", strings.fullSectionQuickTools, prefs.fullPanelShowQuickTools),
        )
        toggleItems.forEach { (key, label, checked) ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { callbacks.onToggleFullPanelElement(key, !checked) }
                    .testTag("full_panel_edit_$key"),
                shape = RoundedCornerShape(12.dp),
                color = NothingSurfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(0.8.dp, if (checked) accentColor.copy(alpha = 0.45f) else NothingBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = checked,
                        onCheckedChange = { callbacks.onToggleFullPanelElement(key, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            checkedTrackColor = accentColor,
                            uncheckedThumbColor = NothingGrayLight,
                            uncheckedTrackColor = NothingCharcoal,
                        ),
                    )
                }
            }
        }
    }
}
