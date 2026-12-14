package com.example.core.system

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.reflect.Proxy

/**
 * Integración con la Glyph Interface oficial de Nothing Phone (3a) ("24111") mediante
 * reflexión segura sobre com.nothing.ketchum (GlyphManager, Common.is24111, Glyph.Code_24111,
 * buildChannelA/B/C y displayProgress), con degradación segura en dispositivos sin ROM Nothing.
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

        if (visualState.stage != IslandStage.FULL_PANEL || category == IslandEventCategory.CALL) {
            onVisualPulse()
        }

        if (ketchumAvailable) {
            runCatching { triggerKetchumReflectionPulse(pattern) }
        }

        if (hapticsEnabled) {
            vibratePattern(pattern)
        }
    }

    @Volatile
    private var lastSyncedProgressPct: Int = -1

    @Volatile
    private var lastProgressSyncAtMs: Long = 0L

    @Volatile
    private var essentialPulseActive: Boolean = false

    private val glyphScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
    )
    private var essentialPulseJob: kotlinx.coroutines.Job? = null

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

    fun setEssentialPulseActive(active: Boolean) {
        if (essentialPulseActive == active) return
        essentialPulseActive = active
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
                    runCatching { triggerKetchumReflectionPulse(GlyphPattern.MESSAGE_PULSE) }
                }
                kotlinx.coroutines.delay(4_500L)
            }
        }
    }

    fun syncChargeAlarmPulse(hapticsEnabled: Boolean) {
        if (ketchumAvailable) {
            runCatching { triggerKetchumReflectionPulse(GlyphPattern.TIMER_TICK) }
        }
        if (hapticsEnabled) {
            vibratePattern(GlyphPattern.TIMER_TICK)
        }
    }

    fun release() {
        essentialPulseActive = false
        essentialPulseJob?.cancel()
        essentialPulseJob = null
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

    private fun triggerKetchumReflectionPulse(pattern: GlyphPattern) {
        val manager = ensureInitializedAndOpened() ?: return
        val managerClass = manager.javaClass
        val buildMethod = managerClass.methods.firstOrNull { it.name == "getGlyphFrameBuilder" } ?: return
        val builder = buildMethod.invoke(manager) ?: return

        val builderClass = builder.javaClass
        when (pattern) {
            GlyphPattern.CALL_RING -> {
                builderClass.methods.firstOrNull { it.name == "buildChannelA" }?.invoke(builder)
                builderClass.methods.firstOrNull { it.name == "buildChannelB" }?.invoke(builder)
                builderClass.methods.firstOrNull { it.name == "buildChannelC" }?.invoke(builder)
            }
            GlyphPattern.MESSAGE_PULSE -> {
                builderClass.methods.firstOrNull { it.name == "buildChannelC" }?.invoke(builder)
                    ?: builderClass.methods.firstOrNull { it.name == "buildChannelA" }?.invoke(builder)
            }
            GlyphPattern.TIMER_TICK -> {
                builderClass.methods.firstOrNull { it.name == "buildChannelB" }?.invoke(builder)
                builderClass.methods.firstOrNull { it.name == "buildChannelC" }?.invoke(builder)
            }
            else -> {
                builderClass.methods.firstOrNull { it.name == "buildChannelA" }?.invoke(builder)
            }
        }

        val frame = builderClass.getMethod("build").invoke(builder) ?: return
        val animateMethod = managerClass.methods.firstOrNull {
            it.name == if (pattern == GlyphPattern.CALL_RING) "animate" else "toggle"
        } ?: managerClass.methods.firstOrNull { it.name == "toggle" }
        animateMethod?.invoke(manager, frame)
    }

    companion object {
        private const val PHONE_3A_DEVICE_CODE = "24111"
    }
}
