package com.example.core.system

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.reflect.Proxy
import kotlin.math.roundToInt

/**
 * Integración con la Glyph Interface oficial de Nothing Phone (3a) ("24111") mediante
 * reflexión segura sobre com.nothing.ketchum (GlyphManager, Common.is24111, Glyph.Code_24111,
 * buildChannelA/B/C y displayProgress), con soporte de patrones diferenciados por contexto
 * (llamadas, apps/contactos VIP y entregas) y degradación segura sin ROM Nothing.
 */
class GlyphSyncController(private val context: Context) {

    enum class GlyphPattern {
        CALL_RING,
        MESSAGE_PULSE,
        TIMER_TICK,
        RECORDING_PING,
        SYSTEM_CHIME,
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val ketchumAvailable: Boolean by lazy {
        runCatching {
            Class.forName("com.nothing.ketchum.GlyphManager")
            true
        }.getOrDefault(false)
    }

    @Volatile
    private var glyphManagerInstance: Any? = null

    @Volatile
    private var sessionOpened: Boolean = false

    @Volatile
    private var initPending: Boolean = false

    @Volatile
    private var lastSyncedProgressPct: Int = -1

    @Volatile
    private var lastProgressSyncAtMs: Long = 0L

    @Volatile
    private var essentialPulseActive: Boolean = false

    @Volatile
    private var essentialPulseStyle: GlyphPatternStyle = GlyphPatternStyle.DOUBLE_BLINK

    @Volatile
    private var essentialPulseIntensity: Float = 0.85f

    private val glyphScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var essentialPulseJob: Job? = null
    private var patternSequenceJob: Job? = null

    fun isNothingGlyphRuntimeSupported(): Boolean {
        val isPhone3aBySdk = runCatching {
            val commonClass = Class.forName("com.nothing.ketchum.Common")
            commonClass.getMethod("is24111").invoke(null) as? Boolean ?: false
        }.getOrDefault(false)
        val brand = Build.BRAND.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        return isPhone3aBySdk ||
            ketchumAvailable ||
            brand.contains("nothing", ignoreCase = true) ||
            manufacturer.contains("nothing", ignoreCase = true) ||
            model.contains("A059", ignoreCase = true) ||
            model.contains("24111", ignoreCase = true)
    }

    fun resolvePatternForEvent(
        event: IslandEvent,
        prefs: IslandPreferences,
    ): Pair<GlyphPatternStyle, Float> = when (event) {
        is IslandEvent.CallEvent -> {
            val perApp = prefs.glyphPatternForPackage(event.packageName)
            (perApp ?: prefs.glyphCallPattern) to prefs.glyphCallIntensity.coerceIn(0.25f, 1.0f)
        }
        is IslandEvent.NotificationEvent -> {
            val perApp = prefs.glyphPatternForPackage(event.packageName)
            when {
                perApp != null -> perApp to prefs.glyphVipIntensity.coerceIn(0.25f, 1.0f)
                event.isEssential -> prefs.glyphVipPattern to prefs.glyphVipIntensity.coerceIn(0.25f, 1.0f)
                else -> GlyphPatternStyle.PULSE to 0.55f
            }
        }
        is IslandEvent.LiveActivityEvent -> {
            val perApp = prefs.glyphPatternForPackage(event.packageName)
            when {
                perApp != null -> perApp to prefs.glyphDeliveryIntensity.coerceIn(0.25f, 1.0f)
                event.kind == LiveActivityKind.DELIVERY ->
                    prefs.glyphDeliveryPattern to prefs.glyphDeliveryIntensity.coerceIn(0.25f, 1.0f)
                else -> GlyphPatternStyle.BREATHING to 0.6f
            }
        }
        is IslandEvent.TimerEvent ->
            prefs.glyphDeliveryPattern to prefs.glyphDeliveryIntensity.coerceIn(0.25f, 1.0f)
        is IslandEvent.SystemExtraEvent ->
            if (event.kind == com.example.domain.model.SystemExtraKind.DOWNLOAD) {
                prefs.glyphDeliveryPattern to prefs.glyphDeliveryIntensity.coerceIn(0.25f, 1.0f)
            } else {
                GlyphPatternStyle.PULSE to 0.5f
            }
        is IslandEvent.RecordingEvent -> GlyphPatternStyle.BREATHING to 0.5f
        else -> GlyphPatternStyle.PULSE to 0.5f
    }

