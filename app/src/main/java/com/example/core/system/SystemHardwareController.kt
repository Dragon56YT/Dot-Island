package com.example.core.system

import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import com.example.core.engine.IslandEventManager
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEvent
import com.example.domain.model.SystemExtraKind
import java.util.concurrent.ConcurrentHashMap

class SystemHardwareController(
    private val context: Context,
    private val eventManager: IslandEventManager,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var backFlashCameraId: String? = null
    private var torchEnabled: Boolean = false
    private var callbackRegistered = false
    private var savedInterruptionFilterBeforePomodoro: Int? = null
    private val btBatteryByDeviceName = ConcurrentHashMap<String, Int>()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backFlashCameraId) {
                torchEnabled = enabled
                eventManager.updateTorchState(enabled)
            }
        }
    }

    fun start() {
        refreshAudioProfileState()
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

    fun toggleFlashlight(): Boolean {
        val cm = cameraManager ?: return false
        val id = backFlashCameraId ?: return false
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
        return ok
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

    // --- Quick Ringer & Do Not Disturb Switching (A4) ---

    fun refreshAudioProfileState() {
        val ringer = runCatching { audioManager?.ringerMode }.getOrNull() ?: AudioManager.RINGER_MODE_NORMAL
        val dndActive = runCatching {
            val filter = notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }.getOrDefault(false)
        eventManager.updateAudioProfileState(ringer, dndActive)
    }

    fun setRingerProfile(targetMode: Int): Boolean {
        val am = audioManager ?: return false
        val nm = notificationManager
        // If user picks Sound/Vibrate, also turn off DND when policy access allows so alert takes effect
        if (targetMode != AudioManager.RINGER_MODE_SILENT &&
            nm?.isNotificationPolicyAccessGranted == true &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        ) {
            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }
        }
        val ok = runCatching {
            am.ringerMode = targetMode
            true
        }.getOrDefault(false)
        if (ok || nm?.isNotificationPolicyAccessGranted == true) {
            refreshAudioProfileState()
        }
        return ok
    }

    fun toggleDnd(): Boolean {
        val nm = notificationManager ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            return false
        }
        val current = nm.currentInterruptionFilter
        val next = if (current == NotificationManager.INTERRUPTION_FILTER_ALL ||
            current == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        return runCatching {
            nm.setInterruptionFilter(next)
            refreshAudioProfileState()
            true
        }.getOrDefault(false)
    }

    fun setPomodoroAutoDnd(active: Boolean) {
        val nm = notificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        if (active) {
            val cur = nm.currentInterruptionFilter
            if (savedInterruptionFilterBeforePomodoro == null) {
                savedInterruptionFilterBeforePomodoro = cur
            }
            if (cur == NotificationManager.INTERRUPTION_FILTER_ALL ||
                cur == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            ) {
                runCatching {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                }
            }
        } else {
            val restoreTo = savedInterruptionFilterBeforePomodoro
            savedInterruptionFilterBeforePomodoro = null
            if (restoreTo != null && nm.currentInterruptionFilter != restoreTo) {
                runCatching {
                    nm.setInterruptionFilter(restoreTo)
                }
            }
        }
        refreshAudioProfileState()
    }

    // --- Bluetooth & Media Output Telemetry (I1) ---

    fun recordBluetoothBattery(deviceName: String, percent: Int) {
        if (deviceName.isNotBlank() && percent in 0..100) {
            btBatteryByDeviceName[deviceName.trim()] = percent
        }
    }

    fun clearBluetoothBattery(deviceName: String) {
        if (deviceName.isNotBlank()) {
            btBatteryByDeviceName.remove(deviceName.trim())
        }
    }

    fun queryActiveMediaOutput(): Pair<String?, Int?> {
        val am = audioManager ?: return null to null
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        val preferred = devices.firstOrNull { d ->
            d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        } ?: devices.firstOrNull { d ->
            d.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }
        if (preferred != null) {
            val rawLabel = preferred.productName?.toString()?.trim().orEmpty()
            val label = when {
                rawLabel.isNotBlank() -> rawLabel
                preferred.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Audio Bluetooth"
                preferred.type == AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
                else -> "Auriculares"
            }
            val battery = btBatteryByDeviceName[label]
                ?: btBatteryByDeviceName.entries.firstOrNull { (k, _) ->
                    k.equals(label, ignoreCase = true) || label.contains(k, ignoreCase = true)
                }?.value
            return label to battery
        }
        return "Altavoz" to null
    }

    fun openMediaOutputSwitcher(): Boolean {
        val panelIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
            putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(panelIntent) }.isSuccess) return true
        val btIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(btIntent) }.isSuccess
    }

    fun copyToClipboard(label: String, text: String): Boolean {
        if (text.isBlank()) return false
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return runCatching {
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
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
    ): Boolean = when {
        shortcutId == StandbyShortcutCatalog.TOOL_CAMERA -> launchCameraShortcut()
        shortcutId == StandbyShortcutCatalog.TOOL_TIMER -> {
            onStartQuickTimer()
            true
        }
        shortcutId == StandbyShortcutCatalog.TOOL_RECORDER -> {
            onToggleRecording()
            true
        }
        shortcutId == StandbyShortcutCatalog.TOOL_FLASHLIGHT -> toggleFlashlight()
        shortcutId == StandbyShortcutCatalog.TOOL_SETTINGS -> {
            onOpenSettings()
            true
        }
        shortcutId.startsWith("app:") -> launchPackageShortcut(shortcutId.removePrefix("app:"))
        else -> false
    }
}
