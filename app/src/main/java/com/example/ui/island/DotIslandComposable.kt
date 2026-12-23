package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.graphics.graphicsLayer
import com.example.R
import com.example.core.system.InternalTimerEngine
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.io.File

interface IslandActionCallbacks {
    fun onTap()
    fun onLongPress()
    fun onDoubleTap() = Unit
    fun onHorizontalSwipe(direction: Int) = if (direction < 0) onCycleNextEvent() else onCyclePreviousEvent()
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
    fun onMediaToggleFavorite() = Unit
    fun onToggleRecordingPlayback(file: File) = Unit
    fun onShareRecording(file: File) = Unit
    fun onDeleteRecording(file: File) = Unit
    fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem)
    fun onClearRecentNotifications()
    fun onToggleFlashlight()
    fun onSetTorchStrength(level: Int) = Unit
    fun onToggleTorchSos() = Unit
    fun onCopyClipItem(item: com.example.domain.model.ClipVaultItem) = Unit
    fun onAddQuickClipNote(text: String) = Unit
    fun onDeleteClipItem(clipId: String) = Unit
    fun onClearClipVault() = Unit
    fun onCallAnswer(event: IslandEvent.CallEvent)
    fun onCallEnd(event: IslandEvent.CallEvent)
    fun onTimerToggle(event: IslandEvent.TimerEvent)
    fun onTimerStop(event: IslandEvent.TimerEvent)
    fun onTimerAddMinute(event: IslandEvent.TimerEvent)
    fun onSkipPomodoroPhase() = Unit
    fun onSkipPomodoroPhase(timerId: String) = onSkipPomodoroPhase()
    fun onStartPomodoro() = Unit
    fun onStartQuickTimer(seconds: Long, label: String)
    fun onToggleRecording()
    fun onStopRecording()
    fun onOpenAppSettings()
    fun onSendQuickReply(event: IslandEvent.NotificationEvent, text: String): Boolean = false
    fun onStartVoiceQuickReply(event: IslandEvent.NotificationEvent) = Unit
    fun onCopyOtpCode(event: IslandEvent.NotificationEvent) = Unit
    fun onOpenMediaOutputSwitcher() = Unit
    fun onSelectRingerProfile(mode: Int) = Unit
    fun onToggleDnd() = Unit
    fun onInlineReplyFocusChanged(focused: Boolean) = Unit
    fun onEdgeAdjustVolume(raise: Boolean) = Unit
    fun onEdgeAdjustBrightness(raise: Boolean) = Unit
    fun onExecuteStandbyShortcut(shortcutId: String) = Unit
    fun onFeedbackBlockedAction() = Unit
    fun onPauseCapsule(minutes: Int) = Unit
    fun onResumeCapsule() = Unit
    fun onUndoClearClipVault() = Unit
    fun onRenameTimer(timerId: String, newLabel: String) = Unit
    fun onSnoozeFinishedTimer(timerId: String, extraSeconds: Long = 300L) = Unit
    fun onSilenceFinishedTimer(timerId: String) = Unit
    fun onSearchLyrics(title: String, artist: String) = Unit
    fun onToggleCallMute() = Unit
    fun onToggleCallSpeaker() = Unit
    fun onOpenUrl(url: String) = Unit
    fun onCopyText(text: String, sourceLabel: String = "") = Unit
    fun onSetAutoCollapseHold(reason: String, held: Boolean) = Unit
    fun onToggleExpandedPinned() = Unit
    fun onNotifyUserInteraction() = Unit
    fun onRepeatLastTimer() = Unit
    fun onExecuteFullPanelTool(toolId: String) = Unit
    fun onToggleFullPanelElement(elementKey: String, visible: Boolean) = Unit
    fun onResetFullPanelDefaults() = Unit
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
    maxAvailableHeightDp: Float = 460f,
    recorderSnapshot: RecorderSnapshot = RecorderSnapshot(),
    densityOverride: CapsuleDensity? = null,
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
) {
    val haptic = LocalHapticFeedback.current
    val baseAccentColor = remember(prefs.accentColorId) { IslandAccentPreset.fromId(prefs.accentColorId).color }
    val isAodMinimalActive = state.isDeviceLocked && prefs.enableAodMinimalMode
    val accentColor = if (isAodMinimalActive) NothingWhite else baseAccentColor
    val primaryEvent = state.primaryEvent
    val clampedMaxW = (maxAvailableWidthDp - 8f).coerceAtLeast(180f)
    val clampedMaxH = (maxAvailableHeightDp - 8f).coerceAtLeast(120f)
    val effectiveDensity = densityOverride ?: prefs.capsuleDensity

    var mediaExpandMode by remember(primaryEvent?.id) { mutableIntStateOf(0) }
    var isRenamingTimer by remember(primaryEvent?.id) { mutableIntStateOf(0) }
    val isRenamingBool = isRenamingTimer != 0

    val holdInteractiveSubpanel = (state.stage == IslandStage.INTERACTIVE_EXPANDED || state.stage == IslandStage.FULL_PANEL) &&
        (mediaExpandMode != 0 || isRenamingBool)
    DisposableEffect(holdInteractiveSubpanel, callbacks) {
        callbacks.onSetAutoCollapseHold("interactive_subpanel", holdInteractiveSubpanel)
        onDispose {
            callbacks.onSetAutoCollapseHold("interactive_subpanel", false)
        }
    }

    val targetWidth: Dp
    val targetHeight: Dp
    val targetRadius: Dp

    when (state.stage) {
        IslandStage.COMPACT -> {
            val hasEvent = primaryEvent != null
            val hasSplitDual = prefs.enableSplitPill && primaryEvent != null && state.secondaryEvent != null
            val baseCompactW = (prefs.compactWidthDp * effectiveDensity.scaleFactor).coerceIn(96f, 220f)
            val baseCompactH = (prefs.compactHeightDp * effectiveDensity.scaleFactor).coerceIn(28f, 48f)
            val rawW = when {
                hasSplitDual -> (baseCompactW + 82f).coerceAtLeast(198f)
                hasEvent -> (baseCompactW + 48f).coerceAtLeast(156f)
                else -> baseCompactW
            }
            targetWidth = rawW.coerceAtMost(clampedMaxW).dp
            targetHeight = baseCompactH.coerceAtMost(clampedMaxH).dp
            targetRadius = (baseCompactH / 2f).dp
        }
        IslandStage.AUTO_EXPANDED -> {
            targetWidth = 324f.coerceAtMost(clampedMaxW).dp
            targetHeight = 72f.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 4f).coerceIn(18f, 36f).dp
        }
        IslandStage.INTERACTIVE_EXPANDED -> {
            targetWidth = 358f.coerceAtMost(clampedMaxW).dp
            val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
            val hasQuickReplyRow = primaryEvent is IslandEvent.NotificationEvent &&
                !redactLockscreen &&
                prefs.enableQuickReplies &&
                (primaryEvent.replyAction != null || primaryEvent.isMessaging || primaryEvent.isDemo)
            val hasOtpRow = primaryEvent is IslandEvent.NotificationEvent &&
                !redactLockscreen &&
                prefs.enableOtpDetector &&
                primaryEvent.detectedOtpCode != null
            val hasAudioOutputChip = primaryEvent is IslandEvent.MediaEvent &&
                prefs.showBluetoothAudioBattery &&
                primaryEvent.outputDeviceName != null
            val hasMediaQueueBadge = primaryEvent is IslandEvent.MediaEvent &&
                (primaryEvent.queueCount > 0 || !primaryEvent.queueTitle.isNullOrBlank())
            val hasMediaLyrics = primaryEvent is IslandEvent.MediaEvent &&
                (!primaryEvent.lyricsLine.isNullOrBlank() || primaryEvent.lyricsLines.isNotEmpty())
            val hasMediaToolsRow = primaryEvent is IslandEvent.MediaEvent && (
                hasAudioOutputChip ||
                    hasMediaQueueBadge ||
                    !primaryEvent.fullLyricsText.isNullOrBlank() ||
                    primaryEvent.lyricsLines.isNotEmpty() ||
                    state.mediaHistory.isNotEmpty() ||
                    primaryEvent.title.isNotBlank()
                )
            val hasMultiTimers = primaryEvent is IslandEvent.TimerEvent &&
                state.activeEvents.count { it is IslandEvent.TimerEvent } > 1
            val rawH = when (primaryEvent) {
                is IslandEvent.MediaEvent -> {
                    var h = 232f
                    if (hasMediaLyrics) h += if (primaryEvent.lyricsLines.size > 1) 42f else 22f
                    if (hasMediaToolsRow) h += 32f
                    if (mediaExpandMode != 0) h += 96f
                    h
                }
                is IslandEvent.CallEvent -> if (primaryEvent.callState == CallState.ACTIVE) 226f else 186f
                is IslandEvent.NavigationEvent -> 184f
                is IslandEvent.NotificationEvent -> when {
                    hasQuickReplyRow && hasOtpRow -> 288f
                    hasQuickReplyRow -> 256f
                    hasOtpRow -> 236f
                    else -> 204f
                }
                is IslandEvent.TimerEvent -> {
                    var h = 198f
                    if (hasMultiTimers) h += 32f
                    if (isRenamingBool) h += 52f
                    h
                }
                is IslandEvent.RecordingEvent -> 188f
                is IslandEvent.BatteryEvent -> 178f
                is IslandEvent.LiveActivityEvent -> when {
                    primaryEvent.kind == LiveActivityKind.SPORTS && primaryEvent.teamAName.isNotBlank() && primaryEvent.teamBName.isNotBlank() -> 306f
                    else -> 260f
                }
                is IslandEvent.SystemExtraEvent -> when (primaryEvent.kind) {
                    SystemExtraKind.FLASHLIGHT -> 226f
                    SystemExtraKind.SHELF -> 226f
                    SystemExtraKind.DOWNLOAD -> 206f
                    else -> 184f
                }
                else -> 184f
            }
            targetHeight = rawH.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 6f).coerceIn(22f, 36f).dp
        }
        IslandStage.FULL_PANEL -> {
            targetWidth = 374f.coerceAtMost(clampedMaxW).dp
            targetHeight = 452f.coerceAtMost(clampedMaxH).dp
            targetRadius = (prefs.cornerRadiusDp + 8f).coerceIn(24f, 36f).dp
        }
    }

    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val dpSpec = remember(prefs.animationProfile, prefs.animationSpeed, prefs.animationIntensity, reducedMotion) {
        DotIslandMotion.dpSpring(prefs, reducedMotion)
    }
    val floatSpec = remember(prefs.animationProfile, prefs.animationSpeed, reducedMotion) {
        DotIslandMotion.floatSpring(prefs, reducedMotion)
    }
    val contentSpec = remember(prefs.animationProfile, prefs.animationSpeed, reducedMotion) {
        DotIslandMotion.contentTween(prefs, reducedMotion)
    }
    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = dpSpec, label = "width")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = dpSpec, label = "height")
    val animatedRadius by animateDpAsState(targetValue = targetRadius, animationSpec = dpSpec, label = "radius")

    val shakeOffsetX = remember { Animatable(0f) }
    LaunchedEffect(state.feedbackShakeNonce, reducedMotion) {
        if (state.feedbackShakeNonce > 0 && prefs.enableBounceFeedback) {
            if (prefs.enableHaptics) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (!reducedMotion) {
                listOf(-14f, 14f, -10f, 8f, -4f, 0f).forEach { target ->
                    shakeOffsetX.animateTo(target, animationSpec = tween(durationMillis = 36))
                }
            }
        }
    }

    val isCapsuleVisible = state.isScreenInteractive && !(prefs.hideOnLockscreen && state.isDeviceLocked)
    val sleepAlpha by animateFloatAsState(
        targetValue = if (isCapsuleVisible) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = if (isCapsuleVisible) 200 else 160,
                easing = FastOutSlowInEasing,
            )
        },
        label = "sleep_alpha",
    )
    val sleepScale by animateFloatAsState(
        targetValue = if (isCapsuleVisible) 1f else 0.86f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = if (isCapsuleVisible) 210 else 160,
                easing = FastOutSlowInEasing,
            )
        },
        label = "sleep_scale",
    )

    val dynamicMediaAccent = remember(primaryEvent, prefs.enableAlbumArtTinting, accentColor) {
        if (primaryEvent is IslandEvent.MediaEvent &&
            prefs.enableAlbumArtTinting &&
            primaryEvent.albumAccentArgb != null
        ) {
            Color(primaryEvent.albumAccentArgb)
        } else {
            accentColor
        }
    }

    val glyphPulsingNow = state.isGlyphSyncPulsing && prefs.enableGlyphSync
    val essentialGlowNow = state.hasEssentialNotification
    val borderAlpha by animateFloatAsState(
        targetValue = if (glyphPulsingNow || essentialGlowNow) 1f else if (state.stage == IslandStage.COMPACT) 0.55f else 0.9f,
        animationSpec = floatSpec,
        label = "border_alpha",
    )
    val glowTint by animateColorAsState(
        targetValue = when (primaryEvent) {
            is IslandEvent.CallEvent -> if (primaryEvent.callState == CallState.RINGING) NothingEmerald else accentColor
            is IslandEvent.MediaEvent -> dynamicMediaAccent
            is IslandEvent.BatteryEvent -> NothingEmerald
            is IslandEvent.RecordingEvent -> NothingRed
            is IslandEvent.LiveActivityEvent -> if (primaryEvent.kind == LiveActivityKind.SPORTS) NothingEmerald else accentColor
            is IslandEvent.NotificationEvent -> if (primaryEvent.isEssential) NothingRed else accentColor
            else -> if (essentialGlowNow) NothingRed else accentColor
        },
        animationSpec = if (reducedMotion) snap() else tween(200),
        label = "glow_tint",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            glyphPulsingNow -> NothingWhite.copy(alpha = 0.95f)
            essentialGlowNow -> accentColor.copy(alpha = 0.88f)
            primaryEvent is IslandEvent.CallEvent && primaryEvent.callState == CallState.RINGING -> NothingEmerald
            primaryEvent is IslandEvent.RecordingEvent && primaryEvent.isRecording -> accentColor
            primaryEvent is IslandEvent.MediaEvent && prefs.enableAlbumArtTinting && primaryEvent.albumAccentArgb != null && state.stage != IslandStage.COMPACT ->
                dynamicMediaAccent.copy(alpha = 0.65f)
            state.stage != IslandStage.COMPACT -> NothingBorder
            else -> NothingBorder.copy(alpha = borderAlpha)
        },
        animationSpec = if (reducedMotion) snap() else tween(200),
        label = "border_color",
    )

    val cdText = stringResource(R.string.cd_island_pill)
    val safeWidth = animatedWidth.coerceAtLeast(48.dp)
    val safeHeight = animatedHeight.coerceAtLeast(24.dp)
    val safeRadius = animatedRadius.coerceIn(6.dp, (safeHeight / 2f).coerceAtLeast(6.dp))
    val shape = RoundedCornerShape(safeRadius)

    val useFrostedFallback = !isAodMinimalActive && state.stage != IslandStage.COMPACT && !nativeBlurActive
    val surfaceAlpha = when {
        isAodMinimalActive -> 1.0f
        prefs.enableOutdoorHighContrast -> if (state.stage == IslandStage.COMPACT) 1.0f else 0.98f
        state.stage == IslandStage.COMPACT && primaryEvent != null ->
            prefs.transparencyAlpha.coerceIn(0.96f, 1.0f)
        state.stage == IslandStage.COMPACT ->
            prefs.transparencyAlpha.coerceIn(0.92f, 1.0f)
        useFrostedFallback ->
            prefs.transparencyAlpha.coerceIn(0.88f, 0.98f)
        else ->
            prefs.transparencyAlpha.coerceIn(0.65f, 1f)
    }
    var burnInStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(isAodMinimalActive, prefs.enableAodBurnInShift, state.isScreenInteractive) {
        if (!isAodMinimalActive || !prefs.enableAodBurnInShift || !state.isScreenInteractive) {
            burnInStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(45_000L)
            burnInStep = (burnInStep + 1) % 4
        }
    }
    val burnInOffsetX = if (isAodMinimalActive && prefs.enableAodBurnInShift) {
        when (burnInStep) {
            1 -> 2f
            2 -> -2f
            3 -> -1f
            else -> 0f
        }
    } else 0f
    val burnInOffsetY = if (isAodMinimalActive && prefs.enableAodBurnInShift) {
        when (burnInStep) {
            1, 2 -> 1f
            3 -> -1f
            else -> 0f
        }
    } else 0f

    val frostedFallbackBrush = remember(useFrostedFallback, isAodMinimalActive) {
        if (useFrostedFallback && !isAodMinimalActive) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.085f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Black.copy(alpha = 0.16f),
                ),
            )
        } else null
    }
    val ultraGlowBrush = remember(glowTint, state.stage, prefs.animationProfile, isAodMinimalActive) {
        if (state.stage != IslandStage.COMPACT && !isAodMinimalActive) {
            val baseAlpha = when {
                prefs.animationProfile == AnimationProfile.ULTRA && state.stage == IslandStage.FULL_PANEL -> 0.16f
                prefs.animationProfile == AnimationProfile.ULTRA -> 0.21f
                else -> 0.10f
            }
            Brush.radialGradient(
                colors = listOf(glowTint.copy(alpha = baseAlpha), Color.Transparent),
                center = Offset(72f, 28f),
                radius = 440f,
            )
        } else null
    }
    val topSpecularBrush = remember(state.stage, isAodMinimalActive) {
        if (state.stage != IslandStage.COMPACT && !isAodMinimalActive) {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                startY = 0f,
                endY = 26f,
            )
        } else null
    }

    val capsuleSurfaceColor = if (isAodMinimalActive) Color.Black else NothingPitchBlack.copy(alpha = surfaceAlpha)
    val capsuleBorderColor = when {
        isAodMinimalActive -> NothingWhite.copy(alpha = if (state.stage == IslandStage.COMPACT) 0.52f else 0.78f)
        prefs.enableOutdoorHighContrast ->
            if (glyphPulsingNow || essentialGlowNow) borderColor else NothingWhite.copy(alpha = 0.85f)
        else -> borderColor
    }

    Surface(
        modifier = modifier
            .testTag("dot_island_capsule")
            .semantics { contentDescription = cdText }
            .graphicsLayer {
                alpha = sleepAlpha
                scaleX = sleepScale
                scaleY = sleepScale
                translationX = shakeOffsetX.value + burnInOffsetX
                translationY = burnInOffsetY
            }
            .width(safeWidth)
            .height(safeHeight)
            .clip(shape)
            .pointerInput(state.stage, state.activeEvents.size, prefs.compactHorizontalSwipeAction, primaryEvent?.id) {
                val thresholdPx = 26.dp.toPx()
                var dragSumX = 0f
                var handledHorizontal = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragSumX = 0f
                        handledHorizontal = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (handledHorizontal) return@detectHorizontalDragGestures
                        val canSwipeCompact = state.stage == IslandStage.COMPACT &&
                            prefs.compactHorizontalSwipeAction != CompactSwipeAction.OFF &&
                            (
                                state.activeEvents.size > 1 ||
                                    (primaryEvent is IslandEvent.MediaEvent &&
                                        prefs.compactHorizontalSwipeAction != CompactSwipeAction.CYCLE_EVENTS_ONLY) ||
                                    prefs.compactHorizontalSwipeAction == CompactSwipeAction.MEDIA_TRACK_ONLY
                                )
                        val canSwipeExpanded = state.stage != IslandStage.COMPACT && state.activeEvents.size > 1
                        if (!canSwipeCompact && !canSwipeExpanded) return@detectHorizontalDragGestures

                        dragSumX += dragAmount
                        if (dragSumX < -thresholdPx) {
                            handledHorizontal = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (state.stage == IslandStage.COMPACT) callbacks.onHorizontalSwipe(-1)
                            else callbacks.onCycleNextEvent()
                        } else if (dragSumX > thresholdPx) {
                            handledHorizontal = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (state.stage == IslandStage.COMPACT) callbacks.onHorizontalSwipe(1)
                            else callbacks.onCyclePreviousEvent()
                        }
                    },
                )
            }
            .pointerInput(state.stage, prefs.edgeSwipeControl) {
                val collapseThresholdPx = 20.dp.toPx()
                val expandThresholdPx = 18.dp.toPx()
                val edgeStepPx = 18.dp.toPx()
                val minWidthForEdgesPx = 120.dp.toPx()
                var dragSumY = 0f
                var edgeStepAccumulator = 0f
                var handledVertical = false
                var activeEdgeSide = 0
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        dragSumY = 0f
                        edgeStepAccumulator = 0f
                        handledVertical = false
                        activeEdgeSide = if (
                            prefs.edgeSwipeControl != EdgeSwipeControlMode.OFF &&
                            size.width >= minWidthForEdgesPx
                        ) {
                            when {
                                startOffset.x < size.width * 0.18f -> -1
                                startOffset.x > size.width * 0.82f -> 1
                                else -> 0
                            }
                        } else 0
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (activeEdgeSide != 0) {
                            edgeStepAccumulator += dragAmount
                            while (edgeStepAccumulator <= -edgeStepPx) {
                                edgeStepAccumulator += edgeStepPx
                                if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (activeEdgeSide == 1 && prefs.edgeSwipeControl == EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT) {
                                    callbacks.onEdgeAdjustBrightness(raise = true)
                                } else {
                                    callbacks.onEdgeAdjustVolume(raise = true)
                                }
                            }
                            while (edgeStepAccumulator >= edgeStepPx) {
                                edgeStepAccumulator -= edgeStepPx
                                if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (activeEdgeSide == 1 && prefs.edgeSwipeControl == EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT) {
                                    callbacks.onEdgeAdjustBrightness(raise = false)
                                } else {
                                    callbacks.onEdgeAdjustVolume(raise = false)
                                }
                            }
                            return@detectVerticalDragGestures
                        }
                        if (handledVertical) return@detectVerticalDragGestures
                        dragSumY += dragAmount
                        if (dragSumY < -collapseThresholdPx && state.stage != IslandStage.COMPACT) {
                            handledVertical = true
                            if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            callbacks.onCollapse()
                        } else if (dragSumY > expandThresholdPx && state.stage != IslandStage.FULL_PANEL) {
                            handledVertical = true
                            if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            callbacks.onExpandNextStage()
                        }
                    },
                )
            }
            .combinedClickable(
                onClick = {
                    if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    callbacks.onTap()
                },
                onDoubleClick = if (state.stage == IslandStage.COMPACT && prefs.compactDoubleTapAction != CompactDoubleTapAction.OFF) {
                    {
                        if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        callbacks.onDoubleTap()
                    }
                } else null,
                onLongClick = {
                    if (prefs.enableHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    callbacks.onLongPress()
                },
            ),
        shape = shape,
        color = capsuleSurfaceColor,
        border = BorderStroke(
            width = when {
                isAodMinimalActive -> 1.dp
                glyphPulsingNow -> 2.dp
                prefs.enableOutdoorHighContrast -> 1.5.dp
                prefs.animationProfile == AnimationProfile.ULTRA && state.stage != IslandStage.COMPACT -> 1.2.dp
                else -> 1.dp
            },
            color = capsuleBorderColor,
        ),
        shadowElevation = if (isAodMinimalActive) 0.dp else if (state.stage == IslandStage.COMPACT) 4.dp else 14.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (frostedFallbackBrush != null) Box(modifier = Modifier.fillMaxSize().background(frostedFallbackBrush))
            if (ultraGlowBrush != null) Box(modifier = Modifier.fillMaxSize().background(ultraGlowBrush))
            if (topSpecularBrush != null) Box(modifier = Modifier.fillMaxSize().background(topSpecularBrush))
            if (prefs.enableDotMatrixEffects && !isAodMinimalActive && (state.stage == IslandStage.FULL_PANEL || useFrostedFallback)) {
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
                        visualizerBandsFlow = visualizerBandsFlow,
                        forceFullVisualizer = forceFullVisualizer,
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
                            callbacks = callbacks,
                            forceFullVisualizer = forceFullVisualizer,
                            visualizerBandsFlow = visualizerBandsFlow,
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
                            forceFullVisualizer = forceFullVisualizer,
                            visualizerBandsFlow = visualizerBandsFlow,
                            mediaExpandMode = mediaExpandMode,
                            onChangeMediaExpandMode = { mediaExpandMode = it },
                            isRenamingTimer = isRenamingBool,
                            onChangeRenamingTimer = { renaming -> isRenamingTimer = if (renaming) 1 else 0 },
                            allowInternalScroll = true,
                        )
                    }
                    IslandStage.FULL_PANEL -> FullPanelContent(
                        state = state,
                        prefs = prefs,
                        accentColor = accentColor,
                        callbacks = callbacks,
                        recorderSnapshot = recorderSnapshot,
                        forceFullVisualizer = forceFullVisualizer,
                        visualizerBandsFlow = visualizerBandsFlow,
                        mediaExpandMode = mediaExpandMode,
                        onChangeMediaExpandMode = { mediaExpandMode = it },
                        isRenamingTimer = isRenamingBool,
                        onChangeRenamingTimer = { renaming -> isRenamingTimer = if (renaming) 1 else 0 },
                    )
                }
            }

            CapsulePerimeterPulseHalo(
                enabled = !isAodMinimalActive && (
                    (prefs.enableEdgeVipGlow && (essentialGlowNow || (primaryEvent is IslandEvent.MediaEvent && primaryEvent.isPlaying))) ||
                        (prefs.visualizerStyle == VisualizerStyle.CAPSULE_PULSE_GLOW && primaryEvent is IslandEvent.MediaEvent && primaryEvent.isPlaying)
                    ),
                glowColor = glowTint,
                shape = shape,
                visualizerBandsFlow = visualizerBandsFlow,
                fallbackBands = state.audioVisualizerBands,
                isPlaying = primaryEvent is IslandEvent.MediaEvent && primaryEvent.isPlaying,
                hasVipOrGlyph = essentialGlowNow || glyphPulsingNow,
                modifier = Modifier.fillMaxSize(),
            )

            AnimatedVisibility(
                visible = state.adjustmentHud != null,
                enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(130)),
                exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                state.adjustmentHud?.let { hud ->
                    AdjustmentHudOverlayPill(hud = hud, accentColor = accentColor)
                }
            }
        }
    }
}

