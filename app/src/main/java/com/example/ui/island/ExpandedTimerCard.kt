package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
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

@Composable
internal fun ExpandedTimerCard(
    event: IslandEvent.TimerEvent,
    state: IslandState,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
    isRenamingTimer: Boolean,
    onChangeRenamingTimer: (Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current.island
    val activeTimers = remember(state.activeEvents) {
        state.activeEvents.filterIsInstance<IslandEvent.TimerEvent>()
    }
    val hasRunningExternal = remember(activeTimers) {
        activeTimers.any { it.isExternal && it.isRunning && it.externalBaseTimeMs != null }
    }
    var externalTickMs by remember(hasRunningExternal) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasRunningExternal) {
        if (!hasRunningExternal) return@LaunchedEffect
        while (true) {
            externalTickMs = System.currentTimeMillis()
            delay(500L)
        }
    }
    if (activeTimers.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("multi_timer_switcher"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            activeTimers.forEach { timerItem ->
                val selected = timerItem.id == event.id
                val chipDurationMs = if (timerItem.isExternal && timerItem.isRunning && timerItem.externalBaseTimeMs != null) {
                    val base = timerItem.externalBaseTimeMs
                    if (timerItem.isStopwatch) (externalTickMs - base).coerceAtLeast(0L)
                    else (base - externalTickMs).coerceAtLeast(0L)
                } else {
                    timerItem.currentMs
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { callbacks.onSelectEvent(timerItem.id) }
                        .testTag("timer_switch_${timerItem.id}"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accentColor else NothingSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) accentColor else NothingBorder),
                ) {
                    Text(
                        text = "${timerItem.label.take(10)} • ${InternalTimerEngine.formatDuration(chipDurationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.sp,
                            color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = event.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!event.isExternal) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onChangeRenamingTimer(!isRenamingTimer) }
                            .testTag("timer_rename_toggle"),
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(0.8.dp, NothingBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.timerRenameBtn,
                                tint = accentColor,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = strings.timerRenameBtn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = NothingWhite,
                                ),
                            )
                        }
                    }
                }
                if (event.isDemo) DemoChip()
            }
            LiveTimerDisplayText(
                event = event,
                isScreenInteractive = state.isScreenInteractive,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                ),
                fallbackText = strings.timerRunning,
            )
        }
        val progress = if (event.totalMs > 0L) (event.currentMs.toFloat() / event.totalMs) else 0.5f
        DotMatrixCircularRing(
            progress = progress,
            accentColor = accentColor,
            modifier = Modifier.size(50.dp),
        )
    }

    if (isRenamingTimer && !event.isExternal) {
        var draftLabel by remember(event.id) { mutableStateOf(event.label) }
        val focusManager = LocalFocusManager.current
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        if (draftLabel.isEmpty()) {
                            Text(
                                text = strings.timerRenameHint,
                                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                            )
                        }
                        BasicTextField(
                            value = draftLabel,
                            onValueChange = { draftLabel = it.take(24) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (draftLabel.isNotBlank()) {
                                        callbacks.onRenameTimer(event.id, draftLabel)
                                    }
                                    focusManager.clearFocus()
                                    onChangeRenamingTimer(false)
                                },
                            ),
                            cursorBrush = SolidColor(accentColor),
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = NothingWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timer_rename_input"),
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (draftLabel.isNotBlank()) {
                                callbacks.onRenameTimer(event.id, draftLabel)
                            }
                            onChangeRenamingTimer(false)
                        }
                        .testTag("timer_rename_save"),
                    shape = RoundedCornerShape(50),
                    color = accentColor,
                ) {
                    Text(
                        text = strings.timerSaveNameBtn,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                strings.timerQuickRenamePresets.forEachIndexed { idx, quickName ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                callbacks.onRenameTimer(event.id, quickName)
                                onChangeRenamingTimer(false)
                            }
                            .testTag("timer_quick_rename_$idx"),
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(0.8.dp, NothingBorder),
                    ) {
                        Text(
                            text = quickName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NothingWhite,
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }

    val isPomodoro = event.id == InternalTimerEngine.INTERNAL_POMODORO_EVENT_ID
    if (event.isFinishedAlert) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IslandPillActionButton(
                label = strings.timerSnooze5mBtn,
                icon = Icons.Rounded.Snooze,
                backgroundColor = accentColor,
                contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier
                    .weight(1f)
                    .testTag("timer_snooze_button"),
                onClick = { callbacks.onSnoozeFinishedTimer(event.id, 300L) },
            )
            IslandPillActionButton(
                label = strings.timerSilenceBtn,
                icon = Icons.Rounded.Stop,
                backgroundColor = NothingRed,
                contentColor = NothingWhite,
                modifier = Modifier
                    .weight(1f)
                    .testTag("timer_silence_button"),
                onClick = { callbacks.onSilenceFinishedTimer(event.id) },
            )
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IslandPillActionButton(
                label = if (event.isRunning) strings.timerPauseBtn else strings.timerResumeBtn,
                icon = if (event.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                backgroundColor = accentColor,
                contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onTimerToggle(event) },
            )
            if (isPomodoro) {
                IslandPillActionButton(
                    label = strings.timerSkipBtn,
                    icon = Icons.Rounded.SkipNext,
                    backgroundColor = NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier.weight(0.85f),
                    onClick = { callbacks.onSkipPomodoroPhase(event.id) },
                )
            } else if (!event.isExternal && !event.isStopwatch) {
                IslandPillActionButton(
                    label = strings.timerPlus1m,
                    icon = Icons.Rounded.Add,
                    backgroundColor = NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier.weight(0.75f),
                    onClick = { callbacks.onTimerAddMinute(event) },
                )
            }
            IslandPillActionButton(
                label = strings.stopLabel,
                icon = Icons.Rounded.Stop,
                backgroundColor = NothingCharcoal,
                contentColor = NothingWhite,
                modifier = Modifier.weight(0.85f),
                onClick = { callbacks.onTimerStop(event) },
            )
        }
    }
}
