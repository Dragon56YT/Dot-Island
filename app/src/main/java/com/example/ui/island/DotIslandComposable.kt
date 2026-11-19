package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Watch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.core.system.InternalTimerEngine
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.MultiEventMode
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

interface IslandActionCallbacks {
    fun onTap()
    fun onLongPress()
    fun onCollapse()
    fun onSelectEvent(eventId: String)
    fun onCycleNextEvent()
    fun onCyclePreviousEvent()
    fun onExpandNextStage()
    fun onMuteNotificationApp(packageName: String)
    fun onDismissEvent(eventId: String)
    fun onOpenEventApp(event: IslandEvent)
    fun onMediaPlayPause()
    fun onMediaNext()
    fun onMediaPrevious()
    fun onMediaSeekFraction(fraction: Float)
    fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem)
    fun onClearRecentNotifications()
    fun onToggleFlashlight()
    fun onCallAnswer(event: IslandEvent.CallEvent)
    fun onCallEnd(event: IslandEvent.CallEvent)
    fun onTimerToggle(event: IslandEvent.TimerEvent)
    fun onTimerStop(event: IslandEvent.TimerEvent)
    fun onTimerAddMinute(event: IslandEvent.TimerEvent)
    fun onStartQuickTimer(seconds: Long, label: String)
    fun onToggleRecording()
    fun onStopRecording()
    fun onOpenAppSettings()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DotIslandCapsule(
    state: IslandState,
    prefs: IslandPreferences,
    callbacks: IslandActionCallbacks,
    modifier: Modifier = Modifier,
    showCameraCutoutHole: Boolean = true,
    nativeBlurActive: Boolean = false,
    maxAvailableWidthDp: Float = 420f,
    maxAvailableHeightDp: Float = 420f,
) {
    val haptic = LocalHapticFeedback.current
    val accentColor = remember(prefs.accentColorId) { IslandAccentPreset.fromId(prefs.accentColorId).color }
    val primaryEvent = state.primaryEvent
    val clampedMaxW = (maxAvailableWidthDp - 8f).coerceAtLeast(180f)
    val clampedMaxH = (maxAvailableHeightDp - 8f).coerceAtLeast(120f)

    val targetWidth: Dp
    val targetHeight: Dp
    val targetRadius: Dp

    when (state.stage) {
        IslandStage.COMPACT -> {
            val hasEvent = primaryEvent != null
            val rawW = if (hasEvent) (prefs.compactWidthDp + 48f).coerceAtLeast(172f) else prefs.compactWidthDp
            targetWidth = rawW.coerceAtMost(clampedMaxW).dp
            targetHeight = prefs.compactHeightDp.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.compactHeightDp / 2f).dp
        }
        IslandStage.AUTO_EXPANDED -> {
            targetWidth = 324f.coerceAtMost(clampedMaxW).dp
            targetHeight = 72f.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 4f).coerceIn(18f, 36f).dp
        }
        IslandStage.INTERACTIVE_EXPANDED -> {
            targetWidth = 358f.coerceAtMost(clampedMaxW).dp
            val rawH = when (primaryEvent) {
                is IslandEvent.MediaEvent -> 208f
                is IslandEvent.CallEvent -> 186f
                is IslandEvent.NavigationEvent -> 184f
                is IslandEvent.NotificationEvent -> 198f
                is IslandEvent.TimerEvent -> 186f
                is IslandEvent.RecordingEvent -> 188f
                is IslandEvent.BatteryEvent -> 174f
                else -> 168f
            }
            targetHeight = rawH.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 6f).coerceIn(22f, 36f).dp
        }
        IslandStage.FULL_PANEL -> {
            targetWidth = 374f.coerceAtMost(clampedMaxW).dp
            targetHeight = 352f.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 8f).coerceIn(24f, 36f).dp
        }
    }

    val dpSpec = remember(prefs.animationProfile, prefs.animationSpeed, prefs.animationIntensity) {
        DotIslandMotion.dpSpring(prefs)
    }
    val floatSpec = remember(prefs.animationProfile, prefs.animationSpeed) {
        DotIslandMotion.floatSpring(prefs)
    }
    val contentSpec = remember(prefs.animationProfile, prefs.animationSpeed) {
        DotIslandMotion.contentTween(prefs)
    }
    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = dpSpec, label = "width")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = dpSpec, label = "height")
    val animatedRadius by animateDpAsState(targetValue = targetRadius, animationSpec = dpSpec, label = "radius")

    val borderAlpha by animateFloatAsState(
        targetValue = if (state.stage == IslandStage.COMPACT) 0.55f else 0.9f,
        animationSpec = floatSpec,
        label = "border_alpha",
    )
    val glowTint by animateColorAsState(
        targetValue = when (primaryEvent) {
            is IslandEvent.CallEvent -> if (primaryEvent.callState == CallState.RINGING) NothingEmerald else accentColor
            is IslandEvent.BatteryEvent -> NothingEmerald
            is IslandEvent.RecordingEvent -> NothingRed
            else -> accentColor
        },
        label = "glow_tint",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            primaryEvent is IslandEvent.CallEvent && primaryEvent.callState == CallState.RINGING -> NothingEmerald
            primaryEvent is IslandEvent.RecordingEvent && primaryEvent.isRecording -> accentColor
            state.stage != IslandStage.COMPACT -> NothingBorder
            else -> NothingBorder.copy(alpha = borderAlpha)
        },
        label = "border_color",
    )

    val cdText = stringResource(R.string.cd_island_pill)
    val shape = RoundedCornerShape(animatedRadius)

    val useFrostedFallback = state.stage != IslandStage.COMPACT && !nativeBlurActive
    val surfaceAlpha = when {
        state.stage == IslandStage.COMPACT && primaryEvent != null ->
            prefs.transparencyAlpha.coerceIn(0.96f, 1.0f)
        state.stage == IslandStage.COMPACT ->
            prefs.transparencyAlpha.coerceIn(0.92f, 1.0f)
        useFrostedFallback ->
            prefs.transparencyAlpha.coerceIn(0.88f, 0.98f)
        else ->
            prefs.transparencyAlpha.coerceIn(0.65f, 1f)
    }
    val frostedFallbackBrush = remember(useFrostedFallback) {
        if (useFrostedFallback) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.085f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Black.copy(alpha = 0.16f),
                ),
            )
        } else {
            null
        }
    }
    val ultraGlowBrush = remember(glowTint, state.stage, prefs.animationProfile) {
        if (state.stage != IslandStage.COMPACT) {
            val baseAlpha = when {
                prefs.animationProfile == AnimationProfile.ULTRA && state.stage == IslandStage.FULL_PANEL -> 0.16f
                prefs.animationProfile == AnimationProfile.ULTRA -> 0.21f
                else -> 0.10f
            }
            Brush.radialGradient(
                colors = listOf(
                    glowTint.copy(alpha = baseAlpha),
                    Color.Transparent,
                ),
                center = Offset(72f, 28f),
                radius = 440f,
            )
        } else {
            null
        }
    }
    val topSpecularBrush = remember(state.stage) {
        if (state.stage != IslandStage.COMPACT) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = 26f,
            )
        } else {
            null
        }
    }

    Surface(
        modifier = modifier
            .testTag("dot_island_capsule")
            .semantics { contentDescription = cdText }
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(shape)
            .pointerInput(state.stage, state.activeEvents.size) {
                val thresholdPx = 26.dp.toPx()
                var dragSumX = 0f
                var handledHorizontal = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragSumX = 0f
                        handledHorizontal = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (handledHorizontal || state.activeEvents.size <= 1) return@detectHorizontalDragGestures
                        dragSumX += dragAmount
                        if (dragSumX < -thresholdPx) {
                            handledHorizontal = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            callbacks.onCycleNextEvent()
                        } else if (dragSumX > thresholdPx) {
                            handledHorizontal = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            callbacks.onCyclePreviousEvent()
                        }
                    },
                )
            }
            .pointerInput(state.stage) {
                val collapseThresholdPx = 20.dp.toPx()
                val expandThresholdPx = 18.dp.toPx()
                var dragSumY = 0f
                var handledVertical = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragSumY = 0f
                        handledVertical = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (handledVertical) return@detectVerticalDragGestures
                        dragSumY += dragAmount
                        if (dragSumY < -collapseThresholdPx && state.stage != IslandStage.COMPACT) {
                            handledVertical = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            callbacks.onCollapse()
                        } else if (dragSumY > expandThresholdPx && state.stage != IslandStage.FULL_PANEL) {
                            handledVertical = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            callbacks.onExpandNextStage()
                        }
                    },
                )
            }
            .combinedClickable(
                onClick = {
                    if (prefs.enableHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    callbacks.onTap()
                },
                onLongClick = {
                    if (prefs.enableHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    callbacks.onLongPress()
                },
            ),
        shape = shape,
        color = NothingPitchBlack.copy(alpha = surfaceAlpha),
        border = BorderStroke(
            width = if (prefs.animationProfile == AnimationProfile.ULTRA && state.stage != IslandStage.COMPACT) 1.2.dp else 1.dp,
            color = borderColor,
        ),
        shadowElevation = if (state.stage == IslandStage.COMPACT) 4.dp else 14.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (frostedFallbackBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(frostedFallbackBrush),
                )
            }
            if (ultraGlowBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ultraGlowBrush),
                )
            }
            if (topSpecularBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(topSpecularBrush),
                )
            }
            if (prefs.enableDotMatrixEffects && (state.stage == IslandStage.FULL_PANEL || useFrostedFallback)) {
                DotMatrixGridBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    dotColor = Color.White.copy(alpha = if (state.stage == IslandStage.FULL_PANEL) 0.045f else 0.025f),
                    spacingPx = 22f,
                )
            }

            AnimatedContent(
                targetState = state.stage,
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                transitionSpec = {
                    ((fadeIn(contentSpec) + scaleIn(initialScale = 0.93f, animationSpec = contentSpec)) togetherWith
                        (fadeOut(contentSpec) + scaleOut(targetScale = 0.96f, animationSpec = contentSpec)))
                        .using(SizeTransform(clip = true))
                },
                label = "island_stage_content",
            ) { stage ->
                when (stage) {
                    IslandStage.COMPACT -> CompactIslandContent(
                        state = state,
                        prefs = prefs,
                        accentColor = accentColor,
                        showCameraCutoutHole = showCameraCutoutHole,
                    )
                    IslandStage.AUTO_EXPANDED -> AnimatedContent(
                        targetState = primaryEvent,
                        contentKey = { it?.id ?: "idle" },
                        transitionSpec = {
                            (fadeIn(contentSpec) + slideInHorizontally { it / 6 }) togetherWith
                                (fadeOut(contentSpec) + slideOutHorizontally { -it / 6 })
                        },
                        label = "auto_event_morph",
                    ) { ev ->
                        AutoExpandedContent(
                            event = ev,
                            state = state,
                            prefs = prefs,
                            accentColor = accentColor,
                        )
                    }
                    IslandStage.INTERACTIVE_EXPANDED -> AnimatedContent(
                        targetState = primaryEvent,
                        contentKey = { it?.id ?: "idle" },
                        transitionSpec = {
                            (fadeIn(contentSpec) + slideInHorizontally { it / 8 }) togetherWith
                                (fadeOut(contentSpec) + slideOutHorizontally { -it / 8 })
                        },
                        label = "interactive_event_morph",
                    ) { ev ->
                        InteractiveExpandedContent(
                            event = ev,
                            state = state,
                            prefs = prefs,
                            accentColor = accentColor,
                            callbacks = callbacks,
                        )
                    }
                    IslandStage.FULL_PANEL -> FullPanelContent(
                        state = state,
                        prefs = prefs,
                        accentColor = accentColor,
                        callbacks = callbacks,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    showCameraCutoutHole: Boolean,
) {
    val event = state.primaryEvent
    val animateMicro = prefs.enableMicroInteractions && state.isScreenInteractive
    val showUltraHalo = prefs.animationProfile == AnimationProfile.ULTRA && animateMicro

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left micro-slot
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
                    if (event.albumArt != null) {
                        Image(
                            bitmap = event.albumArt.asImageBitmap(),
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
                        isPulsing = true,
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
                        isPulsing = !event.isPaused,
                        showHalo = true,
                        modifier = Modifier.size(15.dp),
                    )
                }
                is IslandEvent.NotificationEvent -> {
                    if (event.appIcon != null) {
                        Image(
                            bitmap = event.appIcon.asImageBitmap(),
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
                    Icon(
                        imageVector = bluetoothIcon(event.deviceKind),
                        contentDescription = null,
                        tint = NothingWhite,
                        modifier = Modifier.size(15.dp),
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

        // Center punch-hole camera integration space for Nothing Phone (3a)
        if (showCameraCutoutHole) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0B0B))
                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), CircleShape),
            )
        }

        // Right micro-slot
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
                        DotMatrixEqualizer(
                            isPlaying = event.isPlaying,
                            accentColor = accentColor,
                            enableAnimation = animateMicro,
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
                            fallbackText = "EXT",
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
                    else -> {
                        DotMatrixLedPulse(
                            color = accentColor,
                            isPulsing = true,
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
                                color = NothingWhite,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoExpandedContent(
    event: IslandEvent?,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
) {
    if (event == null) {
        CompactIslandContent(state, prefs, accentColor, showCameraCutoutHole = true)
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (event) {
            is IslandEvent.MediaEvent -> {
                AlbumArtThumb(event.albumArt, accentColor, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.artist,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DotMatrixEqualizer(
                    isPlaying = event.isPlaying,
                    accentColor = accentColor,
                    enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                    modifier = Modifier.size(width = 28.dp, height = 22.dp),
                )
            }

            is IslandEvent.CallEvent -> {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (event.callState == CallState.RINGING) NothingEmerald.copy(alpha = 0.2f) else accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = if (event.callState == CallState.RINGING) NothingEmerald else accentColor,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.callerName,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingEmerald),
                        maxLines = 1,
                    )
                }
                DotMatrixWaveform(
                    amplitude = 0.7f,
                    isActive = true,
                    accentColor = NothingEmerald,
                    enableAnimation = state.isScreenInteractive,
                    modifier = Modifier.size(width = 36.dp, height = 22.dp),
                )
            }

            is IslandEvent.NavigationEvent -> {
                DotMatrixTurnGlyph(
                    direction = event.turnDirection,
                    accentColor = accentColor,
                    modifier = Modifier.size(36.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.distanceText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = accentColor,
                            ),
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.instruction,
                        style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            is IslandEvent.NotificationEvent -> {
                if (event.appIcon != null) {
                    Image(
                        bitmap = event.appIcon.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.sender,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.message.ifBlank { event.appName },
                        style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DotMatrixLedPulse(
                    color = accentColor,
                    isPulsing = state.isScreenInteractive,
                    showHalo = true,
                    modifier = Modifier.size(14.dp),
                )
            }

            is IslandEvent.TimerEvent -> {
                val progress = if (event.totalMs > 0L) (event.currentMs.toFloat() / event.totalMs) else 0.5f
                DotMatrixCircularRing(
                    progress = progress,
                    accentColor = accentColor,
                    modifier = Modifier.size(40.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.label,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            maxLines = 1,
                        )
                        if (event.isDemo) DemoChip()
                    }
                    LiveTimerDisplayText(
                        event = event,
                        isScreenInteractive = state.isScreenInteractive,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                        fallbackText = "Temporizador activo",
                    )
                }
            }

            is IslandEvent.RecordingEvent -> {
                DotMatrixLedPulse(
                    color = NothingRed,
                    isPulsing = !event.isPaused && state.isScreenInteractive,
                    showHalo = true,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.label,
                            style = MaterialTheme.typography.bodySmall.copy(color = NothingRed),
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = InternalTimerEngine.formatDuration(event.elapsedMs),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                }
                DotMatrixWaveform(
                    amplitude = event.amplitude,
                    isActive = !event.isPaused,
                    accentColor = NothingRed,
                    enableAnimation = state.isScreenInteractive,
                    modifier = Modifier.size(width = 56.dp, height = 26.dp),
                )
            }

            is IslandEvent.BluetoothEvent -> {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(NothingSurfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = bluetoothIcon(event.deviceKind),
                        contentDescription = null,
                        tint = NothingWhite,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.deviceName,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = if (event.isConnected) "Conectado" else "Desconectado",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (event.isConnected) NothingEmerald else NothingGrayLight,
                        ),
                    )
                }
                event.batteryPercent?.let { pct ->
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                }
            }

            is IslandEvent.BatteryEvent -> {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = if (event.isCharging) NothingEmerald else accentColor,
                    modifier = Modifier.size(30.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = when {
                                    event.isFull -> "Batería completa"
                                    event.isFastCharging -> "Carga rápida"
                                    event.isCharging -> "Cargando"
                                    else -> "Desconectado"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                            )
                            if (event.isDemo) DemoChip()
                        }
                        Text(
                            text = "${event.levelPercent}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = NothingEmerald,
                            ),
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
            }

            is IslandEvent.SystemExtraEvent -> {
                Icon(
                    imageVector = systemExtraIcon(event.kind),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveExpandedContent(
    event: IslandEvent?,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    if (event == null) {
        FullPanelContent(state, prefs, accentColor, callbacks)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ExpandedHeaderHandleStrip(
            event = event,
            state = state,
            accentColor = accentColor,
            callbacks = callbacks,
        )
        when (event) {
            is IslandEvent.MediaEvent -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArtThumb(event.albumArt, accentColor, size = 54.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleLarge.copy(color = NothingWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (event.isDemo) DemoChip()
                        }
                        Text(
                            text = event.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DotMatrixEqualizer(
                        isPlaying = event.isPlaying,
                        accentColor = accentColor,
                        enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                        modifier = Modifier.size(width = 28.dp, height = 22.dp),
                    )
                }

                val progress = if (event.durationMs > 0L) {
                    (event.positionMs.toFloat() / event.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DotMatrixProgressBar(
                        progress = progress,
                        accentColor = accentColor,
                        onSeek = callbacks::onMediaSeekFraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = InternalTimerEngine.formatDuration(event.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingGray),
                        )
                        Text(
                            text = InternalTimerEngine.formatDuration(event.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingGray),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IslandRoundControlButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Anterior",
                        onClick = callbacks::onMediaPrevious,
                    )
                    IslandRoundControlButton(
                        icon = if (event.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (event.isPlaying) "Pausar" else "Reproducir",
                        containerColor = accentColor,
                        iconTint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        onClick = callbacks::onMediaPlayPause,
                    )
                    IslandRoundControlButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente",
                        onClick = callbacks::onMediaNext,
                    )
                    IslandRoundControlButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Abrir aplicación",
                        onClick = { callbacks.onOpenEventApp(event) },
                    )
                }
            }

            is IslandEvent.CallEvent -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NothingSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = NothingEmerald)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = event.callerName,
                                style = MaterialTheme.typography.titleLarge.copy(color = NothingWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (event.isDemo) DemoChip()
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = event.appName,
                                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                            )
                            LiveCallTimerText(
                                startedAtElapsedMs = event.startedAtElapsedMs,
                                isCallActive = event.callState == CallState.ACTIVE,
                                isScreenInteractive = state.isScreenInteractive,
                                color = NothingEmerald,
                            )
                        }
                    }
                    DotMatrixWaveform(
                        amplitude = 0.85f,
                        isActive = true,
                        accentColor = NothingEmerald,
                        enableAnimation = state.isScreenInteractive,
                        modifier = Modifier.size(width = 48.dp, height = 26.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (event.callState == CallState.RINGING) {
                        IslandPillActionButton(
                            label = "Responder",
                            icon = Icons.Rounded.Call,
                            backgroundColor = NothingEmerald,
                            contentColor = NothingObsidian,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onCallAnswer(event) },
                        )
                    } else {
                        IslandPillActionButton(
                            label = "Abrir llamada",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = NothingSurfaceElevated,
                            contentColor = NothingWhite,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onOpenEventApp(event) },
                        )
                    }
                    IslandPillActionButton(
                        label = if (event.callState == CallState.RINGING) "Rechazar" else "Finalizar",
                        icon = Icons.Rounded.CallEnd,
                        backgroundColor = NothingRed,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = { callbacks.onCallEnd(event) },
                    )
                }
            }

            is IslandEvent.NavigationEvent -> {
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
                        label = "Abrir mapa",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        backgroundColor = NothingSurfaceElevated,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = { callbacks.onOpenEventApp(event) },
                    )
                    IslandPillActionButton(
                        label = "Contraer",
                        icon = Icons.Rounded.Close,
                        backgroundColor = NothingCharcoal,
                        contentColor = NothingGrayLight,
                        modifier = Modifier.weight(1f),
                        onClick = callbacks::onCollapse,
                    )
                }
            }

            is IslandEvent.NotificationEvent -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { callbacks.onOpenEventApp(event) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (event.appIcon != null) {
                        Image(
                            bitmap = event.appIcon.asImageBitmap(),
                            contentDescription = event.appName,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = event.sender,
                                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (prefs.privacyMaskNotifications) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Modo privacidad",
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            if (event.isDemo) DemoChip()
                        }
                        Text(
                            text = if (event.isLocallySuppressed) "${event.appName.uppercase()} • SOLO ISLA" else event.appName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!event.isDemo) {
                        IslandRoundControlButton(
                            icon = Icons.Rounded.NotificationsOff,
                            contentDescription = "Silenciar notificaciones de ${event.appName}",
                            size = 34.dp,
                            onClick = { callbacks.onMuteNotificationApp(event.packageName) },
                        )
                    }
                }
                Text(
                    text = event.message.ifBlank { "Nueva notificación recibida" },
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite.copy(alpha = 0.9f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (event.actions.size >= 2) {
                        event.actions.take(2).forEach { act ->
                            IslandPillActionButton(
                                label = act.label,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                backgroundColor = NothingSurfaceElevated,
                                contentColor = NothingWhite,
                                modifier = Modifier.weight(1f),
                                onClick = { callbacks.onTriggerNotificationAction(event.id, act) },
                            )
                        }
                    } else if (event.actions.size == 1) {
                        val act = event.actions.first()
                        IslandPillActionButton(
                            label = act.label,
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = NothingSurfaceElevated,
                            contentColor = NothingWhite,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onTriggerNotificationAction(event.id, act) },
                        )
                        IslandPillActionButton(
                            label = "Abrir",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = accentColor,
                            contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            modifier = Modifier.weight(0.85f),
                            onClick = { callbacks.onOpenEventApp(event) },
                        )
                    } else {
                        IslandPillActionButton(
                            label = "Abrir",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = accentColor,
                            contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onOpenEventApp(event) },
                        )
                    }
                    IslandPillActionButton(
                        label = "Descartar",
                        icon = Icons.Rounded.Close,
                        backgroundColor = NothingCharcoal,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(0.9f),
                        onClick = { callbacks.onDismissEvent(event.id) },
                    )
                }
            }

            is IslandEvent.TimerEvent -> {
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
                            )
                            if (event.isDemo) DemoChip()
                        }
                        LiveTimerDisplayText(
                            event = event,
                            isScreenInteractive = state.isScreenInteractive,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = NothingWhite,
                            ),
                            fallbackText = "En curso",
                        )
                    }
                    val progress = if (event.totalMs > 0L) (event.currentMs.toFloat() / event.totalMs) else 0.5f
                    DotMatrixCircularRing(
                        progress = progress,
                        accentColor = accentColor,
                        modifier = Modifier.size(50.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IslandPillActionButton(
                        label = if (event.isRunning) "Pausar" else "Reanudar",
                        icon = if (event.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        backgroundColor = accentColor,
                        contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = { callbacks.onTimerToggle(event) },
                    )
                    if (!event.isExternal && !event.isStopwatch) {
                        IslandPillActionButton(
                            label = "+1m",
                            icon = Icons.Rounded.Add,
                            backgroundColor = NothingSurfaceElevated,
                            contentColor = NothingWhite,
                            modifier = Modifier.weight(0.75f),
                            onClick = { callbacks.onTimerAddMinute(event) },
                        )
                    }
                    IslandPillActionButton(
                        label = "Parar",
                        icon = Icons.Rounded.Stop,
                        backgroundColor = NothingCharcoal,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(0.85f),
                        onClick = { callbacks.onTimerStop(event) },
                    )
                }
            }

            is IslandEvent.RecordingEvent -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (event.isPaused) "GRABACIÓN EN PAUSA" else "GRABANDO AUDIO",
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
                        enableAnimation = state.isScreenInteractive,
                        modifier = Modifier.size(width = 96.dp, height = 38.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IslandPillActionButton(
                        label = if (event.isPaused) "Reanudar" else "Pausar",
                        icon = if (event.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        backgroundColor = NothingSurfaceElevated,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = callbacks::onToggleRecording,
                    )
                    IslandPillActionButton(
                        label = "Guardar",
                        icon = Icons.Rounded.Stop,
                        backgroundColor = NothingRed,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = callbacks::onStopRecording,
                    )
                }
            }

            is IslandEvent.BluetoothEvent -> {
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
                        Text(event.deviceName, style = MaterialTheme.typography.titleLarge, color = NothingWhite)
                        Text(
                            text = if (event.isConnected) "Dispositivo vinculado activo" else "Dispositivo desconectado",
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
                    label = "Cerrar",
                    icon = Icons.Rounded.Close,
                    backgroundColor = NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { callbacks.onDismissEvent(event.id) },
                )
            }

            is IslandEvent.BatteryEvent -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (event.isFastCharging) "CARGA RÁPIDA" else if (event.isCharging) "CARGANDO" else "BATERÍA",
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingEmerald,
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

            is IslandEvent.SystemExtraEvent -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(systemExtraIcon(event.kind), contentDescription = null, tint = accentColor, modifier = Modifier.size(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                        Text(event.subtitle, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                    }
                }
                event.progress?.let { prog ->
                    DotMatrixProgressBar(
                        progress = prog,
                        accentColor = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    )
                }
                IslandPillActionButton(
                    label = "Descartar",
                    icon = Icons.Rounded.Close,
                    backgroundColor = NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { callbacks.onDismissEvent(event.id) },
                )
            }
        }
    }
}

