package com.example.ui.island

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.AdjustmentHudKind
import com.example.domain.model.AdjustmentHudState
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun ExpandedHeaderHandleStrip(
    event: IslandEvent,
    state: IslandState,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = NothingSurfaceElevated.copy(alpha = 0.85f),
            border = BorderStroke(0.8.dp, NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = event.category.shortCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = NothingGrayLight,
                    ),
                )
            }
        }

        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(NothingBorder),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (state.activeEvents.size > 1) {
                val currentIdx = state.activeEvents.indexOfFirst { it.id == event.id }.coerceAtLeast(0) + 1
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onCyclePreviousEvent() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = strings.prevEventCd,
                        tint = NothingGrayLight,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "$currentIdx/${state.activeEvents.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = accentColor,
                    ),
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onCycleNextEvent() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = strings.nextEventCd,
                        tint = NothingGrayLight,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (state.isExpandedPinned) accentColor.copy(alpha = 0.22f) else NothingSurfaceElevated.copy(alpha = 0.7f))
                    .clickable { callbacks.onToggleExpandedPinned() }
                    .testTag("expanded_pin_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (state.isExpandedPinned) strings.unpinExpandedCd else strings.pinExpandedCd,
                    tint = if (state.isExpandedPinned) accentColor else NothingGrayLight,
                    modifier = Modifier.size(14.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(NothingSurfaceElevated.copy(alpha = 0.7f))
                    .clickable { callbacks.onCollapse() }
                    .testTag("expanded_collapse_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.collapseLabel,
                    tint = NothingGrayLight,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
internal fun AdjustmentHudOverlayPill(
    hud: AdjustmentHudState,
    accentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = NothingObsidian.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        modifier = Modifier.testTag("island_adjustment_hud"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (hud.kind == AdjustmentHudKind.VOLUME) {
                    Icons.AutoMirrored.Rounded.VolumeUp
                } else {
                    Icons.Rounded.BrightnessHigh
                },
                contentDescription = hud.label,
                tint = accentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = hud.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = NothingWhite,
                    fontSize = 9.sp,
                ),
            )
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NothingSurfaceElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hud.levelPercent.coerceIn(0, 100) / 100f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accentColor),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.conditionalMarquee(enabled: Boolean): Modifier =
    if (enabled) this.basicMarquee(iterations = Int.MAX_VALUE) else this

private enum class AlertHistoryFilter {
    ALL,
    OTP,
    VIP,
}

@Composable
internal fun RecentNotificationsHistoryCard(
    notifications: List<IslandEvent.NotificationEvent>,
    accentColor: Color,
    redactLockscreen: Boolean,
    callbacks: IslandActionCallbacks,
    onDone: () -> Unit,
) {
    val strings = LocalAppStrings.current.island
    var filterMode by remember { mutableStateOf(AlertHistoryFilter.ALL) }
    val filteredNotifications = remember(notifications, filterMode) {
        when (filterMode) {
            AlertHistoryFilter.ALL -> notifications
            AlertHistoryFilter.OTP -> notifications.filter { it.detectedOtpCode != null }
            AlertHistoryFilter.VIP -> notifications.filter { it.isEssential }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.recentAlertsHeader(filteredNotifications.size),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accentColor,
                ),
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!redactLockscreen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredNotifications.firstOrNull()?.let { latest ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    callbacks.onCopyText(formatNotificationHistoryCopyText(latest), latest.appName)
                                }
                                .testTag("notif_history_copy_latest_btn"),
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = strings.notifHistoryCopyLatestBtn,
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
                    Text(
                        text = strings.clearAllLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                callbacks.onClearRecentNotifications()
                                onDone()
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val filters = listOf(
                Triple(AlertHistoryFilter.ALL, strings.alertsFilterAll, "alerts_filter_all"),
                Triple(AlertHistoryFilter.OTP, strings.alertsFilterOtp, "alerts_filter_otp"),
                Triple(AlertHistoryFilter.VIP, strings.alertsFilterVip, "alerts_filter_vip"),
            )
            filters.forEach { (mode, label, tag) ->
                val selected = filterMode == mode
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { filterMode = mode }
                        .testTag(tag),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accentColor else NothingSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) accentColor else NothingBorder),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.sp,
                            color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        filteredNotifications.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NothingSurfaceElevated.copy(alpha = 0.85f))
                    .then(
                        if (redactLockscreen) {
                            Modifier
                        } else {
                            Modifier.clickable { callbacks.onOpenEventApp(item) }
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (redactLockscreen) Icons.Rounded.Lock else Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (redactLockscreen) item.appName else "${item.sender} • ${item.appName}",
                        style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (redactLockscreen) {
                            strings.notifProtectedSub
                        } else {
                            item.message.ifBlank { strings.tapToOpenLabel }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!redactLockscreen) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(NothingCharcoal.copy(alpha = 0.85f))
                            .clickable {
                                callbacks.onCopyText(formatNotificationHistoryCopyText(item), item.appName)
                            }
                            .testTag("notif_history_copy_item_$index"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.notifHistoryCopyCd,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = strings.liveOpenBtn,
                        tint = NothingGrayLight,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

internal fun formatNotificationHistoryCopyText(item: IslandEvent.NotificationEvent): String {
    val sender = item.sender.trim()
    val message = item.message.trim()
    return when {
        sender.isNotBlank() && message.isNotBlank() -> "$sender: $message"
        message.isNotBlank() -> message
        sender.isNotBlank() -> sender
        else -> item.appName
    }
}

@Composable
internal fun BluetoothBatteryRingIcon(
    icon: ImageVector,
    batteryPercent: Int?,
    accentColor: Color,
    iconSize: Dp = 13.dp,
    ringSize: Dp = 20.dp,
    tint: Color = NothingWhite,
) {
    val pct = batteryPercent?.coerceIn(0, 100)
    val ringColor = when {
        pct == null -> Color.Transparent
        pct <= 20 -> NothingRed
        pct >= 60 -> NothingEmerald
        else -> accentColor
    }
    Box(
        modifier = Modifier
            .size(ringSize)
            .then(if (pct != null) Modifier.testTag("bt_battery_ring") else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (pct != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 2.dp.toPx()
                drawArc(
                    color = NothingGrayLight.copy(alpha = 0.25f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = (pct / 100f) * 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = pct?.let { "$it%" },
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun AlbumArtThumb(
    bitmap: Bitmap?,
    accentColor: Color,
    size: Dp,
) {
    val safeBitmap = bitmap?.takeIf { !it.isRecycled }
    if (safeBitmap != null) {
        Image(
            bitmap = safeBitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(NothingSurfaceElevated)
                .border(1.dp, NothingBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accentColor)
        }
    }
}

@Composable
internal fun LiveTimerDisplayText(
    event: IslandEvent.TimerEvent,
    isScreenInteractive: Boolean,
    style: TextStyle,
    fallbackText: String,
) {
    val baseTimeMs = event.externalBaseTimeMs
    if (!event.isExternal) {
        Text(
            text = InternalTimerEngine.formatDuration(event.currentMs),
            style = style,
            maxLines = 1,
        )
        return
    }
    if (baseTimeMs == null) {
        Text(
            text = fallbackText,
            style = style,
            maxLines = 1,
        )
        return
    }
    var displayMs by remember(baseTimeMs, event.isStopwatch, event.isRunning) {
        mutableLongStateOf(
            if (event.isStopwatch) (System.currentTimeMillis() - baseTimeMs).coerceAtLeast(0L)
            else (baseTimeMs - System.currentTimeMillis()).coerceAtLeast(0L),
        )
    }
    LaunchedEffect(baseTimeMs, event.isStopwatch, event.isRunning, isScreenInteractive) {
        if (!event.isRunning || !isScreenInteractive) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            displayMs = if (event.isStopwatch) (now - baseTimeMs).coerceAtLeast(0L)
            else (baseTimeMs - now).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    Text(
        text = InternalTimerEngine.formatDuration(displayMs),
        style = style,
        maxLines = 1,
    )
}

@Composable
internal fun LiveCallTimerText(
    startedAtElapsedMs: Long,
    isCallActive: Boolean,
    isScreenInteractive: Boolean,
    color: Color,
) {
    var elapsedSec by remember(startedAtElapsedMs, isCallActive) {
        mutableLongStateOf(
            if (isCallActive) ((SystemClock.elapsedRealtime() - startedAtElapsedMs) / 1000L).coerceAtLeast(0L) else 0L,
        )
    }
    LaunchedEffect(startedAtElapsedMs, isCallActive, isScreenInteractive) {
        if (!isCallActive || !isScreenInteractive) return@LaunchedEffect
        while (true) {
            elapsedSec = ((SystemClock.elapsedRealtime() - startedAtElapsedMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    val strings = LocalAppStrings.current.island
    Text(
        text = if (isCallActive) InternalTimerEngine.formatDuration(elapsedSec * 1000L) else strings.ringingLabel,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = color,
            fontSize = 10.sp,
        ),
    )
}

@Composable
internal fun DemoChip() {
    val strings = LocalAppStrings.current.island
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NothingRed.copy(alpha = 0.22f))
            .border(0.8.dp, NothingRed, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            text = strings.demoBadge,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                color = NothingRed,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
internal fun IslandRoundControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NothingSurfaceElevated,
    iconTint: Color = NothingWhite,
    size: Dp = 42.dp,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun IslandPillActionButton(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
) {
    Surface(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = backgroundColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun bluetoothIcon(kind: BluetoothDeviceKind): ImageVector = when (kind) {
    BluetoothDeviceKind.EARBUDS, BluetoothDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
    BluetoothDeviceKind.WATCH -> Icons.Rounded.Watch
    else -> Icons.Rounded.Bluetooth
}

@Composable
internal fun CapsuleAudioVisualizer(
    isPlaying: Boolean,
    accentColor: Color,
    style: VisualizerStyle,
    enableAnimation: Boolean,
    useRealAudio: Boolean,
    fallbackBands: List<Float>,
    visualizerBandsFlow: StateFlow<List<Float>>?,
    modifier: Modifier = Modifier,
) {
    val liveBands = if (useRealAudio && visualizerBandsFlow != null) {
        visualizerBandsFlow.collectAsState().value
    } else if (useRealAudio) {
        fallbackBands
    } else {
        emptyList()
    }
    when (style) {
        VisualizerStyle.CLASSIC_FFT -> ClassicAudioVisualizerBars(
            isPlaying = isPlaying,
            accentColor = accentColor,
            enableAnimation = enableAnimation,
            spectrumBands = liveBands,
            modifier = modifier,
        )
        VisualizerStyle.DOT_MATRIX_EQ,
        VisualizerStyle.CAPSULE_PULSE_GLOW -> DotMatrixEqualizer(
            isPlaying = isPlaying,
            accentColor = accentColor,
            enableAnimation = enableAnimation,
            spectrumBands = liveBands,
            modifier = modifier,
        )
    }
}

@Composable
internal fun CapsulePerimeterPulseHalo(
    enabled: Boolean,
    glowColor: Color,
    shape: RoundedCornerShape,
    visualizerBandsFlow: StateFlow<List<Float>>?,
    fallbackBands: List<Float>,
    isPlaying: Boolean,
    hasVipOrGlyph: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val liveBands = if (isPlaying && visualizerBandsFlow != null) {
        visualizerBandsFlow.collectAsState().value
    } else if (isPlaying) {
        fallbackBands
    } else {
        emptyList()
    }
    val peakEnergy = liveBands.maxOrNull()?.coerceIn(0f, 1f) ?: if (isPlaying) 0.55f else 0.7f
    val haloAlpha = if (hasVipOrGlyph) 0.62f else (0.24f + peakEnergy * 0.48f).coerceIn(0.24f, 0.78f)
    Box(
        modifier = modifier
            .border(
                width = if (hasVipOrGlyph) 2.2.dp else 1.8.dp,
                color = glowColor.copy(alpha = haloAlpha),
                shape = shape,
            )
            .testTag("capsule_contour_pulse_halo"),
    )
}

internal fun systemExtraIcon(kind: SystemExtraKind): ImageVector = when (kind) {
    SystemExtraKind.ALARM -> Icons.Rounded.Alarm
    SystemExtraKind.DOWNLOAD -> Icons.Rounded.Download
    SystemExtraKind.USB -> Icons.Rounded.Usb
    SystemExtraKind.RINGER_MODE -> Icons.Rounded.NotificationsOff
    SystemExtraKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    SystemExtraKind.NETWORK_SPEED -> Icons.Rounded.Speed
    SystemExtraKind.SHELF -> Icons.Rounded.Bookmark
    else -> Icons.Rounded.Bolt
}
