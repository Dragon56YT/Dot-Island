package com.example.overlay

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.DotIslandApplication
import com.example.core.system.DotNotificationListenerService
import com.example.core.system.LyricsParser
import com.example.data.prefs.CompactDoubleTapAction
import com.example.data.prefs.CompactSwipeAction
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.FullPanelToolCatalog
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.AdjustmentHudKind
import com.example.domain.model.CallState
import com.example.domain.model.ClipVaultItem
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.island.IslandActionCallbacks
import java.io.File

class IslandActionDispatcher(
    private val app: DotIslandApplication,
) : IslandActionCallbacks {

    private fun islandStrings() =
        AppStringsCatalog.forLanguage(app.eventManager.preferences.value.appLanguage).island

    private fun isLockedPrivate(): Boolean {
        val state = app.eventManager.state.value
        val prefs = app.eventManager.preferences.value
        if (!prefs.privacyMaskOnLockscreen) return false
        val km = runCatching { app.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }.getOrNull()
        val keyguardLocked = km?.isKeyguardLocked == true
        return state.isDeviceLocked || keyguardLocked
    }

    override fun onTap() = app.eventManager.onIslandTap()

    override fun onLongPress() = app.eventManager.onIslandLongPress()

    override fun onDoubleTap() {
        val state = app.eventManager.state.value
        val prefs = app.eventManager.preferences.value
        val primary = state.primaryEvent
        if (prefs.enableContextSmartGestures) {
            when {
                primary is IslandEvent.CallEvent && primary.callState == CallState.ACTIVE -> {
                    onToggleCallSpeaker()
                    return
                }
                primary is IslandEvent.TimerEvent && primary.isFinishedAlert -> {
                    onSnoozeFinishedTimer(primary.id, 300L)
                    return
                }
                primary is IslandEvent.SystemExtraEvent && primary.kind == SystemExtraKind.ALARM -> {
                    onDismissEvent(primary.id)
                    return
                }
            }
        }
        when (prefs.compactDoubleTapAction) {
            CompactDoubleTapAction.OFF -> Unit
            CompactDoubleTapAction.MEDIA_PLAY_PAUSE -> app.mediaSessionMonitor.togglePlayPause()
            CompactDoubleTapAction.TOGGLE_FLASHLIGHT -> app.systemHardwareController.toggleFlashlight()
            CompactDoubleTapAction.LAUNCH_CAMERA -> {
                if (!app.systemHardwareController.launchCameraShortcut()) {
                    app.eventManager.triggerFeedbackShake()
                }
            }
            CompactDoubleTapAction.COPY_LATEST_OTP -> {
                if (isLockedPrivate()) {
                    app.eventManager.triggerFeedbackShake()
                    return
                }
                val otpCode = state.activeEvents
                    .filterIsInstance<IslandEvent.NotificationEvent>()
                    .firstNotNullOfOrNull { it.detectedOtpCode }
                    ?: state.clipVault.firstOrNull { it.isOtp }?.text
                if (!otpCode.isNullOrBlank()) {
                    val strings = islandStrings()
                    val copied = app.systemHardwareController.copyToClipboard(
                        label = strings.hudOtpSource,
                        text = otpCode,
                        recordInVault = false,
                    )
                    if (copied) {
                        app.eventManager.showAdjustmentHud(
                            kind = AdjustmentHudKind.VOLUME,
                            levelPercent = 100,
                            label = strings.hudOtpCopied(otpCode),
                        )
                    } else {
                        app.eventManager.triggerFeedbackShake()
                    }
                } else {
                    app.eventManager.triggerFeedbackShake()
                }
            }
            CompactDoubleTapAction.OPEN_FULL_PANEL -> {
                if (isLockedPrivate()) {
                    app.eventManager.triggerFeedbackShake()
                    return
                }
                app.eventManager.setStage(IslandStage.FULL_PANEL)
            }
        }
    }

    override fun onHorizontalSwipe(direction: Int) {
        val state = app.eventManager.state.value
        val prefs = app.eventManager.preferences.value
        val primary = state.primaryEvent
        if (prefs.enableContextSmartGestures) {
            when {
                primary is IslandEvent.TimerEvent && primary.isFinishedAlert -> {
                    if (direction > 0) {
                        onSnoozeFinishedTimer(primary.id, 300L)
                    } else {
                        onSilenceFinishedTimer(primary.id)
                    }
                    return
                }
                primary is IslandEvent.SystemExtraEvent && primary.kind == SystemExtraKind.ALARM -> {
                    onDismissEvent(primary.id)
                    return
                }
            }
        }
        when (prefs.compactHorizontalSwipeAction) {
            CompactSwipeAction.OFF -> Unit
            CompactSwipeAction.CYCLE_EVENTS_ONLY -> {
                if (state.activeEvents.size > 1) {
                    if (direction < 0) app.eventManager.cycleNextEvent() else app.eventManager.cyclePreviousEvent()
                }
            }
            CompactSwipeAction.MEDIA_TRACK_ONLY -> {
                app.mediaSessionMonitor.skipRelative(direction)
            }
            CompactSwipeAction.AUTO_CYCLE_OR_MEDIA -> {
                if (primary is IslandEvent.MediaEvent && (state.activeEvents.size <= 1 || state.stage == IslandStage.COMPACT)) {
                    app.mediaSessionMonitor.skipRelative(direction)
                } else if (state.activeEvents.size > 1) {
                    if (direction < 0) app.eventManager.cycleNextEvent() else app.eventManager.cyclePreviousEvent()
                } else if (primary is IslandEvent.MediaEvent) {
                    app.mediaSessionMonitor.skipRelative(direction)
                }
            }
        }
    }

    override fun onCollapse() = app.eventManager.collapseToCompact()

    override fun onSelectEvent(eventId: String) = app.eventManager.selectEvent(eventId, pinByUser = true)

    override fun onCycleNextEvent() = app.eventManager.cycleNextEvent()

    override fun onCyclePreviousEvent() = app.eventManager.cyclePreviousEvent()

    override fun onExpandNextStage() = app.eventManager.expandOneStep()

    override fun onMuteNotificationApp(packageName: String) = app.eventManager.muteNotificationPackage(packageName)

    override fun onDismissEvent(eventId: String) {
        val target = app.eventManager.state.value.activeEvents.firstOrNull { it.id == eventId }
        if (target is IslandEvent.NotificationEvent && target.sbnKey != null) {
            when (app.eventManager.preferences.value.dismissSwipeBehavior) {
                DismissSwipeBehavior.DISMISS_BOTH ->
                    DotNotificationListenerService.dismissSystemNotification(target.sbnKey)
                DismissSwipeBehavior.SNOOZE_10M ->
                    DotNotificationListenerService.snoozeSystemNotification(target.sbnKey, 600_000L)
                DismissSwipeBehavior.ISLAND_ONLY -> Unit
            }
        }
        app.eventManager.removeEvent(eventId)
    }

    override fun onOpenEventApp(event: IslandEvent) = app.eventManager.launchEventIntent(event)

    override fun onMediaPlayPause() {
        app.eventManager.notifyUserInteraction()
        app.mediaSessionMonitor.togglePlayPause()
    }

    override fun onMediaNext() {
        app.eventManager.notifyUserInteraction()
        app.mediaSessionMonitor.skipNext()
    }

    override fun onMediaPrevious() {
        app.eventManager.notifyUserInteraction()
        app.mediaSessionMonitor.skipPrevious()
    }

    override fun onMediaSeekFraction(fraction: Float) {
        app.eventManager.notifyUserInteraction()
        app.mediaSessionMonitor.seekToFraction(fraction)
    }

    override fun onMediaToggleFavorite() {
        app.eventManager.notifyUserInteraction()
        val primary = app.eventManager.state.value.primaryEvent as? IslandEvent.MediaEvent
        if (primary?.isDemo == true) {
            app.eventManager.toggleDemoMediaFavorite()
        } else {
            app.mediaSessionMonitor.toggleFavorite()
        }
    }

    override fun onToggleRecordingPlayback(file: File) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            return
        }
        app.audioRecorder.togglePlayback(file)
    }

    override fun onShareRecording(file: File) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.collapseToCompact()
            return
        }
        val ok = app.audioRecorder.shareRecording(file)
        if (ok) {
            app.eventManager.collapseToCompact()
        } else {
            app.eventManager.triggerFeedbackShake()
        }
    }

    override fun onDeleteRecording(file: File) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            return
        }
        app.audioRecorder.deleteRecording(file)
    }

    override fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            return
        }
        val sentOk = sendPendingIntentSafely(action.actionIntent)
        if (!sentOk) {
            app.eventManager.triggerFeedbackShake()
            return
        }
        val target = app.eventManager.state.value.activeEvents.firstOrNull { it.id == eventId }
        if (target is IslandEvent.NotificationEvent && target.sbnKey != null) {
            DotNotificationListenerService.dismissSystemNotification(target.sbnKey)
        }
        app.eventManager.removeEvent(eventId)
    }

    override fun onClearRecentNotifications() = app.eventManager.clearRecentNotifications()

    override fun onToggleFlashlight() {
        app.systemHardwareController.toggleFlashlight()
    }

    override fun onSetTorchStrength(level: Int) {
        app.systemHardwareController.setTorchStrengthLevel(level)
    }

    override fun onToggleTorchSos() {
        app.systemHardwareController.toggleTorchSos()
    }

    override fun onCopyClipItem(item: ClipVaultItem) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.collapseToCompact()
            return
        }
        val ok = app.systemHardwareController.copyToClipboard(
            label = item.sourceLabel,
            text = item.text,
            recordInVault = false,
        )
        if (ok) {
            val strings = islandStrings()
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 100,
                label = if (item.isOtp) strings.hudOtpCopied(item.text) else strings.hudClipCopied,
            )
        } else {
            app.eventManager.triggerFeedbackShake()
        }
    }

    override fun onAddQuickClipNote(text: String) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            return
        }
        val clean = text.trim()
        if (clean.isNotBlank()) {
            app.eventManager.recordClipVaultItem(
                text = clean,
                sourceLabel = islandStrings().hudQuickNoteLabel,
                isOtp = false,
                isQuickNote = true,
            )
        }
    }

    override fun onDeleteClipItem(clipId: String) {
        app.eventManager.removeClipVaultItem(clipId)
    }

    override fun onClearClipVault() {
        app.eventManager.scheduleClearClipVault()
    }

    override fun onUndoClearClipVault() {
        app.eventManager.undoClearClipVault()
    }

    override fun onCallAnswer(event: IslandEvent.CallEvent) {
        if (event.isDemo) {
            app.eventManager.answerDemoCall()
        } else {
            val sent = event.answerIntent?.let { sendPendingIntentSafely(it) } ?: false
            if (!sent) {
                app.eventManager.launchEventIntent(event)
            }
        }
    }

    override fun onCallEnd(event: IslandEvent.CallEvent) {
        if (event.isDemo) {
            app.eventManager.removeEvent(event.id)
        } else {
            val sent = event.declineOrEndIntent?.let { sendPendingIntentSafely(it) } ?: false
            if (!sent) {
                app.eventManager.launchEventIntent(event)
            } else {
                app.eventManager.removeEvent(event.id)
            }
        }
    }

    override fun onTimerToggle(event: IslandEvent.TimerEvent) {
        app.eventManager.notifyUserInteraction()
        when {
            event.isDemo -> {
                app.eventManager.upsertEvent(
                    event.copy(isRunning = !event.isRunning),
                    autoExpandIfAllowed = false,
                )
            }
            event.isExternal -> {
                event.externalToggleIntent?.let { sendPendingIntentSafely(it) }
            }
            else -> app.timerEngine.togglePauseResume(event.id)
        }
    }

    override fun onTimerStop(event: IslandEvent.TimerEvent) {
        when {
            event.isDemo -> app.eventManager.removeEvent(event.id)
            event.isExternal -> {
                event.externalCancelIntent?.let { sendPendingIntentSafely(it) }
                app.eventManager.removeEvent(event.id)
            }
            else -> app.timerEngine.stopTimer(event.id)
        }
    }

    override fun onTimerAddMinute(event: IslandEvent.TimerEvent) {
        app.eventManager.notifyUserInteraction()
        when {
            event.isDemo -> app.eventManager.addTimeToDemoTimer(60L)
            !event.isExternal && !event.isStopwatch -> app.timerEngine.addTimeSeconds(60L, event.id)
        }
    }

    override fun onSkipPomodoroPhase() {
        app.timerEngine.skipPomodoroPhase()
    }

    override fun onSkipPomodoroPhase(timerId: String) {
        app.timerEngine.skipPomodoroPhase(timerId)
    }

    override fun onStartPomodoro() {
        app.timerEngine.startPomodoro(
            focusMinutes = 25,
            breakMinutes = 5,
            cycles = 4,
            autoDnd = app.eventManager.preferences.value.autoDndOnPomodoro,
        )
    }

    override fun onStartQuickTimer(seconds: Long, label: String) {
        app.timerEngine.startCountdown(seconds, label)
    }

    override fun onToggleRecording() {
        val snap = app.audioRecorder.snapshot.value
        val demoRec = app.eventManager.state.value.activeEvents
            .firstOrNull { it.id == "demo_rec" } as? IslandEvent.RecordingEvent
        when {
            snap.isRecording -> app.audioRecorder.togglePauseResume()
            demoRec != null -> app.eventManager.toggleDemoRecordingPause()
            else -> {
                val started = app.audioRecorder.startRecording()
                if (!started) {
                    app.eventManager.openDotIslandApp()
                    app.eventManager.collapseToCompact()
                }
            }
        }
    }

    override fun onStopRecording() {
        val snap = app.audioRecorder.snapshot.value
        val demoRec = app.eventManager.state.value.activeEvents
            .firstOrNull { it.id == "demo_rec" } as? IslandEvent.RecordingEvent
        if (snap.isRecording) {
            app.audioRecorder.stopRecording()
        } else if (demoRec != null) {
            app.eventManager.removeEvent(demoRec.id)
        }
    }

    override fun onOpenAppSettings() {
        app.eventManager.openDotIslandApp()
        app.eventManager.collapseToCompact()
    }

    override fun onSendQuickReply(event: IslandEvent.NotificationEvent, text: String): Boolean {
        val sent = app.eventManager.sendQuickReply(event, text) {
            val replyAction = event.replyAction ?: return@sendQuickReply false
            DotNotificationListenerService.sendRemoteInputReply(app, replyAction, text)
        }
        app.setInlineReplyFocused(false)
        return sent
    }

    override fun onStartVoiceQuickReply(event: IslandEvent.NotificationEvent) {
        val prefs = app.eventManager.preferences.value
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.collapseToCompact()
            return
        }
        runCatching {
            app.startActivity(VoiceReplyActivity.createIntent(app, event.id, event.sender, prefs.appLanguage))
        }.onFailure {
            app.eventManager.triggerFeedbackShake()
        }
    }

    override fun onCopyOtpCode(event: IslandEvent.NotificationEvent) {
        if (isLockedPrivate()) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.collapseToCompact()
            return
        }
        val code = event.detectedOtpCode ?: return
        val strings = islandStrings()
        val copied = app.systemHardwareController.copyToClipboard(strings.hudOtpSource, code)
        if (copied) {
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 100,
                label = strings.hudOtpCopied(code),
            )
            if (!event.isDemo && event.sbnKey != null) {
                DotNotificationListenerService.dismissSystemNotification(event.sbnKey)
            }
            app.eventManager.removeEvent(event.id)
        } else {
            app.eventManager.triggerFeedbackShake()
        }
    }

    override fun onOpenMediaOutputSwitcher() {
        app.systemHardwareController.openMediaOutputSwitcher()
        app.eventManager.collapseToCompact()
    }

    override fun onSelectRingerProfile(mode: Int) {
        val ok = app.systemHardwareController.setRingerProfile(mode)
        if (!ok) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 50,
                label = islandStrings().hudEnableDndAccess,
            )
        }
    }

    override fun onToggleDnd() {
        val ok = app.systemHardwareController.toggleDnd()
        if (!ok) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 50,
                label = islandStrings().hudEnableDndAccess,
            )
        }
    }

    override fun onInlineReplyFocusChanged(focused: Boolean) {
        app.setInlineReplyFocused(focused)
    }

    override fun onEdgeAdjustVolume(raise: Boolean) {
        val pct = app.systemHardwareController.adjustMediaVolume(if (raise) 1 else -1)
        app.eventManager.showAdjustmentHud(
            kind = AdjustmentHudKind.VOLUME,
            levelPercent = pct,
            label = islandStrings().hudVolume(pct),
        )
    }

    override fun onEdgeAdjustBrightness(raise: Boolean) {
        val strings = islandStrings()
        val pct = app.systemHardwareController.adjustScreenBrightness(if (raise) 1 else -1)
        if (pct != null) {
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.BRIGHTNESS,
                levelPercent = pct,
                label = strings.hudBrightness(pct),
            )
        } else {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.BRIGHTNESS,
                levelPercent = app.systemHardwareController.currentBrightnessPercent(),
                label = strings.hudEnableBrightnessPerm,
            )
        }
    }

    override fun onExecuteStandbyShortcut(shortcutId: String) {
        val strings = islandStrings()
        val executed = app.systemHardwareController.executeStandbyShortcut(
            shortcutId = shortcutId,
            onStartQuickTimer = {
                app.timerEngine.startCountdown(300L, strings.hudQuick5mLabel)
            },
            onToggleRecording = { onToggleRecording() },
            onOpenSettings = { onOpenAppSettings() },
        )
        if (!executed) {
            app.eventManager.triggerFeedbackShake()
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 0,
                label = strings.hudCannotOpenShortcut,
            )
            return
        }
        if (shortcutId != StandbyShortcutCatalog.TOOL_TIMER &&
            shortcutId != StandbyShortcutCatalog.TOOL_RECORDER &&
            shortcutId != StandbyShortcutCatalog.TOOL_FLASHLIGHT
        ) {
            app.eventManager.collapseToCompact()
        }
    }

    override fun onFeedbackBlockedAction() {
        app.eventManager.triggerFeedbackShake()
    }

    override fun onPauseCapsule(minutes: Int) {
        app.eventManager.pauseCapsuleTemporarily(minutes)
    }

    override fun onResumeCapsule() {
        app.eventManager.resumeCapsulePause()
    }

    override fun onRenameTimer(timerId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        app.timerEngine.renameTimer(timerId, clean)
    }

    override fun onSnoozeFinishedTimer(timerId: String, extraSeconds: Long) {
        val strings = islandStrings()
        app.timerEngine.snoozeFinishedTimer(timerId, extraSeconds, strings.timerFallbackLabel)
        app.eventManager.showAdjustmentHud(
            kind = AdjustmentHudKind.VOLUME,
            levelPercent = 100,
            label = strings.timerSnoozedHud,
        )
    }

    override fun onSilenceFinishedTimer(timerId: String) {
        app.timerEngine.silenceFinishedTimer(timerId)
    }

    override fun onSearchLyrics(title: String, artist: String) {
        val url = LyricsParser.buildLyricsSearchUrl(title, artist)
        onOpenUrl(url)
    }

    override fun onToggleCallMute() {
        app.eventManager.notifyUserInteraction()
        val muted = app.systemHardwareController.toggleCallMicrophoneMute()
        val strings = islandStrings()
        app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.CallEvent>()
            .forEach { call ->
                app.eventManager.upsertEvent(call.copy(isMicMuted = muted), autoExpandIfAllowed = false)
            }
        app.eventManager.showAdjustmentHud(
            kind = AdjustmentHudKind.VOLUME,
            levelPercent = if (muted) 0 else 100,
            label = if (muted) strings.callMutedHud else strings.callUnmutedHud,
        )
    }

    override fun onToggleCallSpeaker() {
        app.eventManager.notifyUserInteraction()
        val speakerOn = app.systemHardwareController.toggleCallSpeakerphone()
        val strings = islandStrings()
        app.eventManager.state.value.activeEvents
            .filterIsInstance<IslandEvent.CallEvent>()
            .forEach { call ->
                app.eventManager.upsertEvent(call.copy(isSpeakerOn = speakerOn), autoExpandIfAllowed = false)
            }
        app.eventManager.showAdjustmentHud(
            kind = AdjustmentHudKind.VOLUME,
            levelPercent = if (speakerOn) 100 else 50,
            label = if (speakerOn) strings.callSpeakerOnHud else strings.callSpeakerOffHud,
        )
    }

    override fun onSetAutoCollapseHold(reason: String, held: Boolean) {
        app.eventManager.setAutoCollapseHold(reason, held)
    }

    override fun onToggleExpandedPinned() {
        app.eventManager.setExpandedPinned(!app.eventManager.state.value.isExpandedPinned)
    }

    override fun onNotifyUserInteraction() {
        app.eventManager.notifyUserInteraction()
    }

    override fun onRepeatLastTimer() {
        app.eventManager.notifyUserInteraction()
        app.timerEngine.repeatLastCountdown()
    }

    override fun onOpenUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        val parsedUri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return
        val scheme = parsedUri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || parsedUri.host.isNullOrBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }
        app.eventManager.collapseToCompact()
    }

    override fun onCopyText(text: String, sourceLabel: String) {
        if (text.isBlank()) return
        val strings = islandStrings()
        val copied = app.systemHardwareController.copyToClipboard(
            label = sourceLabel.ifBlank { strings.hudQuickNoteLabel },
            text = text,
            recordInVault = false,
        )
        if (copied) {
            app.eventManager.showAdjustmentHud(
                kind = AdjustmentHudKind.VOLUME,
                levelPercent = 100,
                label = strings.hudClipCopied,
            )
        }
    }

    override fun onExecuteFullPanelTool(toolId: String) {
        app.eventManager.notifyUserInteraction()
        when (toolId) {
            FullPanelToolCatalog.TOOL_FOCUS -> onStartPomodoro()
            FullPanelToolCatalog.TOOL_TORCH -> onToggleFlashlight()
            FullPanelToolCatalog.TOOL_SOS -> onToggleTorchSos()
            FullPanelToolCatalog.TOOL_REC -> onToggleRecording()
            FullPanelToolCatalog.TOOL_CLIP_NOTE -> {
                val strings = islandStrings()
                val text = strings.hudQuickNoteLabel
                app.eventManager.recordClipVaultItem(
                    text = text,
                    sourceLabel = strings.hudQuickNoteLabel,
                    isOtp = false,
                    isQuickNote = true,
                )
                app.eventManager.showAdjustmentHud(
                    kind = AdjustmentHudKind.VOLUME,
                    levelPercent = 100,
                    label = strings.hudClipCopied,
                )
            }
            FullPanelToolCatalog.TOOL_DND -> onToggleDnd()
            FullPanelToolCatalog.TOOL_SETTINGS -> onOpenAppSettings()
            FullPanelToolCatalog.TOOL_COLLAPSE -> onCollapse()
        }
    }

    override fun onToggleFullPanelElement(elementKey: String, visible: Boolean) {
        app.eventManager.notifyUserInteraction()
        app.updatePreferences { prefs ->
            when (elementKey) {
                "header_count" -> prefs.copy(fullPanelShowHeaderCount = visible)
                "sub_tabs" -> prefs.copy(fullPanelShowSubTabs = visible)
                "event_switcher" -> prefs.copy(fullPanelShowEventSwitcher = visible)
                "pause_bar" -> prefs.copy(fullPanelShowPauseBar = visible)
                "timer_presets" -> prefs.copy(fullPanelShowTimerPresets = visible)
                "quick_tools" -> prefs.copy(fullPanelShowQuickTools = visible)
                else -> prefs
            }
        }
    }

    override fun onResetFullPanelDefaults() {
        app.eventManager.notifyUserInteraction()
        app.updatePreferences { prefs ->
            prefs.copy(
                fullPanelShowHeaderCount = true,
                fullPanelShowSubTabs = true,
                fullPanelShowEventSwitcher = true,
                fullPanelShowPauseBar = true,
                fullPanelShowTimerPresets = true,
                fullPanelShowQuickTools = true,
                fullPanelTimerPresetsSec = FullPanelToolCatalog.DEFAULT_TIMER_PRESETS_SEC,
                fullPanelQuickTools = FullPanelToolCatalog.DEFAULT_TOOLS,
            )
        }
    }

    private fun sendPendingIntentSafely(intent: PendingIntent): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val bgStartMode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                } else {
                    @Suppress("DEPRECATION")
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(bgStartMode)
                intent.send(app, 0, null, null, null, null, options.toBundle())
            } else {
                intent.send()
            }
        }.isSuccess
    }
}
