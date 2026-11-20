package com.example.core.system

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState

/**
 * Sincronizador ligero con la Glyph Interface de Nothing Phone (3a).
 * Utiliza reflexión segura sobre el SDK oficial de Nothing (com.nothing.ketchum) si está disponible
 * en la ROM del sistema, junto con patrones hápticos sincronizados y feedback LED visual en la cápsula.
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

    fun isNothingGlyphRuntimeSupported(): Boolean {
        val brand = Build.BRAND.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        return ketchumAvailable ||
            brand.contains("nothing", ignoreCase = true) ||
            manufacturer.contains("nothing", ignoreCase = true)
    }

    fun syncOnEvent(
        category: IslandEventCategory,
        hapticsEnabled: Boolean,
        visualState: IslandState,
        onVisualPulse: () -> Unit,
    ) {
        if (!visualState.isScreenInteractive && category != IslandEventCategory.CALL) return

        val pattern = when (category) {
            IslandEventCategory.CALL -> GlyphPattern.CALL_RING
            IslandEventCategory.NOTIFICATION -> GlyphPattern.MESSAGE_PULSE
            IslandEventCategory.TIMER -> GlyphPattern.TIMER_TICK
            IslandEventCategory.RECORDING -> GlyphPattern.RECORDING_PING
            else -> GlyphPattern.SYSTEM_CHIME
        }

        // Visual Glyph halo on the island capsule
        if (visualState.stage != IslandStage.FULL_PANEL || category == IslandEventCategory.CALL) {
            onVisualPulse()
        }

        // Optional proprietary Nothing Ketchum hook (no crash on standard devices/emulators)
        if (ketchumAvailable) {
            runCatching { triggerKetchumReflectionPulse(pattern) }
        }

        // Coordinated tactile dot-matrix pulse
        if (hapticsEnabled) {
            vibratePattern(pattern)
        }
    }

    private fun vibratePattern(pattern: GlyphPattern) {
        val vib = vibrator ?: return
        if (!runCatching { vib.hasVibrator() }.getOrDefault(false)) return
        val timings = when (pattern) {
            GlyphPattern.CALL_RING -> longArrayOf(0L, 45L, 70L, 65L, 90L, 45L)
            GlyphPattern.MESSAGE_PULSE -> longArrayOf(0L, 26L, 50L, 38L)
            GlyphPattern.TIMER_TICK -> longArrayOf(0L, 30L, 45L, 30L)
            GlyphPattern.RECORDING_PING -> longArrayOf(0L, 22L)
            GlyphPattern.SYSTEM_CHIME -> longArrayOf(0L, 20L, 40L, 24L)
        }
        val amplitudes = when (pattern) {
            GlyphPattern.CALL_RING -> intArrayOf(0, 180, 0, 240, 0, 180)
            GlyphPattern.MESSAGE_PULSE -> intArrayOf(0, 140, 0, 200)
            GlyphPattern.TIMER_TICK -> intArrayOf(0, 160, 0, 180)
            GlyphPattern.RECORDING_PING -> intArrayOf(0, 120)
            GlyphPattern.SYSTEM_CHIME -> intArrayOf(0, 110, 0, 150)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    private fun triggerKetchumReflectionPulse(pattern: GlyphPattern) {
        val managerClass = Class.forName("com.nothing.ketchum.GlyphManager")
        val getInstance = managerClass.getMethod("getInstance", Context::class.java)
        val manager = getInstance.invoke(null, context) ?: return
        val buildMethod = managerClass.methods.firstOrNull { it.name == "getGlyphFrameBuilder" } ?: return
        val builder = buildMethod.invoke(manager) ?: return
        val channelMethod = builder.javaClass.methods.firstOrNull { it.name == "buildChannelC" }
            ?: builder.javaClass.methods.firstOrNull { it.name == "buildChannelA" }
        channelMethod?.invoke(builder)
        val buildFrame = builder.javaClass.getMethod("build")
        val frame = buildFrame.invoke(builder) ?: return
        val animateMethod = managerClass.methods.firstOrNull {
            it.name == if (pattern == GlyphPattern.CALL_RING) "animate" else "toggle"
        }
        animateMethod?.invoke(manager, frame)
    }
}
