package com.example.core.system

import android.content.Context
import android.media.audiofx.Visualizer
import com.example.core.engine.IslandEventManager
import kotlin.math.hypot
import kotlin.math.ln

/**
 * Captura FFT en tiempo real de la salida de audio activa (sesión 0) cuando
 * el permiso RECORD_AUDIO está concedido y hay música reproduciéndose.
 * Si el dispositivo restringe la sesión 0 o falta el permiso, falla de forma segura
 * dejando el visualizador en modo fallback sin crashear.
 */
class MediaAudioVisualizerMonitor(
    private val context: Context,
    private val eventManager: IslandEventManager,
) {
    private val stateLock = Any()
    private var visualizer: Visualizer? = null
    private val smoothedBands = FloatArray(BAND_COUNT)
    private val lastEmittedBands = FloatArray(BAND_COUNT)
    private var hasEmittedBands = false
    @Volatile
    private var isActive = false

    fun syncPlaybackState(
        isPlaying: Boolean,
        isScreenInteractive: Boolean,
        enabledInPrefs: Boolean,
    ) {
        val canCapture = isPlaying &&
            isScreenInteractive &&
            enabledInPrefs &&
            PermissionsChecker.snapshot(context).recordAudioGranted

        if (canCapture) {
            startIfNeeded()
        } else {
            stop()
        }
    }

    private fun startIfNeeded() {
        synchronized(stateLock) {
            if (isActive && visualizer != null) return
            stop()
            val created = runCatching {
                val captureSize = computeSafeCaptureSize(Visualizer.getCaptureSizeRange())
                val captureRate = computeSafeCaptureRate(Visualizer.getMaxCaptureRate())
                val instance = Visualizer(0)
                runCatching {
                    instance.captureSize = captureSize
                    instance.setDataCaptureListener(
                        object : Visualizer.OnDataCaptureListener {
                            override fun onWaveFormDataCapture(
                                v: Visualizer?,
                                waveform: ByteArray?,
                                samplingRate: Int,
                            ) = Unit

                            override fun onFftDataCapture(
                                v: Visualizer?,
                                fft: ByteArray?,
                                samplingRate: Int,
                            ) {
                                if (isActive && fft != null && fft.size >= 16) {
                                    publishBands(fft)
                                }
                            }
                        },
                        captureRate,
                        false,
                        true,
                    )
                    instance.enabled = true
                    instance
                }.onFailure {
                    runCatching { instance.release() }
                }.getOrNull()
            }.getOrNull()

            if (created != null) {
                visualizer = created
                isActive = true
            } else {
                isActive = false
                eventManager.updateAudioVisualizerBands(emptyList())
            }
        }
    }

    private fun publishBands(fft: ByteArray) {
        val out = synchronized(stateLock) {
            if (!isActive) return
            val bins = fft.size / 2
            if (bins < BAND_COUNT) return
            var changed = !hasEmittedBands
            for (b in 0 until BAND_COUNT) {
                val start = BAND_START_EDGES[b].coerceIn(1, bins - 1)
                val rawEnd = if (b == BAND_COUNT - 1) bins else BAND_START_EDGES[b + 1]
                val end = rawEnd.coerceIn(start + 1, bins)
                var sumMag = 0f
                var count = 0
                for (k in start until end) {
                    val real = fft[2 * k].toFloat()
                    val imag = fft[2 * k + 1].toFloat()
                    sumMag += hypot(real, imag)
                    count++
                }
                val avgMag = if (count > 0) sumMag / count else 0f
                val normalized = (ln(1f + avgMag) / 4.8f).coerceIn(0.08f, 1.0f)
                val prev = smoothedBands[b]
                val smooth = if (normalized > prev) {
                    prev * 0.35f + normalized * 0.65f
                } else {
                    prev * 0.68f + normalized * 0.32f
                }
                smoothedBands[b] = smooth
                if (!changed && kotlin.math.abs(smooth - lastEmittedBands[b]) >= DEADBAND_DELTA) {
                    changed = true
                }
            }
            if (!changed) return
            hasEmittedBands = true
            val list = ArrayList<Float>(BAND_COUNT)
            for (b in 0 until BAND_COUNT) {
                val v = smoothedBands[b]
                lastEmittedBands[b] = v
                list.add(v)
            }
            list
        }
        if (isActive) {
            eventManager.updateAudioVisualizerBands(out)
        }
    }

    fun stop() {
        synchronized(stateLock) {
            isActive = false
            visualizer?.let { v ->
                runCatching { v.enabled = false }
                runCatching { v.release() }
            }
            visualizer = null
            smoothedBands.fill(0f)
            lastEmittedBands.fill(0f)
            hasEmittedBands = false
            if (eventManager.audioVisualizerBandsFlow.value.isNotEmpty()) {
                eventManager.updateAudioVisualizerBands(emptyList())
            }
        }
    }

    companion object {
        const val BAND_COUNT = 6
        private const val DEADBAND_DELTA = 0.015f
        private val BAND_START_EDGES = intArrayOf(1, 2, 4, 8, 16, 28)

        internal fun computeSafeCaptureSize(range: IntArray): Int {
            if (range.isEmpty()) return 256
            val rawMin = range[0]
            val rawMax = if (range.size > 1) range[1] else rawMin
            val lo = minOf(rawMin, rawMax).coerceAtLeast(64)
            val hi = maxOf(rawMin, rawMax).coerceAtLeast(lo)
            return 256.coerceIn(lo, hi)
        }

        internal fun computeSafeCaptureRate(maxRate: Int): Int {
            val safeMax = maxRate.coerceAtLeast(1_000)
            return (safeMax / 2).coerceIn(1_000, 12_000)
        }
    }
}