@Composable
private fun FullPanelContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    var showHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DotMatrixLedPulse(
                    color = accentColor,
                    isPulsing = state.isScreenInteractive,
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
                )
                if (state.activeEvents.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Text(
                            text = "${state.activeEvents.size} ACTIVOS",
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
                if (state.recentNotifications.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showHistory = !showHistory },
                        shape = RoundedCornerShape(50),
                        color = if (showHistory) accentColor else NothingSurfaceElevated,
                        border = BorderStroke(1.dp, if (showHistory) accentColor else NothingBorder),
                    ) {
                        Text(
                            text = "AVISOS (${state.recentNotifications.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                color = if (showHistory && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
                IslandRoundControlButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Ajustes",
                    size = 34.dp,
                    onClick = callbacks::onOpenAppSettings,
                )
                IslandRoundControlButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Contraer",
                    size = 34.dp,
                    onClick = callbacks::onCollapse,
                )
            }
        }

        // Concurrent Active Events Switcher
        if (state.activeEvents.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.activeEvents.forEach { ev ->
                    val selected = !showHistory && ev.id == state.primaryEvent?.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                showHistory = false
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

        // Primary Active Event Summary, Solo Isla History, or Standby Telemetry (scroll-safe)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
            color = NothingCharcoal.copy(alpha = 0.88f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            val primary = state.primaryEvent
            if (showHistory && state.recentNotifications.isNotEmpty()) {
                RecentNotificationsHistoryCard(
                    notifications = state.recentNotifications,
                    accentColor = accentColor,
                    callbacks = callbacks,
                    onDone = { showHistory = false },
                )
            } else if (primary != null) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val minCardHeight = maxHeight
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = minCardHeight),
                    ) {
                        InteractiveExpandedContent(
                            event = primary,
                            state = state,
                            prefs = prefs,
                            accentColor = accentColor,
                            callbacks = callbacks,
                        )
                    }
                }
            } else {
                StandbyTelemetryCard(
                    state = state,
                    accentColor = accentColor,
                    onShowHistory = if (state.recentNotifications.isNotEmpty()) { { showHistory = true } } else null,
                )
            }
        }

        // Quick Tools Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IslandPillActionButton(
                label = "5m",
                icon = Icons.Rounded.Timer,
                backgroundColor = NothingSurfaceElevated,
                contentColor = NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onStartQuickTimer(300L, "Timer 5m") },
            )
            IslandPillActionButton(
                label = "Focus",
                icon = Icons.Rounded.Bolt,
                backgroundColor = NothingSurfaceElevated,
                contentColor = NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onStartQuickTimer(1500L, "Pomodoro 25m") },
            )
            IslandPillActionButton(
                label = "Luz",
                icon = if (state.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                backgroundColor = if (state.isTorchOn) accentColor else NothingSurfaceElevated,
                contentColor = if (state.isTorchOn && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = callbacks::onToggleFlashlight,
            )
            IslandPillActionButton(
                label = "Rec",
                icon = Icons.Rounded.Mic,
                backgroundColor = NothingSurfaceElevated,
                contentColor = accentColor,
                modifier = Modifier.weight(1f),
                onClick = callbacks::onToggleRecording,
            )
        }
    }
}