    fun syncOnEvent(
        event: IslandEvent,
        prefs: IslandPreferences,
        visualState: IslandState,
        onVisualPulse: () -> Unit,
    ) {
        if (!visualState.isScreenInteractive && event.category != IslandEventCategory.CALL) return
        if (visualState.stage != IslandStage.FULL_PANEL || event.category == IslandEventCategory.CALL) {
            onVisualPulse()
        }
        val (style, intensity) = resolvePatternForEvent(event, prefs)
        triggerGlyphPattern(
            style = style,
            intensity = intensity,
            hapticsEnabled = prefs.enableHaptics,
            onVisualPulse = null,
        )
    }

    fun syncOnEvent(
        category: IslandEventCategory,
        hapticsEnabled: Boolean,
        visualState: IslandState,
        onVisualPulse: () -> Unit,
    ) {
        if (!visualState.isScreenInteractive && category != IslandEventCategory.CALL) return

        val (style, intensity) = when (category) {
            IslandEventCategory.CALL -> GlyphPatternStyle.STROBE to 1.0f
            IslandEventCategory.NOTIFICATION -> GlyphPatternStyle.PULSE to 0.7f
            IslandEventCategory.TIMER -> GlyphPatternStyle.DOUBLE_BLINK to 0.75f
            IslandEventCategory.RECORDING -> GlyphPatternStyle.BREATHING to 0.5f
            IslandEventCategory.LIVE_ACTIVITY -> GlyphPatternStyle.WAVE to 0.7f
            else -> GlyphPatternStyle.PULSE to 0.55f
        }

        if (visualState.stage != IslandStage.FULL_PANEL || category == IslandEventCategory.CALL) {
            onVisualPulse()
        }

        triggerGlyphPattern(
            style = style,
            intensity = intensity,
            hapticsEnabled = hapticsEnabled,
            onVisualPulse = null,
        )
    }

    fun triggerGlyphPattern(
        style: GlyphPatternStyle,
        intensity: Float,
        hapticsEnabled: Boolean,
        onVisualPulse: (() -> Unit)? = null,
    ) {
        val clampedIntensity = intensity.coerceIn(0.25f, 1.0f)
        onVisualPulse?.invoke()

        if (ketchumAvailable) {
            patternSequenceJob?.cancel()
            patternSequenceJob = glyphScope.launch {
                runKetchumPatternSequence(style)
            }
        }

        if (hapticsEnabled) {
            vibrateStyle(style, clampedIntensity)
        }
    }

    fun syncProgress(progressFraction: Float, force: Boolean = false) {
        val pct = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
        val now = System.currentTimeMillis()
        if (!force && pct == lastSyncedProgressPct && now - lastProgressSyncAtMs < 1500L) return
        if (!force && kotlin.math.abs(pct - lastSyncedProgressPct) < 2 && now - lastProgressSyncAtMs < 900L) return
        if (!ketchumAvailable) {
            lastSyncedProgressPct = pct
            lastProgressSyncAtMs = now
            return
        }
        runCatching {
            val manager = ensureInitializedAndOpened() ?: return
            if (!sessionOpened) return
            val builder = manager.javaClass.methods
                .firstOrNull { it.name == "getGlyphFrameBuilder" }
                ?.invoke(manager) ?: return
            builder.javaClass.methods.firstOrNull { it.name == "buildChannelC" }?.invoke(builder)
                ?: builder.javaClass.methods.firstOrNull { it.name == "buildChannelB" }?.invoke(builder)
            val frame = builder.javaClass.getMethod("build").invoke(builder) ?: return
            val displayProgress = manager.javaClass.methods.firstOrNull {
                it.name == "displayProgress" && it.parameterTypes.size >= 2
            } ?: return
            if (displayProgress.parameterTypes.size == 2) {
                displayProgress.invoke(manager, frame, pct)
            } else {
                displayProgress.invoke(manager, frame, pct, false)
            }
            lastSyncedProgressPct = pct
            lastProgressSyncAtMs = now
        }
    }

    fun clearProgress() {
        if (lastSyncedProgressPct == -1) return
        lastSyncedProgressPct = -1
        lastProgressSyncAtMs = 0L
        if (!ketchumAvailable || !sessionOpened || essentialPulseActive) return
        runCatching {
            val manager = glyphManagerInstance ?: return
            manager.javaClass.methods.firstOrNull { it.name == "turnOff" }?.invoke(manager)
        }
    }

