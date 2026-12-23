package com.example.ui.island

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.system.InternalTimerEngine
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import java.util.Locale

@Composable
internal fun ExpandedNavigationCard(
    event: IslandEvent.NavigationEvent,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DotMatrixTurnGlyph(
            direction = event.turnDirection,
            accentColor = accentColor,
            modifier = Modifier.size(48.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = event.distanceText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = DotoFontFamily,
                        color = accentColor,
                    ),
                )
                if (event.isDemo) DemoChip()
            }
            Text(
                text = event.instruction,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${event.appName} • ${event.etaText}",
                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IslandPillActionButton(
            label = strings.navOpenMaps,
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            backgroundColor = NothingSurfaceElevated,
            contentColor = NothingWhite,
            modifier = Modifier.weight(1f),
            onClick = { callbacks.onOpenEventApp(event) },
        )
        IslandPillActionButton(
            label = strings.collapseLabel,
            icon = Icons.Rounded.Close,
            backgroundColor = NothingCharcoal,
            contentColor = NothingGrayLight,
            modifier = Modifier.weight(1f),
            onClick = callbacks::onCollapse,
        )
    }
}

@Composable
internal fun ExpandedRecordingCard(
    event: IslandEvent.RecordingEvent,
    state: IslandState,
    prefs: IslandPreferences,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (event.isPaused) strings.recPaused.uppercase() else strings.recRecording.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = NothingRed),
                )
                if (event.isDemo) DemoChip()
            }
            Text(
                text = InternalTimerEngine.formatDuration(event.elapsedMs),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                ),
            )
        }
        DotMatrixWaveform(
            amplitude = event.amplitude,
            isActive = !event.isPaused,
            accentColor = NothingRed,
            enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
            modifier = Modifier.size(width = 96.dp, height = 38.dp),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IslandPillActionButton(
            label = if (event.isPaused) strings.timerResumeBtn else strings.timerPauseBtn,
            icon = if (event.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            backgroundColor = NothingSurfaceElevated,
            contentColor = NothingWhite,
            modifier = Modifier.weight(1f),
            onClick = callbacks::onToggleRecording,
        )
        IslandPillActionButton(
            label = strings.saveLabel,
            icon = Icons.Rounded.Stop,
            backgroundColor = NothingRed,
            contentColor = NothingWhite,
            modifier = Modifier.weight(1f),
            onClick = callbacks::onStopRecording,
        )
    }
}

@Composable
internal fun ExpandedBluetoothCard(
    event: IslandEvent.BluetoothEvent,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = bluetoothIcon(event.deviceKind),
            contentDescription = null,
            tint = NothingWhite,
            modifier = Modifier.size(34.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.deviceName,
                style = MaterialTheme.typography.titleLarge,
                color = NothingWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (event.isConnected) strings.btActiveDeviceSub else strings.btDisconnectedDeviceSub,
                style = MaterialTheme.typography.bodySmall,
                color = if (event.isConnected) NothingEmerald else NothingGrayLight,
            )
        }
        event.batteryPercent?.let {
            DotMatrixCircularRing(
                progress = it / 100f,
                accentColor = NothingEmerald,
                modifier = Modifier.size(44.dp),
            )
        }
    }
    IslandPillActionButton(
        label = strings.closeBtn,
        icon = Icons.Rounded.Close,
        backgroundColor = NothingSurfaceElevated,
        contentColor = NothingWhite,
        modifier = Modifier.fillMaxWidth(),
        onClick = { callbacks.onDismissEvent(event.id) },
    )
}

@Composable
internal fun ExpandedBatteryCard(
    event: IslandEvent.BatteryEvent,
    accentColor: Color,
) {
    val strings = LocalAppStrings.current.island
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        event.reachedTargetPercent != null -> strings.batteryOptimalTag(event.reachedTargetPercent)
                        event.isFastCharging -> strings.batteryFast.uppercase()
                        event.isCharging -> strings.batteryCharging.uppercase()
                        else -> strings.batteryHeaderTag
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (event.reachedTargetPercent != null) accentColor else NothingEmerald,
                )
                event.temperatureC?.let { temp ->
                    Text(
                        text = "${String.format(Locale.US, "%.1f", temp)}°C",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingGrayLight,
                        ),
                    )
                }
                if (event.isDemo) DemoChip()
            }
            Text(
                text = "${event.levelPercent}%",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                ),
            )
        }
        DotMatrixCircularRing(
            progress = event.levelPercent / 100f,
            accentColor = NothingEmerald,
            modifier = Modifier.size(54.dp),
        )
    }
    DotMatrixProgressBar(
        progress = event.levelPercent / 100f,
        accentColor = NothingEmerald,
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    )
}

