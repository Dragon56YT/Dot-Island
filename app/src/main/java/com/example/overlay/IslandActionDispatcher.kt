package com.example.overlay

import android.app.ActivityOptions
import android.app.PendingIntent
import android.os.Build
import com.example.DotIslandApplication
import com.example.core.system.DotNotificationListenerService
import com.example.domain.model.IslandEvent
import com.example.ui.island.IslandActionCallbacks

class IslandActionDispatcher(
    private val app: DotIslandApplication,
) : IslandActionCallbacks {

    override fun onTap() = app.eventManager.onIslandTap()

    override fun onLongPress() = app.eventManager.onIslandLongPress()

    override fun onCollapse() = app.eventManager.collapseToCompact()

    override fun onSelectEvent(eventId: String) = app.eventManager.selectEvent(eventId, pinByUser = true)

    override fun onCycleNextEvent() = app.eventManager.cycleNextEvent()

    override fun onCyclePreviousEvent() = app.eventManager.cyclePreviousEvent()

    override fun onExpandNextStage() = app.eventManager.expandOneStep()

    override fun onMuteNotificationApp(packageName: String) = app.eventManager.muteNotificationPackage(packageName)

    override fun onDismissEvent(eventId: String) {
        val target = app.eventManager.state.value.activeEvents.firstOrNull { it.id == eventId }
        if (target is IslandEvent.NotificationEvent && target.sbnKey != null) {
            DotNotificationListenerService.dismissSystemNotification(target.sbnKey)
        }
        app.eventManager.removeEvent(eventId)
    }

    override fun onOpenEventApp(event: IslandEvent) = app.eventManager.launchEventIntent(event)

    override fun onMediaPlayPause() = app.mediaSessionMonitor.togglePlayPause()

    override fun onMediaNext() = app.mediaSessionMonitor.skipNext()

    override fun onMediaPrevious() = app.mediaSessionMonitor.skipPrevious()

    override fun onMediaSeekFraction(fraction: Float) = app.mediaSessionMonitor.seekToFraction(fraction)

    override fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem) {
        sendPendingIntentSafely(action.actionIntent)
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
            else -> app.timerEngine.togglePauseResume()
        }
    }

    override fun onTimerStop(event: IslandEvent.TimerEvent) {
        when {
            event.isDemo -> app.eventManager.removeEvent(event.id)
            event.isExternal -> {
                event.externalCancelIntent?.let { sendPendingIntentSafely(it) }
                app.eventManager.removeEvent(event.id)
            }
            else -> app.timerEngine.stopAndClear()
        }
    }

    override fun onTimerAddMinute(event: IslandEvent.TimerEvent) {
        when {
            event.isDemo -> app.eventManager.addTimeToDemoTimer(60L)
            !event.isExternal && !event.isStopwatch -> app.timerEngine.addTimeSeconds(60L)
        }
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

    private fun sendPendingIntentSafely(intent: PendingIntent): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                intent.send(app, 0, null, null, null, null, options.toBundle())
            } else {
                intent.send()
            }
        }.isSuccess
    }
}