    fun setEssentialPulseActive(
        active: Boolean,
        style: GlyphPatternStyle = GlyphPatternStyle.DOUBLE_BLINK,
        intensity: Float = 0.85f,
    ) {
        val clampedIntensity = intensity.coerceIn(0.25f, 1.0f)
        if (essentialPulseActive == active &&
            essentialPulseStyle == style &&
            kotlin.math.abs(essentialPulseIntensity - clampedIntensity) < 0.01f
        ) {
            return
        }
        essentialPulseActive = active
        essentialPulseStyle = style
        essentialPulseIntensity = clampedIntensity
        essentialPulseJob?.cancel()
        essentialPulseJob = null
        if (!active) {
            if (ketchumAvailable && sessionOpened) {
                runCatching {
                    glyphManagerInstance?.javaClass?.methods
                        ?.firstOrNull { it.name == "turnOff" }
                        ?.invoke(glyphManagerInstance)
                }
            }
            return
        }
        essentialPulseJob = glyphScope.launch {
            while (isActive && essentialPulseActive) {
                if (ketchumAvailable) {
                    runKetchumPatternSequence(essentialPulseStyle)
                }
                delay(4_500L)
            }
        }
    }

    fun syncChargeAlarmPulse(hapticsEnabled: Boolean) {
        triggerGlyphPattern(
            style = GlyphPatternStyle.DOUBLE_BLINK,
            intensity = 0.85f,
            hapticsEnabled = hapticsEnabled,
        )
    }

    fun release() {
        essentialPulseActive = false
        essentialPulseJob?.cancel()
        essentialPulseJob = null
        patternSequenceJob?.cancel()
        patternSequenceJob = null
        if (!ketchumAvailable || !sessionOpened) return
        runCatching {
            val manager = glyphManagerInstance ?: return
            manager.javaClass.methods.firstOrNull { it.name == "turnOff" }?.invoke(manager)
            manager.javaClass.methods.firstOrNull { it.name == "closeSession" }?.invoke(manager)
            manager.javaClass.methods.firstOrNull { it.name == "unInit" }?.invoke(manager)
        }
        sessionOpened = false
        glyphManagerInstance = null
    }