@Composable
internal fun ExpandedSystemExtraCard(
    event: IslandEvent.SystemExtraEvent,
    state: IslandState,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    when (event.kind) {
        SystemExtraKind.FLASHLIGHT -> {
            val maxLvl = state.torchMaxStrengthLevel.coerceAtLeast(1)
            val curLvl = state.torchStrengthLevel.coerceIn(1, maxLvl)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Rounded.FlashlightOn,
                    contentDescription = strings.torchTitle,
                    tint = if (state.isTorchSosActive) NothingRed else accentColor,
                    modifier = Modifier.size(30.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    Text(event.subtitle, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight, maxLines = 1)
                }
            }
            if (maxLvl > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "LVL $curLvl/$maxLvl",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = accentColor,
                        ),
                    )
                    Slider(
                        value = curLvl.toFloat(),
                        onValueChange = { callbacks.onSetTorchStrength(it.toInt().coerceIn(1, maxLvl)) },
                        valueRange = 1f..maxLvl.toFloat(),
                        steps = (maxLvl - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = NothingSurfaceElevated,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashlight_strength_slider"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IslandPillActionButton(
                    label = if (state.isTorchSosActive) strings.torchStopSosLabel else strings.torchModeSosLabel,
                    icon = Icons.Rounded.Bolt,
                    backgroundColor = if (state.isTorchSosActive) NothingRed else NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flashlight_sos_button"),
                    onClick = callbacks::onToggleTorchSos,
                )
                IslandPillActionButton(
                    label = strings.torchOffBtn,
                    icon = Icons.Rounded.FlashlightOff,
                    backgroundColor = accentColor,
                    contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flashlight_off_button"),
                    onClick = callbacks::onToggleFlashlight,
                )
            }
        }
        SystemExtraKind.SHELF -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shelf_interactive_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.shelfHeaderTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accentColor,
                            ),
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.subtitle.isNotBlank()) {
                            Text(
                                text = event.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IslandPillActionButton(
                        label = strings.shelfCopyBtn,
                        icon = Icons.Rounded.ContentCopy,
                        backgroundColor = accentColor,
                        contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shelf_copy_button"),
                        onClick = {
                            callbacks.onCopyText(
                                event.actionUrl?.takeIf { it.isNotBlank() } ?: event.title,
                                event.subtitle,
                            )
                        },
                    )
                    val safeWebUrl = event.actionUrl?.trim()?.takeIf { candidate ->
                        candidate.startsWith("https://", ignoreCase = true) ||
                            candidate.startsWith("http://", ignoreCase = true)
                    }
                    safeWebUrl?.let { url ->
                        IslandPillActionButton(
                            label = strings.shelfOpenLinkBtn,
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = NothingSurfaceElevated,
                            contentColor = NothingWhite,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shelf_open_button"),
                            onClick = { callbacks.onOpenUrl(url) },
                        )
                    }
                    IslandRoundControlButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.closeBtn,
                        modifier = Modifier.testTag("shelf_dismiss_button"),
                        onClick = { callbacks.onDismissEvent(event.id) },
                    )
                }
            }
        }
        else -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(systemExtraIcon(event.kind), contentDescription = null, tint = accentColor, modifier = Modifier.size(30.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(event.subtitle, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val hasProgress = event.progress != null ||
                event.progressSegments.isNotEmpty() ||
                event.progressPoints.isNotEmpty() ||
                event.isIndeterminateProgress
            if (hasProgress) {
                if (event.progressSegments.isNotEmpty() || event.progressPoints.isNotEmpty() || event.isIndeterminateProgress) {
                    DotMatrixSegmentedProgressBar(
                        progress = event.progress,
                        segments = event.progressSegments,
                        points = event.progressPoints,
                        isIndeterminate = event.isIndeterminateProgress,
                        accentColor = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .testTag("system_segmented_progress"),
                    )
                } else {
                    event.progress?.let { prog ->
                        DotMatrixProgressBar(
                            progress = prog,
                            accentColor = accentColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                        )
                    }
                }
            }
            IslandPillActionButton(
                label = strings.closeCd,
                icon = Icons.Rounded.Close,
                backgroundColor = NothingSurfaceElevated,
                contentColor = NothingWhite,
                modifier = Modifier.fillMaxWidth(),
                onClick = { callbacks.onDismissEvent(event.id) },
            )
        }
    }
}
