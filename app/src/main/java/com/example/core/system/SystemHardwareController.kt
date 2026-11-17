package com.example.core.system

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.example.core.engine.IslandEventManager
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

    fun adjustMediaVolume(deltaSteps: Int) {
        val am = audioManager ?: return
        val direction = if (deltaSteps >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }
}