@Composable
private fun ExpandedHeaderHandleStrip(
    event: IslandEvent,
    state: IslandState,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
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
                .width(30.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(NothingBorder),
        )

        if (state.activeEvents.size > 1) {
            val currentIdx = state.activeEvents.indexOfFirst { it.id == event.id }.coerceAtLeast(0) + 1
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Evento anterior",
                    tint = NothingGrayLight,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onCyclePreviousEvent() },
                )
                Text(
                    text = "$currentIdx/${state.activeEvents.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = accentColor,
                    ),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Siguiente evento",
                    tint = NothingGrayLight,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onCycleNextEvent() },
                )
            }
        } else {
            Spacer(modifier = Modifier.width(36.dp))
        }
    }
}

@Composable
private fun StandbyTelemetryCard(
    state: IslandState,
    accentColor: Color,
    onShowHistory: (() -> Unit)? = null,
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
    val dateFormatter = remember { SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("es-ES")) }
    val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
    val dateText = remember(nowMillis) { dateFormatter.format(Date(nowMillis)).uppercase() }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                    fontSize = 40.sp,
                ),
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accentColor,
                ),
            )
            Text(
                text = if (state.isCharging) "Sistema en espera • Cargando" else "Nothing OS • En espera",
                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            )
            if (onShowHistory != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Ver ${state.recentNotifications.size} avisos recientes →",
                    style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onShowHistory)
                        .padding(vertical = 2.dp),
                )
            }
        }
        Box(contentAlignment = Alignment.Center) {
            DotMatrixCircularRing(
                progress = state.batteryLevel / 100f,
                accentColor = if (state.isCharging) NothingEmerald else accentColor,
                modifier = Modifier.size(64.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Cargando",
                        tint = NothingEmerald,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = "${state.batteryLevel}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
            }
        }
    }
}

