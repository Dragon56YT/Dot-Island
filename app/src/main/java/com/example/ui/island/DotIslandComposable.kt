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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.core.system.InternalTimerEngine
import com.example.core.system.LyricsParser
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.VisualizerStyle
import com.example.domain.model.AdjustmentHudKind
import com.example.domain.model.AdjustmentHudState
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.CallState
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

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
    var isRenamingTimer by remember(primaryEvent?.id) { mutableStateOf(false) }

    val holdInteractiveSubpanel = (state.stage == IslandStage.INTERACTIVE_EXPANDED || state.stage == IslandStage.FULL_PANEL) &&
        (mediaExpandMode != 0 || isRenamingTimer)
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
                    if (isRenamingTimer) h += 52f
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
        } else {
            null
        }
    }
    val ultraGlowBrush = remember(glowTint, state.stage, prefs.animationProfile, isAodMinimalActive) {
        if (state.stage != IslandStage.COMPACT && !isAodMinimalActive) {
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
    val topSpecularBrush = remember(state.stage, isAodMinimalActive) {
        if (state.stage != IslandStage.COMPACT && !isAodMinimalActive) {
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

    val capsuleSurfaceColor = if (isAodMinimalActive) {
        Color.Black
    } else {
        NothingPitchBlack.copy(alpha = surfaceAlpha)
    }
    val capsuleBorderColor = when {
        isAodMinimalActive -> NothingWhite.copy(alpha = if (state.stage == IslandStage.COMPACT) 0.52f else 0.78f)
        prefs.enableOutdoorHighContrast -> {
            if (glyphPulsingNow || essentialGlowNow) borderColor else NothingWhite.copy(alpha = 0.85f)
        }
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
                            if (state.stage == IslandStage.COMPACT) {
                                callbacks.onHorizontalSwipe(-1)
                            } else {
                                callbacks.onCycleNextEvent()
                            }
                        } else if (dragSumX > thresholdPx) {
                            handledHorizontal = true
                            if (prefs.enableHaptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (state.stage == IslandStage.COMPACT) {
                                callbacks.onHorizontalSwipe(1)
                            } else {
                                callbacks.onCyclePreviousEvent()
                            }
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
                var activeEdgeSide = 0 // -1 = left edge, 1 = right edge, 0 = center stage gesture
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
                        } else {
                            0
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (activeEdgeSide != 0) {
                            edgeStepAccumulator += dragAmount
                            while (edgeStepAccumulator <= -edgeStepPx) {
                                edgeStepAccumulator += edgeStepPx
                                if (prefs.enableHaptics) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (activeEdgeSide == 1 && prefs.edgeSwipeControl == EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT) {
                                    callbacks.onEdgeAdjustBrightness(raise = true)
                                } else {
                                    callbacks.onEdgeAdjustVolume(raise = true)
                                }
                            }
                            while (edgeStepAccumulator >= edgeStepPx) {
                                edgeStepAccumulator -= edgeStepPx
                                if (prefs.enableHaptics) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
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
                onDoubleClick = if (state.stage == IslandStage.COMPACT && prefs.compactDoubleTapAction != CompactDoubleTapAction.OFF) {
                    {
                        if (prefs.enableHaptics) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        callbacks.onDoubleTap()
                    }
                } else {
                    null
                },
                onLongClick = {
                    if (prefs.enableHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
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
                            isRenamingTimer = isRenamingTimer,
                            onChangeRenamingTimer = { isRenamingTimer = it },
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
                        isRenamingTimer = isRenamingTimer,
                        onChangeRenamingTimer = { isRenamingTimer = it },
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
private fun CompactIslandContent(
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
private fun AutoExpandedContent(
    event: IslandEvent?,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks? = null,
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
) {
    if (event == null) {
        IdleAutoExpandedContent(
            state = state,
            prefs = prefs,
            accentColor = accentColor,
        )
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
                val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
                val showGroupBadge = !redactLockscreen && prefs.enableSmartNotifGrouping && event.groupedCount > 1
                val otpCode = if (!redactLockscreen && prefs.enableOtpDetector) event.detectedOtpCode else null
                val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
                if (iconBmp != null) {
                    Image(
                        bitmap = iconBmp.asImageBitmap(),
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
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.notifProtectedHint,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = if (redactLockscreen) {
                            strings.notifProtectedSub
                        } else {
                            event.message.ifBlank { event.appName }
                        },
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
                    enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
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
                        text = if (event.isConnected) strings.btConnected else strings.btDisconnected,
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
                                    event.reachedTargetPercent != null -> strings.batteryTargetReached(event.reachedTargetPercent)
                                    event.isFull -> strings.batteryFull
                                    event.isFastCharging -> strings.batteryFast
                                    event.isCharging -> strings.batteryCharging
                                    else -> strings.batteryDischarging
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

            is IslandEvent.LiveActivityEvent -> {
                LiveActivityAutoExpandedRow(
                    event = event,
                    state = state,
                    accentColor = accentColor,
                )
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
    forceFullVisualizer: Boolean = false,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    mediaExpandMode: Int = 0,
    onChangeMediaExpandMode: (Int) -> Unit = {},
    isRenamingTimer: Boolean = false,
    onChangeRenamingTimer: (Boolean) -> Unit = {},
    allowInternalScroll: Boolean = false,
) {
    if (event == null) {
        IdleQuickControlsContent(
            state = state,
            prefs = prefs,
            accentColor = accentColor,
            callbacks = callbacks,
        )
        return
    }
    val strings = LocalAppStrings.current.island

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (allowInternalScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
                            )
                            if (event.isDemo) DemoChip()
                        }
                        Text(
                            text = event.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
                        )
                        if (event.lyricsLines.isNotEmpty()) {
                            val win = remember(event.lyricsLines, event.positionMs, event.hasSyncedLyrics) {
                                LyricsParser.windowAroundPosition(
                                    lines = event.lyricsLines,
                                    positionMs = event.positionMs,
                                    hasSyncedTimestamps = event.hasSyncedLyrics,
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier.testTag("media_lyrics_window"),
                            ) {
                                win.previousLine?.let { prev ->
                                    Text(
                                        text = prev,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NothingGrayLight.copy(alpha = 0.55f),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                win.currentLine?.let { cur ->
                                    Text(
                                        text = "♪ $cur",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = accentColor,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive)
                                            .testTag("media_lyrics_line"),
                                    )
                                }
                                win.nextLine?.let { nxt ->
                                    Text(
                                        text = nxt,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NothingGrayLight.copy(alpha = 0.65f),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else if (!event.lyricsLine.isNullOrBlank()) {
                            Text(
                                text = "♪ ${event.lyricsLine}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = accentColor,
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive)
                                    .testTag("media_lyrics_line"),
                            )
                        }
                    }
                    CapsuleAudioVisualizer(
                        isPlaying = event.isPlaying,
                        accentColor = accentColor,
                        style = prefs.visualizerStyle,
                        enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                        useRealAudio = prefs.enableRealAudioVisualizer || forceFullVisualizer,
                        fallbackBands = state.audioVisualizerBands,
                        visualizerBandsFlow = visualizerBandsFlow,
                        modifier = Modifier.size(
                            width = if (forceFullVisualizer) 36.dp else 28.dp,
                            height = if (forceFullVisualizer) 28.dp else 22.dp,
                        ),
                    )
                }

                val showOutputChip = prefs.showBluetoothAudioBattery && event.outputDeviceName != null
                val showQueueChip = event.queueCount > 0 || !event.queueTitle.isNullOrBlank()
                val hasFullLyrics = !event.fullLyricsText.isNullOrBlank() || event.lyricsLines.isNotEmpty()
                val hasHistory = state.mediaHistory.isNotEmpty()
                if (showOutputChip || showQueueChip || hasFullLyrics || hasHistory || event.title.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showOutputChip) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { callbacks.onOpenMediaOutputSwitcher() }
                                    .testTag("media_output_switcher_chip"),
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(0.8.dp, NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = strings.audioOutputCd,
                                        tint = accentColor,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = buildString {
                                            append(event.outputDeviceName)
                                            event.outputBatteryPercent?.let { append(" · $it%") }
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = NothingWhite,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (showQueueChip) {
                            val queueLabel = when {
                                !event.queueTitle.isNullOrBlank() && event.queueCount > 0 ->
                                    "${event.queueTitle} (${event.queueCount})"
                                event.queueCount > 0 -> strings.mediaQueueBadge(event.queueCount)
                                else -> event.queueTitle.orEmpty()
                            }
                            Surface(
                                modifier = Modifier.testTag("media_queue_badge"),
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = queueLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = accentColor,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (hasFullLyrics) {
                            val selected = mediaExpandMode == 1
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onChangeMediaExpandMode(if (selected) 0 else 1) }
                                    .testTag("media_lyrics_toggle_chip"),
                                shape = RoundedCornerShape(50),
                                color = if (selected) accentColor else NothingSurfaceElevated,
                                border = BorderStroke(0.8.dp, if (selected) accentColor else NothingBorder),
                            ) {
                                Text(
                                    text = if (selected) strings.lyricsCollapseBtn else strings.lyricsExpandBtn,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (event.title.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { callbacks.onSearchLyrics(event.title, event.artist) }
                                    .testTag("media_search_lyrics_chip"),
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(0.8.dp, NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = strings.lyricsSearchBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = NothingWhite,
                                        ),
                                    )
                                }
                            }
                        }
                        if (hasHistory) {
                            val selected = mediaExpandMode == 2
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onChangeMediaExpandMode(if (selected) 0 else 2) }
                                    .testTag("media_history_toggle_chip"),
                                shape = RoundedCornerShape(50),
                                color = if (selected) accentColor else NothingSurfaceElevated,
                                border = BorderStroke(0.8.dp, if (selected) accentColor else NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = if (selected && accentColor == NothingWhite) NothingObsidian else accentColor,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "${strings.mediaHistoryBtn} (${state.mediaHistory.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (mediaExpandMode == 1 && hasFullLyrics) {
                    val lyricsText = event.fullLyricsText ?: event.lyricsLines.joinToString("\n") { it.text }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .testTag("media_full_lyrics_panel"),
                        shape = RoundedCornerShape(12.dp),
                        color = NothingSurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, NothingBorder),
                    ) {
                        Text(
                            text = lyricsText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NothingWhite,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                } else if (mediaExpandMode == 2 && hasHistory) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .testTag("media_history_panel"),
                        shape = RoundedCornerShape(12.dp),
                        color = NothingSurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, NothingBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.mediaHistoryHeader,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = accentColor,
                                ),
                            )
                            state.mediaHistory.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            callbacks.onOpenEventApp(event)
                                            onChangeMediaExpandMode(0)
                                        }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (entry.artist.isNotBlank()) "${entry.title} • ${entry.artist}" else entry.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NothingWhite,
                                            fontSize = 10.sp,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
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
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                        )
                        Text(
                            text = InternalTimerEngine.formatDuration(event.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IslandRoundControlButton(
                        icon = if (event.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (event.isFavorite) strings.mediaUnfavoriteCd else strings.mediaFavoriteCd,
                        containerColor = if (event.isFavorite) accentColor.copy(alpha = 0.2f) else NothingSurfaceElevated,
                        iconTint = if (event.isFavorite) accentColor else NothingWhite,
                        modifier = Modifier.testTag("media_favorite_button"),
                        onClick = callbacks::onMediaToggleFavorite,
                    )
                    IslandRoundControlButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = strings.prevCd,
                        onClick = callbacks::onMediaPrevious,
                    )
                    IslandRoundControlButton(
                        icon = if (event.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (event.isPlaying) strings.pauseCd else strings.playCd,
                        containerColor = accentColor,
                        iconTint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        onClick = callbacks::onMediaPlayPause,
                    )
                    IslandRoundControlButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = strings.nextCd,
                        onClick = callbacks::onMediaNext,
                    )
                    IslandRoundControlButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = strings.openAppCd,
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
                        enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
                        modifier = Modifier.size(width = 48.dp, height = 26.dp),
                    )
                }

                if (event.callState == CallState.ACTIVE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IslandPillActionButton(
                            label = if (event.isMicMuted) strings.callUnmuteBtn else strings.callMuteBtn,
                            icon = if (event.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            backgroundColor = if (event.isMicMuted) accentColor else NothingSurfaceElevated,
                            contentColor = if (event.isMicMuted && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_mute_button"),
                            onClick = callbacks::onToggleCallMute,
                        )
                        IslandPillActionButton(
                            label = strings.callSpeakerBtn,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            backgroundColor = if (event.isSpeakerOn) accentColor else NothingSurfaceElevated,
                            contentColor = if (event.isSpeakerOn && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_speaker_button"),
                            onClick = callbacks::onToggleCallSpeaker,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (event.callState == CallState.RINGING) {
                        IslandPillActionButton(
                            label = strings.callAnswerLabel,
                            icon = Icons.Rounded.Call,
                            backgroundColor = NothingEmerald,
                            contentColor = NothingObsidian,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onCallAnswer(event) },
                        )
                    } else {
                        IslandPillActionButton(
                            label = strings.callOpenLabel,
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            backgroundColor = NothingSurfaceElevated,
                            contentColor = NothingWhite,
                            modifier = Modifier.weight(1f),
                            onClick = { callbacks.onOpenEventApp(event) },
                        )
                    }
                    IslandPillActionButton(
                        label = if (event.callState == CallState.RINGING) strings.callDeclineLabel else strings.callEndLabel,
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

            is IslandEvent.NotificationEvent -> {
                val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
                val showGroupBadge = !redactLockscreen && prefs.enableSmartNotifGrouping && event.groupedCount > 1
                val otpCode = if (!redactLockscreen && prefs.enableOtpDetector) event.detectedOtpCode else null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (redactLockscreen) {
                                Modifier
                            } else {
                                Modifier.clickable { callbacks.onOpenEventApp(event) }
                            },
                        )
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = strings.essentialNotifCd,
                                            tint = NothingRed,
                                            modifier = Modifier.size(9.dp),
                                        )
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
                                        text = strings.burstSilencedExpanded(event.burstCount),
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
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                        .testTag("notif_grouped_badge"),
                                ) {
                                    Text(
                                        text = strings.notifGroupLabel(event.groupedCount),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 8.sp,
                                            color = accentColor,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                            if (redactLockscreen || prefs.privacyMaskNotifications) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = strings.notifProtectedHint,
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            if (event.isDemo) DemoChip()
                        }
                        Text(
                            text = when {
                                redactLockscreen -> strings.lockscreenPrivateTag
                                event.isLocallySuppressed -> "${event.appName.uppercase()} • ${strings.islandOnlyTag}"
                                else -> event.appName.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!event.isDemo && !redactLockscreen) {
                        IslandRoundControlButton(
                            icon = Icons.Rounded.NotificationsOff,
                            contentDescription = "${strings.muteAppCd}: ${event.appName}",
                            size = 34.dp,
                            onClick = { callbacks.onMuteNotificationApp(event.packageName) },
                        )
                    }
                }
                val displayBody = when {
                    redactLockscreen -> strings.notifProtectedSub
                    showGroupBadge && event.groupedMessages.isNotEmpty() ->
                        event.groupedMessages.takeLast(2).joinToString(" • ")
                    else -> event.message.ifBlank { strings.newNotifFallback }
                }
                Text(
                    text = displayBody,
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite.copy(alpha = 0.9f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (otpCode != null) {
                    IslandPillActionButton(
                        label = strings.notifCopyOtp(otpCode),
                        icon = Icons.Rounded.ContentCopy,
                        backgroundColor = accentColor,
                        contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_copy_button"),
                        onClick = { callbacks.onCopyOtpCode(event) },
                    )
                }
                QuickReplySection(
                    event = event,
                    prefs = prefs,
                    accentColor = accentColor,
                    redactLockscreen = redactLockscreen,
                    onSendQuickReply = { replyText -> callbacks.onSendQuickReply(event, replyText) },
                    onInlineFocusChanged = callbacks::onInlineReplyFocusChanged,
                    onStartVoiceReply = { callbacks.onStartVoiceQuickReply(event) },
                )
                if (redactLockscreen) {
                    IslandPillActionButton(
                        label = strings.collapseLabel,
                        icon = Icons.Rounded.Lock,
                        backgroundColor = NothingCharcoal,
                        contentColor = NothingWhite,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = callbacks::onCollapse,
                    )
                } else {
                    val dismissLabel = if (prefs.dismissSwipeBehavior == DismissSwipeBehavior.SNOOZE_10M) {
                        strings.snoozeCd
                    } else {
                        strings.closeCd
                    }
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
                                label = strings.liveOpenBtn,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                backgroundColor = accentColor,
                                contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                modifier = Modifier.weight(0.85f),
                                onClick = { callbacks.onOpenEventApp(event) },
                            )
                        } else {
                            IslandPillActionButton(
                                label = strings.liveOpenBtn,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                backgroundColor = accentColor,
                                contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                                modifier = Modifier.weight(1f),
                                onClick = { callbacks.onOpenEventApp(event) },
                            )
                        }
                        IslandPillActionButton(
                            label = dismissLabel,
                            icon = Icons.Rounded.Close,
                            backgroundColor = NothingCharcoal,
                            contentColor = NothingWhite,
                            modifier = Modifier.weight(0.9f),
                            onClick = { callbacks.onDismissEvent(event.id) },
                        )
                    }
                }
            }

            is IslandEvent.TimerEvent -> {
                val activeTimers = remember(state.activeEvents) {
                    state.activeEvents.filterIsInstance<IslandEvent.TimerEvent>()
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
                                    text = "${timerItem.label.take(10)} • ${InternalTimerEngine.formatDuration(timerItem.currentMs)}",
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

            is IslandEvent.RecordingEvent -> {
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

            is IslandEvent.BatteryEvent -> {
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

            is IslandEvent.LiveActivityEvent -> {
                LiveActivityInteractiveCard(
                    event = event,
                    accentColor = accentColor,
                    callbacks = callbacks,
                )
            }

            is IslandEvent.SystemExtraEvent -> {
                if (event.kind == SystemExtraKind.FLASHLIGHT) {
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
                } else if (event.kind == SystemExtraKind.SHELF) {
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
                } else {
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
    }
}

@Composable
private fun IdleAutoExpandedContent(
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
private fun IdleQuickControlsContent(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val context = LocalContext.current
    val shortcuts = remember(prefs.standbyShortcuts) {
        prefs.standbyShortcuts.ifEmpty {
            com.example.data.prefs.StandbyShortcutCatalog.DEFAULT_SHORTCUTS
        }.take(4)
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

private enum class FullPanelSubTab {
    EVENT,
    HISTORY,
    CLIPS,
    RECORDINGS,
}

@Composable
private fun FullPanelContent(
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
    val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
    val hasHistoryTab = state.recentNotifications.isNotEmpty()
    val hasRecsTab = prefs.enableAudioRecorderModule
    val strings = LocalAppStrings.current.island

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
                if (state.activeEvents.size > 1) {
                    Surface(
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
        val showSubTabs = !redactLockscreen && (hasRecsTab || prefs.enableClipVault || state.recentNotifications.isNotEmpty())
        if (showSubTabs) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val eventSelected = activeSubTab == FullPanelSubTab.EVENT
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { activeSubTab = FullPanelSubTab.EVENT }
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
                    val recsSelected = activeSubTab == FullPanelSubTab.RECORDINGS
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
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
                    val clipsSelected = activeSubTab == FullPanelSubTab.CLIPS
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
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
                    val histSelected = activeSubTab == FullPanelSubTab.HISTORY
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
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
        if (state.activeEvents.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.activeEvents.forEach { ev ->
                    val selected = activeSubTab == FullPanelSubTab.EVENT && ev.id == state.primaryEvent?.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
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

        // Primary Active Event Summary, Solo Isla History, Clip Vault, or Standby Telemetry (scroll-safe)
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
            AnimatedContent(
                targetState = resolvedTab to (primary?.id ?: "standby"),
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tabContentSpec) + scaleIn(initialScale = 0.97f, animationSpec = tabContentSpec)) togetherWith
                        (fadeOut(tabContentSpec) + scaleOut(targetScale = 0.98f, animationSpec = tabContentSpec))
                },
                label = "full_panel_center_card",
            ) { (tab, _) ->
                when {
                    tab == FullPanelSubTab.RECORDINGS -> {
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
                    tab == FullPanelSubTab.CLIPS -> {
                        ClipVaultPanelCard(
                            items = state.clipVault,
                            pendingUndoItems = state.pendingClipVaultUndo,
                            accentColor = accentColor,
                            redactLockscreen = redactLockscreen,
                            callbacks = callbacks,
                            onDone = { activeSubTab = FullPanelSubTab.EVENT },
                        )
                    }
                    tab == FullPanelSubTab.HISTORY -> {
                        RecentNotificationsHistoryCard(
                            notifications = state.recentNotifications,
                            accentColor = accentColor,
                            redactLockscreen = false,
                            callbacks = callbacks,
                            onDone = { activeSubTab = FullPanelSubTab.EVENT },
                        )
                    }
                    primary != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            InteractiveExpandedContent(
                                event = primary,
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

        // Quick quiet-pause ("No molestar cápsula") bar + Quick Tools Row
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
                LaunchedEffect(state.isCapsulePaused, state.capsulePausedUntilMs) {
                    if (!state.isCapsulePaused) return@LaunchedEffect
                    while (true) {
                        nowPauseMs = System.currentTimeMillis()
                        delay(15_000L)
                    }
                }
                val remainingMinutes = if (state.isCapsulePaused) {
                    (((state.capsulePausedUntilMs - nowPauseMs).coerceAtLeast(60_000L) + 59_999L) / 60_000L)
                        .toInt()
                        .coerceAtLeast(1)
                } else {
                    0
                }
                Text(
                    text = if (state.isCapsulePaused) {
                        strings.pauseActiveBadge(remainingMinutes)
                    } else {
                        strings.pauseCapsuleTitle
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = if (state.isCapsulePaused) accentColor else NothingGrayLight,
                    ),
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.isCapsulePaused) {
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

        // 1-Tap Quick Timer / Pomodoro Presets strip (with inline Repeat-Last action when available)
        val hasLastTimer = state.lastTimerDurationSec > 0L
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hasLastTimer) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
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
            listOf(
                Triple(60L, strings.timerPreset1m, "panel_timer_preset_1m"),
                Triple(300L, strings.timerPreset5m, "panel_timer_preset_5m"),
                Triple(600L, strings.timerPreset10m, "panel_timer_preset_10m"),
                Triple(1500L, strings.timerPreset25m, "panel_timer_preset_25m"),
            ).forEach { (secs, chipLabel, tag) ->
                Surface(
                    modifier = Modifier
                        .then(if (hasLastTimer) Modifier else Modifier.weight(1f))
                        .clip(RoundedCornerShape(50))
                        .clickable { callbacks.onStartQuickTimer(secs, "${strings.timerFallbackLabel} $chipLabel") }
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

        // Quick Tools Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IslandPillActionButton(
                label = strings.standbyQuickFocus,
                icon = Icons.Rounded.Bolt,
                backgroundColor = NothingSurfaceElevated,
                contentColor = NothingWhite,
                height = 34.dp,
                modifier = Modifier.weight(1f),
                onClick = callbacks::onStartPomodoro,
            )
            IslandPillActionButton(
                label = strings.standbyQuickTorch,
                icon = if (state.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                backgroundColor = if (state.isTorchOn) accentColor else NothingSurfaceElevated,
                contentColor = if (state.isTorchOn && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                height = 34.dp,
                modifier = Modifier.weight(1f),
                onClick = callbacks::onToggleFlashlight,
            )
            IslandPillActionButton(
                label = strings.standbyQuickRec,
                icon = Icons.Rounded.Mic,
                backgroundColor = NothingSurfaceElevated,
                contentColor = accentColor,
                height = 34.dp,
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
private fun AdjustmentHudOverlayPill(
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
private fun Modifier.conditionalMarquee(enabled: Boolean): Modifier =
    if (enabled) this.basicMarquee(iterations = Int.MAX_VALUE) else this

private enum class AlertHistoryFilter {
    ALL,
    OTP,
    VIP,
}

@Composable
private fun RecentNotificationsHistoryCard(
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
            )
            if (!redactLockscreen) {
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
        filteredNotifications.forEach { item ->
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
private fun AlbumArtThumb(
    bitmap: android.graphics.Bitmap?,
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

private fun bluetoothIcon(kind: BluetoothDeviceKind): ImageVector = when (kind) {
    BluetoothDeviceKind.EARBUDS, BluetoothDeviceKind.HEADPHONES -> Icons.Rounded.Headphones
    BluetoothDeviceKind.WATCH -> Icons.Rounded.Watch
    else -> Icons.Rounded.Bluetooth
}

@Composable
private fun CapsuleAudioVisualizer(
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
private fun CapsulePerimeterPulseHalo(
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

private fun systemExtraIcon(kind: SystemExtraKind): ImageVector = when (kind) {
    SystemExtraKind.ALARM -> Icons.Rounded.Alarm
    SystemExtraKind.DOWNLOAD -> Icons.Rounded.Download
    SystemExtraKind.USB -> Icons.Rounded.Usb
    SystemExtraKind.RINGER_MODE -> Icons.Rounded.NotificationsOff
    SystemExtraKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    SystemExtraKind.NETWORK_SPEED -> Icons.Rounded.Speed
    SystemExtraKind.SHELF -> Icons.Rounded.Bookmark
    else -> Icons.Rounded.Bolt
}
