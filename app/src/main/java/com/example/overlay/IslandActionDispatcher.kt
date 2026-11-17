package com.example.overlay

import com.example.DotIslandApplication
import com.example.domain.model.IslandEvent
import com.example.ui.island.IslandActionCallbacks

class IslandActionDispatcher(
    private val app: DotIslandApplication,
) : IslandActionCallbacks {

    override fun onTap() = app.eventManager.onIslandTap()

    override fun onLongPress() = app.eventManager.onIslandLongPress()

    override fun onCollapse() = app.eventManager.collapseToCompact()

    override fun onSelectEvent(eventId: String) = app.eventManager.selectEvent(eventId)

    override fun onCycleNextEvent() = app.eventManager.cycleNextEvent()

    override fun onCyclePreviousEvent() = app.eventManager.cyclePreviousEvent()

    override fun onExpandNextStage() = app.eventManager.expandOneStep()

    override fun onMuteNotificationApp(packageName: String) = app.eventManager.muteNotificationPackage(packageName)

    override fun onDismissEvent(eventId: String) = app.eventManager.removeEvent(eventId)

    override fun onOpenEventApp(event: IslandEvent) = app.eventManager.launchEventIntent(event)

    override fun onMediaPlayPause() = app.mediaSessionMonitor.togglePlayPause()

    override fun onMediaNext() = app.mediaSessionMonitor.skipNext()

    override fun onMediaPrevious() = app.mediaSessionMonitor.skipPrevious()

    override fun onMediaSeekFraction(fraction: Float) = app.mediaSessionMonitor.seekToFraction(fraction)

    override fun onTriggerNotificationAction(eventId: String, action: com.example.domain.model.NotificationActionItem) {
        runCatching { action.actionIntent.send() }
        app.eventManager.removeEvent(eventId)
    }

    override fun onToggleFlashlight() {
        app.systemHardwareController.toggleFlashlight()
    }

    override fun onCallAnswer(event: IslandEvent.CallEvent) {
        if (event.isDemo) {
            app.eventManager.answerDemoCall()
        } else {
            val sent = event.answerIntent?.let { runCatching { it.send() }.isSuccess } ?: false
            if (!sent) {
                app.eventManager.launchEventIntent(event)
            }
        }
    }

    override fun onCallEnd(event: IslandEvent.CallEvent) {
        if (event.isDemo) {
            app.eventManager.removeEvent(event.id)
        } else {
            val sent = event.declineOrEndIntent?.let { runCatching { it.send() }.isSuccess } ?: false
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
                event.externalToggleIntent?.let { runCatching { it.send() } }
            }
            else -> app.timerEngine.togglePauseResume()
        }
    }

    override fun onTimerStop(event: IslandEvent.TimerEvent) {
        when {
            event.isDemo -> app.eventManager.removeEvent(event.id)
            event.isExternal -> {
                event.externalCancelIntent?.let { runCatching { it.send() } }
                app.eventManager.removeEvent(event.id)
            }
            else -> app.timerEngine.stopAndClear()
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
}
