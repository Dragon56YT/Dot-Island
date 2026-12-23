package com.example.core.system

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.core.content.FileProvider
import com.example.core.engine.IslandEventManager
import com.example.domain.model.IslandEvent
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AudioRecordingEntry(
    val file: File,
    val displayName: String,
    val sizeKb: Long,
)

data class RecorderSnapshot(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitude: Float = 0f,
    val playingFilePath: String? = null,
    val savedFiles: List<AudioRecordingEntry> = emptyList(),
    val errorMessage: String? = null,
)

class InternalAudioRecorder(
    private val context: Context,
    private val eventManager: IslandEventManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activeFile: File? = null
    private var meterJob: Job? = null

    private val recordingsDir: File
        get() = File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }

    private val _snapshot = MutableStateFlow(RecorderSnapshot(savedFiles = loadSavedRecordings()))
    val snapshot: StateFlow<RecorderSnapshot> = _snapshot.asStateFlow()

    private fun svc() = AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    fun startRecording(): Boolean {
        if (!eventManager.preferences.value.enableAudioRecorderModule) {
            return false
        }
        if (!PermissionsChecker.snapshot(context).recordAudioGranted) {
            _snapshot.value = _snapshot.value.copy(errorMessage = svc().recMicRequired)
            return false
        }
        stopPlayback()
        if (_snapshot.value.isRecording) return true

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        var outFile = File(recordingsDir, "DOT_REC_$timestamp.m4a")
        var suffix = 1
        while (outFile.exists()) {
            outFile = File(recordingsDir, "DOT_REC_${timestamp}_$suffix.m4a")
            suffix++
        }

        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeFile = outFile
            _snapshot.value = _snapshot.value.copy(
                isRecording = true,
                isPaused = false,
                elapsedMs = 0L,
                amplitude = 0.1f,
                errorMessage = null,
            )
            publishRecordingEvent(autoExpand = true)
            startMeterLoop()
            true
        }.getOrElse { err ->
            runCatching { recorder?.release() }
            recorder = null
            outFile.delete()
            _snapshot.value = _snapshot.value.copy(errorMessage = err.localizedMessage ?: svc().recStartError)
            false
        }
    }

    fun togglePauseResume() {
        val cur = _snapshot.value
        val mr = recorder ?: return
        if (!cur.isRecording) return
        runCatching {
            if (cur.isPaused) {
                mr.resume()
                _snapshot.value = cur.copy(isPaused = false)
                startMeterLoop()
            } else {
                mr.pause()
                meterJob?.cancel()
                _snapshot.value = cur.copy(isPaused = true, amplitude = 0f)
            }
            publishRecordingEvent(autoExpand = false)
        }
    }

    fun stopRecording() {
        meterJob?.cancel()
        val failedStop = runCatching {
            recorder?.stop()
        }.isFailure
        runCatching {
            recorder?.release()
        }
        recorder = null
        val stoppedFile = activeFile
        activeFile = null
        if (stoppedFile != null && stoppedFile.exists() && (failedStop || stoppedFile.length() <= 0L)) {
            runCatching { stoppedFile.delete() }
        }
        _snapshot.value = _snapshot.value.copy(
            isRecording = false,
            isPaused = false,
            elapsedMs = 0L,
            amplitude = 0f,
            savedFiles = loadSavedRecordings(),
        )
        eventManager.removeEvent(INTERNAL_RECORDER_EVENT_ID)
    }

    fun togglePlayback(file: File) {
        if (_snapshot.value.playingFilePath == file.absolutePath) {
            stopPlayback()
            return
        }
        stopPlayback()
        if (!file.exists()) {
            _snapshot.value = _snapshot.value.copy(savedFiles = loadSavedRecordings())
            return
        }
        var createdPlayer: MediaPlayer? = null
        runCatching {
            val mp = MediaPlayer().also { createdPlayer = it }.apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener { stopPlayback() }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                start()
            }
            player = mp
            _snapshot.value = _snapshot.value.copy(playingFilePath = file.absolutePath)
        }.onFailure {
            if (createdPlayer != null && createdPlayer !== player) {
                runCatching { createdPlayer?.release() }
            }
            stopPlayback()
        }
    }

    fun stopPlayback() {
        val current = player
        player = null
        runCatching { current?.stop() }
        runCatching { current?.release() }
        _snapshot.value = _snapshot.value.copy(playingFilePath = null)
    }

    fun deleteRecording(file: File) {
        if (_snapshot.value.playingFilePath == file.absolutePath) stopPlayback()
        file.delete()
        _snapshot.value = _snapshot.value.copy(savedFiles = loadSavedRecordings())
    }

    fun shareRecording(file: File): Boolean {
        if (!file.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, file.nameWithoutExtension).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun startMeterLoop() {
        meterJob?.cancel()
        meterJob = scope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(120L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastTick).coerceAtLeast(0L)
                lastTick = now

                val cur = _snapshot.value
                if (!cur.isRecording || cur.isPaused) break

                val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (rawAmp / 16000f).coerceIn(0.05f, 1f)
                val nextElapsed = cur.elapsedMs + delta
                _snapshot.value = cur.copy(elapsedMs = nextElapsed, amplitude = normalized)
                publishRecordingEvent(autoExpand = false)
            }
        }
    }

    private fun publishRecordingEvent(autoExpand: Boolean) {
        val cur = _snapshot.value
        if (!cur.isRecording) return
        val strings = svc()
        eventManager.upsertEvent(
            IslandEvent.RecordingEvent(
                id = INTERNAL_RECORDER_EVENT_ID,
                label = if (cur.isPaused) strings.recPausedLabel else strings.recActiveLabel,
                elapsedMs = cur.elapsedMs,
                isRecording = cur.isRecording,
                isPaused = cur.isPaused,
                amplitude = cur.amplitude,
                isPersistent = true,
            ),
            autoExpandIfAllowed = autoExpand,
        )
    }

    private fun loadSavedRecordings(): List<AudioRecordingEntry> {
        return recordingsDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && it.extension.equals("m4a", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                AudioRecordingEntry(
                    file = it,
                    displayName = it.nameWithoutExtension,
                    sizeKb = (it.length() / 1024L).coerceAtLeast(1L),
                )
            }
            ?: emptyList()
    }

    companion object {
        const val INTERNAL_RECORDER_EVENT_ID = "internal_audio_recorder"
    }
}
