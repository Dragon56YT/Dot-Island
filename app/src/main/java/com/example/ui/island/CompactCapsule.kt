package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun CompactIslandContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    showCameraCutoutHole: Boolean,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    forceFullVisualizer: Boolean = false,
) {
    val event = state.primaryEvent
    val secondary = state.secondaryEvent
    if (prefs.enableSplitPill && event != null && secondary != null) {
        CompactSplitCapsuleContent(
            primary = event,
            secondary = secondary,
            state = state,
            prefs = prefs,
            accentColor = accentColor,
            showCameraCutoutHole = showCameraCutoutHole,
        )
        return
    }
    val animateMicro = prefs.enableMicroInteractions && state.isScreenInteractive
    val showUltraHalo = prefs.animationProfile == AnimationProfile.ULTRA && animateMicro
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.island

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            when (event) {
                null -> {
                    DotMatrixLedPulse(
                        color = accentColor,
                        isPulsing = animateMicro,
                        showHalo = showUltraHalo,
                        modifier = Modifier.size(14.dp),
                    )
                }
                is IslandEvent.MediaEvent -> {
                    val art = event.albumArt?.takeIf { !it.isRecycled }
                    if (art != null) {
                        Image(
                            bitmap = art.asImageBitmap(),
                            contentDescription = event.title,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                is IslandEvent.CallEvent -> {
                    DotMatrixLedPulse(
                        color = if (event.callState == CallState.RINGING) NothingEmerald else accentColor,
                        isPulsing = animateMicro,
                        showHalo = true,
                        modifier = Modifier.size(16.dp),
                    )
                }
                is IslandEvent.NavigationEvent -> {
                    DotMatrixTurnGlyph(
                        direction = event.turnDirection,
                        accentColor = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                is IslandEvent.TimerEvent -> {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
                is IslandEvent.RecordingEvent -> {
                    DotMatrixLedPulse(
                        color = NothingRed,
                        isPulsing = !event.isPaused && animateMicro,
                        showHalo = true,
                        modifier = Modifier.size(15.dp),
                    )
                }
                is IslandEvent.NotificationEvent -> {
                    val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
                            contentDescription = event.appName,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                is IslandEvent.BluetoothEvent -> {
                    BluetoothBatteryRingIcon(
                        icon = bluetoothIcon(event.deviceKind),
                        batteryPercent = event.batteryPercent,
                        accentColor = accentColor,
                    )
                }
                is IslandEvent.BatteryEvent -> {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (event.isCharging) NothingEmerald else accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
                is IslandEvent.LiveActivityEvent -> {
                    Icon(
                        imageVector = liveActivityIcon(event.kind),
                        contentDescription = event.kind.label(lang),
                        tint = NothingEmerald,
                        modifier = Modifier.size(15.dp),
                    )
                }
                is IslandEvent.SystemExtraEvent -> {
                    Icon(
                        imageVector = systemExtraIcon(event.kind),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        if (showCameraCutoutHole) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0B0B))
                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), CircleShape),
            )
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                when (event) {
                    null -> {
                        Text(
                            text = "${state.batteryLevel}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NothingGrayLight,
                            ),
                        )
                    }
                    is IslandEvent.MediaEvent -> {
                        if (prefs.showBluetoothAudioBattery && event.outputBatteryPercent != null) {
                            BluetoothBatteryRingIcon(
                                icon = Icons.Rounded.Headphones,
                                batteryPercent = event.outputBatteryPercent,
                                accentColor = accentColor,
                                iconSize = 11.dp,
                                ringSize = 18.dp,
                            )
                        }
                        CapsuleAudioVisualizer(
                            isPlaying = event.isPlaying,
                            accentColor = accentColor,
                            style = prefs.visualizerStyle,
                            enableAnimation = animateMicro,
                            useRealAudio = prefs.enableRealAudioVisualizer || forceFullVisualizer,
                            fallbackBands = state.audioVisualizerBands,
                            visualizerBandsFlow = visualizerBandsFlow,
                            modifier = Modifier.size(width = 22.dp, height = 16.dp),
                        )
                    }
                    is IslandEvent.CallEvent -> {
                        LiveCallTimerText(
                            startedAtElapsedMs = event.startedAtElapsedMs,
                            isCallActive = event.callState == CallState.ACTIVE,
                            isScreenInteractive = state.isScreenInteractive,
                            color = if (event.callState == CallState.RINGING) NothingEmerald else NothingWhite,
                        )
                    }
                    is IslandEvent.NavigationEvent -> {
                        Text(
                            text = event.distanceText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingWhite,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    is IslandEvent.TimerEvent -> {
                        LiveTimerDisplayText(
                            event = event,
                            isScreenInteractive = state.isScreenInteractive,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accentColor,
                                fontSize = 10.sp,
                            ),
                            fallbackText = strings.timerExtBadge,
                        )
                    }
                    is IslandEvent.RecordingEvent -> {
                        Text(
                            text = InternalTimerEngine.formatDuration(event.elapsedMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingRed,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    is IslandEvent.BatteryEvent -> {
                        Text(
                            text = "${event.levelPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingEmerald,
                                fontSize = 10.sp,
                            ),
                        )
                    }
                    is IslandEvent.BluetoothEvent -> {
                        Text(
                            text = event.batteryPercent?.let { "$it%" } ?: "BT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingWhite,
                                fontSize = 10.sp,
                            ),
                        )
                    }
                    is IslandEvent.LiveActivityEvent -> {
                        Text(
                            text = event.primaryMetric,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                    is IslandEvent.NotificationEvent -> {
                        if (event.isBurstSuppressed && event.burstCount > 0) {
                            Text(
                                text = "x${event.burstCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = NothingGrayLight,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        } else {
                            DotMatrixLedPulse(
                                color = if (event.isEssential) NothingRed else accentColor,
                                isPulsing = animateMicro || event.isEssential,
                                showHalo = showUltraHalo || event.isEssential,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    else -> {
                        DotMatrixLedPulse(
                            color = accentColor,
                            isPulsing = animateMicro,
                            showHalo = showUltraHalo,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                if (prefs.multiEventMode == MultiEventMode.SHOW_COUNT_BADGE && state.secondaryEventsCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accentColor)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "+${state.secondaryEventsCount}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IdleAutoExpandedContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.isScreenInteractive) {
        if (!state.isScreenInteractive) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
    val strings = LocalAppStrings.current.island
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DotMatrixLedPulse(
            color = accentColor,
            isPulsing = prefs.enableMicroInteractions && state.isScreenInteractive,
            showHalo = prefs.animationProfile == AnimationProfile.ULTRA,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.standbyIdleHeader,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = strings.standbyNoActiveEvents(timeText),
                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "${state.batteryLevel}%",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = DotoFontFamily,
                color = if (state.isCharging) NothingEmerald else accentColor,
            ),
        )
    }
}

@Composable
internal fun IdleQuickControlsContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val context = LocalContext.current
    val shortcuts = remember(prefs.standbyShortcuts) {
        prefs.standbyShortcuts.ifEmpty { StandbyShortcutCatalog.DEFAULT_SHORTCUTS }.take(4)
    }
    val resolvedLabels = remember(shortcuts) {
        resolveShortcutAppLabels(context, shortcuts)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.isScreenInteractive) {
        if (!state.isScreenInteractive) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
    val strings = LocalAppStrings.current.island

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DotMatrixLedPulse(
                    color = accentColor,
                    isPulsing = prefs.enableMicroInteractions && state.isScreenInteractive,
                    showHalo = true,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
                Text(
                    text = "• ${state.batteryLevel}%${if (state.isCharging) " ⚡" else ""}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (state.isCharging) NothingEmerald else NothingGrayLight,
                    ),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

        StandbyAudioProfileBar(
            state = state,
            accentColor = accentColor,
            onSelectRingerProfile = callbacks::onSelectRingerProfile,
            onToggleDnd = callbacks::onToggleDnd,
        )

        StandbyPinnedShortcutsRow(
            shortcuts = shortcuts,
            resolvedLabels = resolvedLabels,
            state = state,
            accentColor = accentColor,
            onExecuteShortcut = callbacks::onExecuteStandbyShortcut,
        )
    }
}
