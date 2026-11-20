package com.example.core.system

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import com.example.core.engine.IslandEventManager
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEvent
import com.example.domain.model.SystemExtraKind

class SystemHardwareController(
    private val context: Context,
    private val eventManager: IslandEventManager,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var backFlashCameraId: String? = null
    private var torchEnabled: Boolean = false
    private var callbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backFlashCameraId) {
                torchEnabled = enabled
                eventManager.updateTorchState(enabled)
            }
        }
    }

    fun start() {
        val cm = cameraManager ?: return
        if (callbackRegistered) return
        runCatching {
            backFlashCameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (backFlashCameraId != null) {
                cm.registerTorchCallback(torchCallback, mainHandler)
                callbackRegistered = true
            }
        }
    }

    fun stop() {
        if (!callbackRegistered) return
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        callbackRegistered = false
    }

    fun toggleFlashlight() {
        val cm = cameraManager ?: return
        val id = backFlashCameraId ?: return
        val next = !torchEnabled
        val ok = runCatching {
            cm.setTorchMode(id, next)
            true
        }.getOrDefault(false)

        if (ok) {
            torchEnabled = next
            eventManager.updateTorchState(next)
            if (next) {
                eventManager.upsertEvent(
                    IslandEvent.SystemExtraEvent(
                        id = "sys_flashlight",
                        kind = SystemExtraKind.FLASHLIGHT,
                        title = "Linterna Glyph activa",
                        subtitle = "Toca para apagar desde el panel",
                        isPersistent = true,
                    ),
                    autoExpandIfAllowed = false,
                )
            } else {
                eventManager.removeEvent("sys_flashlight")
            }
        }
    }

    fun adjustMediaVolume(deltaSteps: Int): Int {
        val am = audioManager ?: return 50
        val direction = if (deltaSteps >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        val count = kotlin.math.abs(deltaSteps).coerceIn(1, 3)
        repeat(count) {
            runCatching {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            }
        }
        return currentVolumePercent()
    }

    fun currentVolumePercent(): Int {
        val am = audioManager ?: return 50
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return ((cur * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun adjustScreenBrightness(deltaSteps: Int): Int? {
        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        if (!canWrite) return null
        val resolver = context.contentResolver
        val currentRaw = runCatching {
            Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128).coerceIn(8, 255)
        val stepRaw = 20 * deltaSteps
        val targetRaw = (currentRaw + stepRaw).coerceIn(8, 255)
        runCatching {
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, targetRaw)
        }.onFailure { return null }
        return ((targetRaw * 100f) / 255f).toInt().coerceIn(3, 100)
    }

    fun currentBrightnessPercent(): Int {
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128).coerceIn(8, 255)
        return ((raw * 100f) / 255f).toInt().coerceIn(3, 100)
    }

    fun launchCameraShortcut(): Boolean {
        val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (runCatching { context.startActivity(camIntent) }.isSuccess) return true
        val fallback = Intent(Intent.ACTION_CAMERA_BUTTON).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
    }

    fun launchPackageShortcut(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        } ?: return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun executeStandbyShortcut(
        shortcutId: String,
        onStartQuickTimer: () -> Unit,
        onToggleRecording: () -> Unit,
        onOpenSettings: () -> Unit,
    ) {
        when {
            shortcutId == StandbyShortcutCatalog.TOOL_CAMERA -> launchCameraShortcut()
            shortcutId == StandbyShortcutCatalog.TOOL_TIMER -> onStartQuickTimer()
            shortcutId == StandbyShortcutCatalog.TOOL_RECORDER -> onToggleRecording()
            shortcutId == StandbyShortcutCatalog.TOOL_FLASHLIGHT -> toggleFlashlight()
            shortcutId == StandbyShortcutCatalog.TOOL_SETTINGS -> onOpenSettings()
            shortcutId.startsWith("app:") -> launchPackageShortcut(shortcutId.removePrefix("app:"))
        }
    }
}