@Composable
internal fun AutoExpandedContent(
    event: IslandEvent?,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks? = null,
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
) {
    if (event == null) {
        IdleAutoExpandedContent(state = state, prefs = prefs, accentColor = accentColor)
        return
    }
    val strings = LocalAppStrings.current.island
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
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.lyricsLine?.takeIf { it.isNotBlank() }?.let { "♪ $it" } ?: event.artist,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (!event.lyricsLine.isNullOrBlank()) accentColor else NothingGrayLight,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
                    )
                }
                IslandRoundControlButton(
                    icon = if (event.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (event.isPlaying) strings.pauseCd else strings.playCd,
                    containerColor = accentColor.copy(alpha = 0.22f),
                    iconTint = accentColor,
                    size = 36.dp,
                    modifier = Modifier.testTag("auto_expanded_media_play_pause"),
                    onClick = {
                        callbacks?.onMediaPlayPause()
                        callbacks?.onNotifyUserInteraction()
                    },
                )
                CapsuleAudioVisualizer(
                    isPlaying = event.isPlaying,
                    accentColor = accentColor,
                    style = prefs.visualizerStyle,
                    enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                    useRealAudio = prefs.enableRealAudioVisualizer || forceFullVisualizer,
                    fallbackBands = state.audioVisualizerBands,
                    visualizerBandsFlow = visualizerBandsFlow,
                    modifier = Modifier.size(width = 24.dp, height = 22.dp),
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
                            modifier = Modifier.weight(1f, fill = false),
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
                    enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                    modifier = Modifier.size(width = 36.dp, height = 22.dp),
                )
            }
            is IslandEvent.NavigationEvent -> {
                DotMatrixTurnGlyph(direction = event.turnDirection, accentColor = accentColor, modifier = Modifier.size(36.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = event.distanceText,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = DotoFontFamily, color = accentColor),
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
                val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
                val showGroupBadge = !redactLockscreen && prefs.enableSmartNotifGrouping && event.groupedCount > 1
                val otpCode = if (!redactLockscreen && prefs.enableOtpDetector) event.detectedOtpCode else null
                val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
                if (iconBmp != null) {
                    Image(
                        bitmap = iconBmp.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(NothingSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (redactLockscreen) event.appName else event.sender,
                            style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (event.isEssential) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingRed.copy(alpha = 0.24f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                    .testTag("notif_vip_badge"),
                            ) {
                                Text(
                                    text = "VIP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 8.sp,
                                        color = NothingRed,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                        if (event.isBurstSuppressed && event.burstCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NothingSurfaceElevated)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                    .testTag("notif_burst_badge"),
                            ) {
                                Text(
                                    text = strings.burstShortBadge(event.burstCount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 8.sp,
                                        color = NothingGrayLight,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        } else if (showGroupBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "+${event.groupedCount - 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 8.sp,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                        if (redactLockscreen) {
                            Icon(Icons.Rounded.Lock, contentDescription = strings.notifProtectedHint, tint = accentColor, modifier = Modifier.size(13.dp))
                        }
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = if (redactLockscreen) strings.notifProtectedSub else event.message.ifBlank { event.appName },
                        style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (otpCode != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { callbacks?.onCopyOtpCode(event) }
                            .testTag("otp_copy_button"),
                        shape = RoundedCornerShape(50),
                        color = accentColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.notifCopyOtp(otpCode),
                                tint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = strings.copyShortOtp(otpCode),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                } else {
                    DotMatrixLedPulse(
                        color = accentColor,
                        isPulsing = prefs.enableMicroInteractions && state.isScreenInteractive,
                        showHalo = true,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            is IslandEvent.TimerEvent -> {
                val progress = if (event.totalMs > 0L) (event.currentMs.toFloat() / event.totalMs) else 0.5f
                DotMatrixCircularRing(progress = progress, accentColor = accentColor, modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = event.label, style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight), maxLines = 1)
                        if (event.isDemo) DemoChip()
                    }
                    LiveTimerDisplayText(
                        event = event,
                        isScreenInteractive = state.isScreenInteractive,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoFontFamily, color = NothingWhite),
                        fallbackText = strings.timerFallbackLabel,
                    )
                }
            }
            is IslandEvent.RecordingEvent -> {
                DotMatrixLedPulse(
                    color = NothingRed,
                    isPulsing = !event.isPaused && prefs.enableMicroInteractions && state.isScreenInteractive,
                    showHalo = true,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = event.label, style = MaterialTheme.typography.bodySmall.copy(color = NothingRed))
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = InternalTimerEngine.formatDuration(event.elapsedMs),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DotoFontFamily, color = NothingWhite),
                    )
                }
                DotMatrixWaveform(
                    amplitude = event.amplitude,
                    isActive = !event.isPaused,
                    accentColor = NothingRed,
                    enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                    modifier = Modifier.size(width = 56.dp, height = 26.dp),
                )
            }
            is IslandEvent.BluetoothEvent -> {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(NothingSurfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = bluetoothIcon(event.deviceKind), contentDescription = null, tint = NothingWhite)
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
                        text = if (event.isConnected) strings.btConnected else strings.btDisconnected,
                        style = MaterialTheme.typography.bodySmall.copy(color = if (event.isConnected) NothingEmerald else NothingGrayLight),
                    )
                }
                event.batteryPercent?.let { pct ->
                    Text(text = "$pct%", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DotoFontFamily, color = NothingWhite))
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
                                    event.reachedTargetPercent != null -> strings.batteryTargetReached(event.reachedTargetPercent)
                                    event.isFastCharging -> strings.batteryFast
                                    event.isCharging -> strings.batteryCharging
                                    else -> strings.batteryDischarging
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                            )
                            if (event.isDemo) DemoChip()
                        }
                        Text(text = "${event.levelPercent}%", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DotoFontFamily, color = NothingEmerald))
                    }
                    DotMatrixProgressBar(progress = event.levelPercent / 100f, accentColor = NothingEmerald, modifier = Modifier.fillMaxWidth().height(10.dp))
                }
            }
            is IslandEvent.LiveActivityEvent -> LiveActivityAutoExpandedRow(event = event, state = state, accentColor = accentColor)
            is IslandEvent.SystemExtraEvent -> {
                Icon(imageVector = systemExtraIcon(event.kind), contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = event.title, style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (event.isDemo) DemoChip()
                    }
                    Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight), maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun InteractiveExpandedContent(
    event: IslandEvent?,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    mediaExpandMode: Int = 0,
    onChangeMediaExpandMode: (Int) -> Unit = {},
    isRenamingTimer: Boolean = false,
    onChangeRenamingTimer: (Boolean) -> Unit = {},
    allowInternalScroll: Boolean = false,
) {
    if (event == null) {
        IdleQuickControlsContent(state = state, prefs = prefs, accentColor = accentColor, callbacks = callbacks)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (allowInternalScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpandedHeaderHandleStrip(event = event, state = state, accentColor = accentColor, callbacks = callbacks)
        when (event) {
            is IslandEvent.MediaEvent -> ExpandedMediaCard(
                event = event,
                state = state,
                prefs = prefs,
                accentColor = accentColor,
                callbacks = callbacks,
                forceFullVisualizer = forceFullVisualizer,
                visualizerBandsFlow = visualizerBandsFlow,
                mediaExpandMode = mediaExpandMode,
                onChangeMediaExpandMode = onChangeMediaExpandMode,
            )
            is IslandEvent.CallEvent -> ExpandedCallCard(
                event = event,
                state = state,
                prefs = prefs,
                accentColor = accentColor,
                callbacks = callbacks,
            )
            is IslandEvent.NavigationEvent -> ExpandedNavigationCard(
                event = event,
                accentColor = accentColor,
                callbacks = callbacks,
            )
            is IslandEvent.NotificationEvent -> ExpandedNotificationCard(
                event = event,
                state = state,
                prefs = prefs,
                accentColor = accentColor,
                callbacks = callbacks,
            )
            is IslandEvent.TimerEvent -> ExpandedTimerCard(
                event = event,
                state = state,
                accentColor = accentColor,
                callbacks = callbacks,
                isRenamingTimer = isRenamingTimer,
                onChangeRenamingTimer = onChangeRenamingTimer,
            )
            is IslandEvent.RecordingEvent -> ExpandedRecordingCard(
                event = event,
                state = state,
                prefs = prefs,
                callbacks = callbacks,
            )
            is IslandEvent.BluetoothEvent -> ExpandedBluetoothCard(
                event = event,
                callbacks = callbacks,
            )
            is IslandEvent.BatteryEvent -> ExpandedBatteryCard(
                event = event,
                accentColor = accentColor,
            )
            is IslandEvent.LiveActivityEvent -> LiveActivityInteractiveCard(
                event = event,
                accentColor = accentColor,
                callbacks = callbacks,
            )
            is IslandEvent.SystemExtraEvent -> ExpandedSystemExtraCard(
                event = event,
                state = state,
                accentColor = accentColor,
                callbacks = callbacks,
            )
        }
    }
}