@Composable
private fun RecentNotificationsHistoryCard(
    notifications: List<IslandEvent.NotificationEvent>,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
    onDone: () -> Unit,
) {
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
                text = "AVISOS RECIENTES (${notifications.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accentColor,
                ),
            )
            Text(
                text = "Limpiar todo",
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
        notifications.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NothingSurfaceElevated.copy(alpha = 0.85f))
                    .clickable { callbacks.onOpenEventApp(item) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.sender} • ${item.appName}",
                        style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.message.ifBlank { "Toca para abrir" },
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Abrir",
                    tint = NothingGrayLight,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun AlbumArtThumb(
    bitmap: android.graphics.Bitmap?,
    accentColor: Color,
    size: Dp,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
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
private fun LiveTimerDisplayText(
    event: IslandEvent.TimerEvent,
    isScreenInteractive: Boolean,
    style: androidx.compose.ui.text.TextStyle,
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
private fun LiveCallTimerText(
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
    Text(
        text = if (isCallActive) InternalTimerEngine.formatDuration(elapsedSec * 1000L) else "ENTRANTE",
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            color = color,
            fontSize = 10.sp,
        ),
    )
}

@Composable
private fun DemoChip() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NothingRed.copy(alpha = 0.22f))
            .border(0.8.dp, NothingRed, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            text = "DEMO",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                color = NothingRed,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun IslandRoundControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    containerColor: Color = NothingSurfaceElevated,
    iconTint: Color = NothingWhite,
    size: Dp = 42.dp,
) {
    Surface(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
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
private fun IslandPillActionButton(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(38.dp)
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

private fun bluetoothIcon(kind: BluetoothDeviceKind): ImageVector = when (kind) {
    BluetoothDeviceKind.EARBUDS, BluetoothDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
    BluetoothDeviceKind.WATCH -> Icons.Rounded.Watch
    else -> Icons.Rounded.Bluetooth
}

private fun systemExtraIcon(kind: SystemExtraKind): ImageVector = when (kind) {
    SystemExtraKind.ALARM -> Icons.Rounded.Alarm
    SystemExtraKind.DOWNLOAD -> Icons.Rounded.Download
    SystemExtraKind.USB -> Icons.Rounded.Usb
    SystemExtraKind.RINGER_MODE -> Icons.Rounded.NotificationsOff
    SystemExtraKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    else -> Icons.Rounded.Bolt
}