    private fun vibrateStyle(style: GlyphPatternStyle, intensity: Float) {
        val vib = vibrator ?: return
        if (!runCatching { vib.hasVibrator() }.getOrDefault(false)) return
        val (timings, baseAmps) = waveformForStyle(style)
        val scaledAmps = scaledAmplitudes(baseAmps, intensity)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, scaledAmps, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    private suspend fun runKetchumPatternSequence(style: GlyphPatternStyle) {
        when (style) {
            GlyphPatternStyle.PULSE -> {
                runCatching { triggerChannels(listOf("buildChannelA", "buildChannelC"), animate = false) }
            }
            GlyphPatternStyle.DOUBLE_BLINK -> {
                runCatching { triggerChannels(listOf("buildChannelC"), animate = false) }
                delay(150L)
                runCatching { triggerChannels(listOf("buildChannelB", "buildChannelC"), animate = true) }
            }
            GlyphPatternStyle.WAVE -> {
                runCatching { triggerChannels(listOf("buildChannelA"), animate = false) }
                delay(90L)
                runCatching { triggerChannels(listOf("buildChannelB"), animate = false) }
                delay(90L)
                runCatching { triggerChannels(listOf("buildChannelC"), animate = false) }
            }
            GlyphPatternStyle.BREATHING -> {
                runCatching { triggerChannels(listOf("buildChannelC"), animate = true) }
            }
            GlyphPatternStyle.STROBE -> {
                runCatching {
                    triggerChannels(
                        listOf("buildChannelA", "buildChannelB", "buildChannelC"),
                        animate = true,
                    )
                }
            }
        }
    }

    private fun triggerChannels(channels: List<String>, animate: Boolean) {
        val manager = ensureInitializedAndOpened() ?: return
        val managerClass = manager.javaClass
        val buildMethod = managerClass.methods.firstOrNull { it.name == "getGlyphFrameBuilder" } ?: return
        val builder = buildMethod.invoke(manager) ?: return
        val builderClass = builder.javaClass
        channels.forEach { methodName ->
            builderClass.methods.firstOrNull { it.name == methodName }?.invoke(builder)
        }
        val frame = builderClass.getMethod("build").invoke(builder) ?: return
        val animateMethod = managerClass.methods.firstOrNull {
            it.name == if (animate) "animate" else "toggle"
        } ?: managerClass.methods.firstOrNull { it.name == "toggle" }
        animateMethod?.invoke(manager, frame)
    }

    private fun ensureInitializedAndOpened(): Any? {
        val managerClass = Class.forName("com.nothing.ketchum.GlyphManager")
        val manager = glyphManagerInstance ?: managerClass
            .getMethod("getInstance", Context::class.java)
            .invoke(null, context.applicationContext)
            ?.also { glyphManagerInstance = it }
            ?: return null

        if (!sessionOpened && !initPending) {
            val code24111 = runCatching {
                val glyphConstClass = Class.forName("com.nothing.ketchum.Glyph")
                glyphConstClass.getField("Code_24111").get(null)?.toString()
            }.getOrNull() ?: PHONE_3A_DEVICE_CODE

            val callbackClass = runCatching {
                Class.forName("com.nothing.ketchum.GlyphManager\$Callback")
            }.getOrNull()

            if (callbackClass != null) {
                initPending = true
                val proxy = Proxy.newProxyInstance(
                    callbackClass.classLoader,
                    arrayOf(callbackClass),
                ) { _, method, args ->
                    if (method.name == "onServiceConnected" && args?.firstOrNull() is ComponentName) {
                        initPending = false
                        runCatching {
                            managerClass.methods.firstOrNull { it.name == "register" }?.invoke(manager, code24111)
                            managerClass.methods.firstOrNull { it.name == "openSession" }?.invoke(manager)
                            sessionOpened = true
                        }
                    } else if (method.name == "onServiceDisconnected") {
                        initPending = false
                        sessionOpened = false
                    }
                    null
                }
                runCatching {
                    managerClass.methods.firstOrNull { it.name == "init" }?.invoke(manager, proxy)
                }.onFailure {
                    initPending = false
                }
            } else {
                runCatching {
                    managerClass.methods.firstOrNull { it.name == "register" }?.invoke(manager, code24111)
                    managerClass.methods.firstOrNull { it.name == "openSession" }?.invoke(manager)
                    sessionOpened = true
                }
            }
        }
        return manager
    }

    companion object {
        private const val PHONE_3A_DEVICE_CODE = "24111"

        private fun waveformForStyle(style: GlyphPatternStyle): Pair<LongArray, IntArray> {
            val timings = when (style) {
                GlyphPatternStyle.PULSE -> longArrayOf(0L, 28L)
                GlyphPatternStyle.DOUBLE_BLINK -> longArrayOf(0L, 26L, 55L, 38L)
                GlyphPatternStyle.WAVE -> longArrayOf(0L, 20L, 35L, 26L, 35L, 34L)
                GlyphPatternStyle.BREATHING -> longArrayOf(0L, 48L, 65L, 30L)
                GlyphPatternStyle.STROBE -> longArrayOf(0L, 45L, 65L, 65L, 75L, 45L)
            }
            val baseAmps = when (style) {
                GlyphPatternStyle.PULSE -> intArrayOf(0, 170)
                GlyphPatternStyle.DOUBLE_BLINK -> intArrayOf(0, 150, 0, 220)
                GlyphPatternStyle.WAVE -> intArrayOf(0, 120, 0, 175, 0, 230)
                GlyphPatternStyle.BREATHING -> intArrayOf(0, 110, 0, 145)
                GlyphPatternStyle.STROBE -> intArrayOf(0, 200, 0, 255, 0, 210)
            }
            return timings to baseAmps
        }

        private fun scaledAmplitudes(baseAmps: IntArray, intensity: Float): IntArray {
            val clamped = intensity.coerceIn(0.25f, 1.0f)
            return baseAmps.map { raw ->
                if (raw == 0) 0 else (raw * clamped).roundToInt().coerceIn(28, 255)
            }.toIntArray()
        }

        fun triggerPatternHapticPreview(
            context: Context,
            view: View?,
            style: GlyphPatternStyle?,
            intensity: Float = 0.85f,
        ) {
            if (style == null) {
                view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                return
            }
            val (timings, baseAmps) = waveformForStyle(style)
            val scaledAmps = scaledAmplitudes(baseAmps, intensity)
            val vibrated = runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vib?.hasVibrator() == true) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(timings, scaledAmps, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(timings, -1)
                    }
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (!vibrated) {
                view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
    }
}
