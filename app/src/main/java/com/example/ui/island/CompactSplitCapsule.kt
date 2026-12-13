package com.example.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.MultiEventMode
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.IslandStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

/**
 * Modo "Gota líquida dividida" para el estado compacto cuando hay 2+ eventos simultáneos.
 * Muestra el evento principal en el nodo izquierdo y el secundario en el nodo derecho,
 * flanqueando de forma simétrica el orificio de la cámara.
 */
@Composable
fun CompactSplitCapsuleContent(
    primary: IslandEvent,
    secondary: IslandEvent,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    showCameraCutoutHole: Boolean,
) {
    val animateMicro = prefs.enableMicroInteractions && state.isScreenInteractive
    val showUltraHalo = prefs.animationProfile == AnimationProfile.ULTRA && animateMicro
    val islandStrings = LocalAppStrings.current.island

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("compact_split_pill"),
    ) {
        if (prefs.enableLiquidMetaball) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("compact_metaball_canvas"),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas
                val midX = w / 2f
                val midY = h / 2f
                val waistHalfH = h * 0.28f
                val neckSpan = w * 0.14f

                val bridgePath = Path().apply {
                    moveTo(midX - neckSpan, midY - h * 0.42f)
                    cubicTo(
                        midX - neckSpan * 0.45f,
                        midY - waistHalfH,
                        midX + neckSpan * 0.45f,
                        midY - waistHalfH,
                        midX + neckSpan,
                        midY - h * 0.42f,
                    )
                    lineTo(midX + neckSpan, midY + h * 0.42f)
                    cubicTo(
                        midX + neckSpan * 0.45f,
                        midY + waistHalfH,
                        midX - neckSpan * 0.45f,
                        midY + waistHalfH,
                        midX - neckSpan,
                        midY + h * 0.42f,
                    )
                    close()
                }
                drawPath(
                    path = bridgePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            NothingSurfaceElevated.copy(alpha = 0.35f),
                            accentColor.copy(alpha = if (showUltraHalo) 0.22f else 0.12f),
                            NothingSurfaceElevated.copy(alpha = 0.35f),
                        ),
                        startX = midX - neckSpan,
                        endX = midX + neckSpan,
                    ),
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.08f),
                    topLeft = Offset(4f, 3f),
                    size = Size((w - 8f).coerceAtLeast(1f), (h - 6f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left liquid node: Primary Event
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(NothingSurfaceElevated.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                SplitEventGlyph(
                    event = primary,
                    accentColor = accentColor,
                    animateMicro = animateMicro,
                    showUltraHalo = showUltraHalo,
                )
                Text(
                    text = compactSplitPrimaryMetric(primary, islandStrings),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = NothingWhite,
                        fontSize = 9.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Center punch-hole camera bridge
            if (showCameraCutoutHole) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B0B0B))
                        .border(0.6.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 5.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.7f)),
                )
            }

            // Right liquid node: Secondary Event + extra badge if 3+
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(NothingSurfaceElevated.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = compactSplitSecondaryMetric(secondary, islandStrings),
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingGrayLight,
                            fontSize = 9.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SplitEventGlyph(
                        event = secondary,
                        accentColor = accentColor,
                        animateMicro = animateMicro,
                        showUltraHalo = false,
                    )
                    val extraRemainder = (state.activeEvents.size - 2).coerceAtLeast(0)
                    if (extraRemainder > 0 && prefs.multiEventMode == MultiEventMode.SHOW_COUNT_BADGE) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentColor)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "+$extraRemainder",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitEventGlyph(
    event: IslandEvent,
    accentColor: Color,
    animateMicro: Boolean,
    showUltraHalo: Boolean,
) {
    when (event) {
        is IslandEvent.MediaEvent -> {
            val art = event.albumArt?.takeIf { !it.isRecycled }
            if (art != null) {
                Image(
                    bitmap = art.asImageBitmap(),
                    contentDescription = event.title,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        is IslandEvent.CallEvent -> {
            DotMatrixLedPulse(
                color = if (event.callState == CallState.RINGING) NothingEmerald else accentColor,
                isPulsing = animateMicro,
                showHalo = showUltraHalo,
                modifier = Modifier.size(14.dp),
            )
        }
        is IslandEvent.NavigationEvent -> {
            DotMatrixTurnGlyph(
                direction = event.turnDirection,
                accentColor = accentColor,
                modifier = Modifier.size(15.dp),
            )
        }
        is IslandEvent.TimerEvent -> {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp),
            )
        }
        is IslandEvent.RecordingEvent -> {
            DotMatrixLedPulse(
                color = NothingRed,
                isPulsing = !event.isPaused && animateMicro,
                showHalo = showUltraHalo,
                modifier = Modifier.size(13.dp),
            )
        }
        is IslandEvent.NotificationEvent -> {
            val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
            if (iconBmp != null) {
                Image(
                    bitmap = iconBmp.asImageBitmap(),
                    contentDescription = event.appName,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        is IslandEvent.BluetoothEvent -> {
            BluetoothBatteryRingIcon(
                icon = splitBluetoothIcon(event.deviceKind),
                batteryPercent = event.batteryPercent,
                accentColor = accentColor,
                iconSize = 11.dp,
                ringSize = 18.dp,
            )
        }
        is IslandEvent.BatteryEvent -> {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (event.isCharging) NothingEmerald else accentColor,
                modifier = Modifier.size(14.dp),
            )
        }
        is IslandEvent.LiveActivityEvent -> {
            val lang = LocalAppStrings.current.language
            Icon(
                imageVector = liveActivityIcon(event.kind),
                contentDescription = event.kind.label(lang),
                tint = NothingEmerald,
                modifier = Modifier.size(14.dp),
            )
        }
        is IslandEvent.SystemExtraEvent -> {
            Icon(
                imageVector = splitSystemExtraIcon(event.kind),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private fun compactSplitPrimaryMetric(event: IslandEvent, strings: IslandStrings): String = when (event) {
    is IslandEvent.CallEvent -> if (event.callState == CallState.RINGING) strings.compactMetricCall else strings.compactMetricVoice
    is IslandEvent.MediaEvent -> if (event.isPlaying) "PLAY" else strings.compactMetricPause
    is IslandEvent.NavigationEvent -> event.distanceText.take(6)
    is IslandEvent.TimerEvent -> if (!event.isExternal) InternalTimerEngine.formatDuration(event.currentMs) else "TIME"
    is IslandEvent.RecordingEvent -> InternalTimerEngine.formatDuration(event.elapsedMs)
    is IslandEvent.BatteryEvent -> "${event.levelPercent}%"
    is IslandEvent.BluetoothEvent -> event.batteryPercent?.let { "$it%" } ?: "BT"
    is IslandEvent.NotificationEvent -> event.appName.take(5).uppercase()
    is IslandEvent.LiveActivityEvent -> event.primaryMetric.take(6)
    is IslandEvent.SystemExtraEvent -> when (event.kind) {
        SystemExtraKind.NETWORK_SPEED -> "NET"
        SystemExtraKind.SHELF -> "PIN"
        else -> "SYS"
    }
}

private fun compactSplitSecondaryMetric(event: IslandEvent, strings: IslandStrings): String = when (event) {
    is IslandEvent.CallEvent -> strings.compactMetricCall
    is IslandEvent.MediaEvent -> if (event.isPlaying) "♫" else "❚❚"
    is IslandEvent.NavigationEvent -> event.distanceText.take(5)
    is IslandEvent.TimerEvent -> if (!event.isExternal) InternalTimerEngine.formatDuration(event.currentMs) else "TM"
    is IslandEvent.RecordingEvent -> "REC"
    is IslandEvent.BatteryEvent -> "${event.levelPercent}%"
    is IslandEvent.BluetoothEvent -> event.batteryPercent?.let { "$it%" } ?: "BT"
    is IslandEvent.NotificationEvent -> event.appName.take(4).uppercase()
    is IslandEvent.LiveActivityEvent -> event.primaryMetric.take(5)
    is IslandEvent.SystemExtraEvent -> when (event.kind) {
        SystemExtraKind.NETWORK_SPEED -> "↓"
        SystemExtraKind.SHELF -> "PIN"
        else -> "SYS"
    }
}

private fun splitBluetoothIcon(kind: BluetoothDeviceKind): ImageVector = when (kind) {
    BluetoothDeviceKind.EARBUDS, BluetoothDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
    BluetoothDeviceKind.WATCH -> Icons.Rounded.Watch
    else -> Icons.Rounded.Bluetooth
}

private fun splitSystemExtraIcon(kind: SystemExtraKind): ImageVector = when (kind) {
    SystemExtraKind.ALARM -> Icons.Rounded.Alarm
    SystemExtraKind.DOWNLOAD -> Icons.Rounded.Download
    SystemExtraKind.USB -> Icons.Rounded.Usb
    SystemExtraKind.RINGER_MODE -> Icons.Rounded.NotificationsOff
    SystemExtraKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    SystemExtraKind.NETWORK_SPEED -> Icons.Rounded.Speed
    SystemExtraKind.SHELF -> Icons.Rounded.Bookmark
    else -> Icons.Rounded.Bolt
}
