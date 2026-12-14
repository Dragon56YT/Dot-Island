package com.example.core.system

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.core.engine.IslandEventManager
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.TimedLyricLine
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

open class MediaSessionMonitor(
    private val context: Context,
    private val eventManager: IslandEventManager,
    private val outputInfoProvider: (() -> Pair<String?, Int?>)? = null,
    private val onPlaybackActiveChanged: ((Boolean) -> Unit)? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent = ComponentName(context, DotNotificationListenerService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeController: MediaController? = null
    private var progressTickerJob: Job? = null
    private var tickerContextObserverJob: Job? = null
    private var isStarted = false
    private var cachedArtKey: String? = null
    private var cachedScaledArt: Bitmap? = null
    private var cachedArtAccentArgb: Int? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentMedia(autoExpand = true)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentMedia(autoExpand = state?.state == PlaybackState.STATE_PLAYING)
        }

        override fun onQueueChanged(queue: MutableList<android.media.session.MediaSession.QueueItem>?) {
            publishCurrentMedia(autoExpand = false)
        }

        override fun onSessionDestroyed() {
            activeController?.unregisterCallback(this)
            activeController = null
            cachedArtKey = null
            cachedScaledArt = null
            cachedArtAccentArgb = null
            progressTickerJob?.cancel()
            onPlaybackActiveChanged?.invoke(false)
            eventManager.removeEvent(REAL_MEDIA_EVENT_ID)
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachToBestController(controllers)
        }

    fun start() {
        if (isStarted) return
        val manager = mediaSessionManager ?: return
        if (!PermissionsChecker.snapshot(context).notificationListenerGranted) return
        if (!eventManager.preferences.value.enableMediaModule) return
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent, mainHandler)
            val initial = manager.getActiveSessions(listenerComponent)
            attachToBestController(initial)
            startTickerContextObserver()
            isStarted = true
        }
    }

    private fun startTickerContextObserver() {
        if (tickerContextObserverJob?.isActive == true) return
        tickerContextObserverJob = scope.launch {
            eventManager.state
                .map { it.isScreenInteractive to (it.stage != IslandStage.COMPACT) }
                .distinctUntilChanged()
                .collect { (interactive, isExpanded) ->
                    val ctrl = activeController
                    if (interactive && isExpanded && ctrl?.playbackState?.state == PlaybackState.STATE_PLAYING) {
                        val durationMs = (ctrl.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
                        if (durationMs > 0L) {
                            syncSinglePositionSnapshot(ctrl, durationMs, checkOutputDevice = true)
                            ensureProgressTicker(durationMs)
                        }
                    } else {
                        progressTickerJob?.cancel()
                        progressTickerJob = null
                    }
                }
        }
    }

    fun refreshIfPermitted() {
        if (!PermissionsChecker.snapshot(context).notificationListenerGranted ||
            !eventManager.preferences.value.enableMediaModule
        ) {
            stop()
            return
        }
        if (!isStarted) {
            start()
        } else {
            runCatching {
                val sessions = mediaSessionManager?.getActiveSessions(listenerComponent)
                attachToBestController(sessions)
            }
        }
    }

    fun stop() {
        if (!isStarted) return
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        cachedArtKey = null
        cachedScaledArt = null
        cachedArtAccentArgb = null
        tickerContextObserverJob?.cancel()
        tickerContextObserverJob = null
        progressTickerJob?.cancel()
        progressTickerJob = null
        onPlaybackActiveChanged?.invoke(false)
        isStarted = false
        eventManager.removeEvent(REAL_MEDIA_EVENT_ID)
    }

    private fun attachToBestController(controllers: List<MediaController>?) {
        val list = controllers.orEmpty().filter { it.packageName != context.packageName }
        val chosen = list.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: list.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_BUFFERING
        }

        if (chosen == null) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = null
            cachedArtKey = null
            cachedScaledArt = null
            cachedArtAccentArgb = null
            progressTickerJob?.cancel()
            onPlaybackActiveChanged?.invoke(false)
            eventManager.removeEvent(REAL_MEDIA_EVENT_ID)
            return
        }

        if (activeController?.sessionToken != chosen.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = chosen
            chosen.registerCallback(controllerCallback, mainHandler)
            publishCurrentMedia(autoExpand = chosen.playbackState?.state == PlaybackState.STATE_PLAYING)
        } else {
            publishCurrentMedia(autoExpand = false)
        }
    }

    private fun publishCurrentMedia(autoExpand: Boolean) {
        if (!eventManager.preferences.value.enableMediaModule) {
            eventManager.removeEvent(REAL_MEDIA_EVENT_ID)
            return
        }
        val controller = activeController ?: return
        val playback = controller.playbackState
        val stateCode = playback?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_STOPPED ||
            stateCode == PlaybackState.STATE_NONE ||
            stateCode == PlaybackState.STATE_ERROR
        ) {
            progressTickerJob?.cancel()
            onPlaybackActiveChanged?.invoke(false)
            eventManager.removeEvent(REAL_MEDIA_EVENT_ID)
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service.mediaFallbackTitle
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val validRawArt = rawArt?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        val artKey = if (validRawArt != null) {
            "${controller.packageName}|$title|$artist|$album|${validRawArt.width}x${validRawArt.height}|${validRawArt.generationId}"
        } else {
            null
        }
        val scaledArt = when {
            validRawArt == null -> {
                cachedArtKey = null
                cachedScaledArt = null
                cachedArtAccentArgb = null
                null
            }
            artKey == cachedArtKey && cachedScaledArt?.isRecycled == false -> cachedScaledArt
            else -> scaleArt(validRawArt)?.also {
                cachedArtKey = artKey
                cachedScaledArt = it
                cachedArtAccentArgb = extractDominantAccentArgb(it)
            }
        }

        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING
        onPlaybackActiveChanged?.invoke(isPlaying)
        val positionMs = computeEstimatedPosition(playback, durationMs)
        val (outputName, outputBat) = if (eventManager.preferences.value.showBluetoothAudioBattery) {
            outputInfoProvider?.invoke() ?: (null to null)
        } else {
            null to null
        }

        val lyricsBundle = extractLyricsBundle(metadata, title, artist, album, positionMs)
        val isFavorite = extractIsFavorite(metadata, playback)
        val queueItems = runCatching { controller.queue }.getOrNull().orEmpty()
        val queueTitle = runCatching { controller.queueTitle?.toString()?.trim()?.takeIf { it.isNotBlank() } }.getOrNull()
        val queueCount = queueItems.size

        eventManager.upsertEvent(
            IslandEvent.MediaEvent(
                id = REAL_MEDIA_EVENT_ID,
                title = title,
                artist = artist,
                album = album,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                packageName = controller.packageName,
                albumArt = scaledArt,
                albumAccentArgb = cachedArtAccentArgb,
                outputDeviceName = outputName,
                outputBatteryPercent = outputBat,
                lyricsLine = lyricsBundle.activeLine,
                lyricsLines = lyricsBundle.timedLines,
                fullLyricsText = lyricsBundle.fullText,
                hasSyncedLyrics = lyricsBundle.hasSyncedTimestamps,
                isFavorite = isFavorite,
                queueTitle = queueTitle,
                queueCount = queueCount,
                contentIntent = controller.sessionActivity,
                isPersistent = true,
                isDemo = false,
            ),
            autoExpandIfAllowed = autoExpand,
        )

        progressTickerJob?.cancel()
        progressTickerJob = null
        val curState = eventManager.state.value
        if (isPlaying && durationMs > 0L && curState.isScreenInteractive && curState.stage != IslandStage.COMPACT) {
            ensureProgressTicker(durationMs)
        }
    }

    private fun ensureProgressTicker(durationMs: Long) {
        if (progressTickerJob?.isActive == true) return
        progressTickerJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                delay(1000L)
                val curState = eventManager.state.value
                if (!curState.isScreenInteractive || curState.stage == IslandStage.COMPACT) break
                val ctrl = activeController ?: break
                val pb = ctrl.playbackState ?: break
                if (pb.state != PlaybackState.STATE_PLAYING) break
                tickCount++
                val checkOutput = (tickCount % OUTPUT_DEVICE_SYNC_TICKS) == 0
                if (!syncSinglePositionSnapshot(ctrl, durationMs, checkOutputDevice = checkOutput)) {
                    break
                }
            }
        }
    }

    private fun syncSinglePositionSnapshot(
        ctrl: MediaController,
        durationMs: Long,
        checkOutputDevice: Boolean,
    ): Boolean {
        val pb = ctrl.playbackState ?: return false
        val existing = eventManager.state.value.activeEvents
            .firstOrNull { it.id == REAL_MEDIA_EVENT_ID } as? IslandEvent.MediaEvent
            ?: return false
        val currentPos = computeEstimatedPosition(pb, durationMs)
        val (liveOutName, liveOutBat) = if (checkOutputDevice) {
            if (eventManager.preferences.value.showBluetoothAudioBattery) {
                outputInfoProvider?.invoke() ?: (null to null)
            } else {
                null to null
            }
        } else {
            existing.outputDeviceName to existing.outputBatteryPercent
        }
        val nextActiveLine = if (existing.hasSyncedLyrics && existing.lyricsLines.isNotEmpty()) {
            LyricsParser.windowAroundPosition(
                lines = existing.lyricsLines,
                positionMs = currentPos,
                hasSyncedTimestamps = true,
            ).currentLine ?: existing.lyricsLine
        } else {
            existing.lyricsLine
        }
        if (kotlin.math.abs(currentPos - existing.positionMs) >= 500L ||
            liveOutName != existing.outputDeviceName ||
            liveOutBat != existing.outputBatteryPercent ||
            nextActiveLine != existing.lyricsLine
        ) {
            eventManager.upsertEvent(
                existing.copy(
                    positionMs = currentPos,
                    outputDeviceName = liveOutName,
                    outputBatteryPercent = liveOutBat,
                    lyricsLine = nextActiveLine,
                ),
                autoExpandIfAllowed = false,
            )
        }
        return true
    }

    private fun computeEstimatedPosition(state: PlaybackState?, durationMs: Long): Long {
        if (state == null) return 0L
        val basePos = state.position.coerceAtLeast(0L)
        val estimated = if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
            basePos + (elapsed * state.playbackSpeed).toLong()
        } else {
            basePos
        }
        return if (durationMs > 0L) estimated.coerceIn(0L, durationMs) else estimated
    }

    internal fun scaleArt(src: Bitmap): Bitmap? {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return null
        val target = 128
        val soft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
            runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return null
        } else {
            src
        }
        return runCatching {
            if (soft.width <= target && soft.height <= target) {
                val out = Bitmap.createBitmap(soft.width, soft.height, Bitmap.Config.ARGB_8888)
                Canvas(out).drawBitmap(soft, 0f, 0f, null)
                out
            } else {
                Bitmap.createScaledBitmap(soft, target, target, true)
            }
        }.getOrNull()
    }

    internal fun extractDominantAccentArgb(bitmap: Bitmap): Int? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) return null
        return runCatching {
            val stepX = (bitmap.width / 8).coerceAtLeast(1)
            val stepY = (bitmap.height / 8).coerceAtLeast(1)
            var bestScore = -1f
            var bestHsv: FloatArray? = null
            val hsv = FloatArray(3)
            var x = 0
            while (x < bitmap.width) {
                var y = 0
                while (y < bitmap.height) {
                    val px = bitmap.getPixel(x, y)
                    if (AndroidColor.alpha(px) >= 160) {
                        AndroidColor.colorToHSV(px, hsv)
                        val sat = hsv[1]
                        val valLuma = hsv[2]
                        if (valLuma > 0.2f && sat > 0.18f) {
                            val score = sat * 1.4f + valLuma * 0.6f
                            if (score > bestScore) {
                                bestScore = score
                                bestHsv = hsv.clone()
                            }
                        }
                    }
                    y += stepY
                }
                x += stepX
            }
            val chosen = bestHsv ?: return@runCatching null
            chosen[1] = chosen[1].coerceIn(0.45f, 0.92f)
            chosen[2] = chosen[2].coerceIn(0.62f, 0.96f)
            AndroidColor.HSVToColor(255, chosen)
        }.getOrNull()
    }

    fun togglePlayPause() {
        val controller = activeController
        if (controller != null) {
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
        } else {
            eventManager.toggleDemoMediaPlayback()
        }
    }

    open fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    open fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun skipRelative(direction: Int) {
        if (direction < 0) skipNext() else skipPrevious()
    }

    fun toggleFavorite() {
        val controller = activeController
        if (controller == null) {
            eventManager.toggleDemoMediaFavorite()
            return
        }
        val favAction = findFavoriteCustomAction(controller.playbackState)
        if (favAction != null) {
            runCatching {
                controller.transportControls.sendCustomAction(favAction, favAction.extras)
            }
            return
        }
        val currentFav = extractIsFavorite(controller.metadata, controller.playbackState)
        runCatching {
            val ratingStyle = controller.ratingType
            val nextRating = when (ratingStyle) {
                Rating.RATING_THUMB_UP_DOWN -> Rating.newThumbRating(!currentFav)
                else -> Rating.newHeartRating(!currentFav)
            }
            controller.transportControls.setRating(nextRating)
        }
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs)
    }

    fun seekToFraction(fraction: Float) {
        val controller = activeController
        if (controller != null) {
            val durationMs = controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            if (durationMs > 0L) {
                controller.transportControls.seekTo((durationMs * fraction.coerceIn(0f, 1f)).toLong())
            }
        } else {
            eventManager.seekDemoMedia(fraction)
        }
    }

    private data class ExtractedLyricsBundle(
        val activeLine: String? = null,
        val timedLines: List<TimedLyricLine> = emptyList(),
        val fullText: String? = null,
        val hasSyncedTimestamps: Boolean = false,
    )

    private fun extractLyricsBundle(
        metadata: MediaMetadata?,
        title: String,
        artist: String,
        album: String,
        positionMs: Long,
    ): ExtractedLyricsBundle {
        if (metadata == null) return ExtractedLyricsBundle()
        val rawLyrics = listOfNotNull(
            runCatching { metadata.getString("android.media.metadata.LYRICS") }.getOrNull(),
            runCatching { metadata.getString("com.spotify.music.lyrics") }.getOrNull(),
            runCatching { metadata.getString("android.media.metadata.DISPLAY_DESCRIPTION") }.getOrNull(),
            runCatching { metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) }.getOrNull(),
        )
            .map { it.trim() }
            .firstOrNull { candidate ->
                candidate.length >= 3 &&
                    !candidate.equals(title, ignoreCase = true) &&
                    !candidate.equals(artist, ignoreCase = true) &&
                    !candidate.equals(album, ignoreCase = true)
            } ?: return ExtractedLyricsBundle()

        val parsedLines = LyricsParser.extractTimedLines(rawLyrics)
        val hasSynced = LyricsParser.isTimedFormat(parsedLines)
        val currentWindowLine = LyricsParser.windowAroundPosition(
            lines = parsedLines,
            positionMs = positionMs,
            hasSyncedTimestamps = hasSynced,
        ).currentLine
        val cleanFull = parsedLines.joinToString("\n") { it.text }.ifBlank { rawLyrics }
        return ExtractedLyricsBundle(
            activeLine = currentWindowLine ?: cleanFull.lineSequence().firstOrNull()?.take(140),
            timedLines = parsedLines,
            fullText = cleanFull,
            hasSyncedTimestamps = hasSynced,
        )
    }

    private fun extractIsFavorite(metadata: MediaMetadata?, playback: PlaybackState?): Boolean {
        val userRating = runCatching { metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING) }.getOrNull()
        if (userRating != null && (userRating.hasHeart() || userRating.isThumbUp)) {
            return true
        }
        val favAction = findFavoriteCustomAction(playback)
        if (favAction != null) {
            val name = "${favAction.action} ${favAction.name}".lowercase()
            if (name.contains("unlike") || name.contains("remove") || name.contains("added") || name.contains("saved")) {
                return true
            }
        }
        return false
    }

    private fun findFavoriteCustomAction(playback: PlaybackState?): PlaybackState.CustomAction? {
        return playback?.customActions?.firstOrNull { act ->
            val combined = "${act.action} ${act.name}".lowercase()
            combined.contains("heart") ||
                combined.contains("like") ||
                combined.contains("fav") ||
                combined.contains("love")
        }
    }

    companion object {
        const val REAL_MEDIA_EVENT_ID = "real_media_session"
        private const val OUTPUT_DEVICE_SYNC_TICKS = 15
    }
}
