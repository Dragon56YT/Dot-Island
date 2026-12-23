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
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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

    private val clipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    private val hardwareScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
    )

    private var backFlashCameraId: String? = null
    private var torchEnabled: Boolean = false
    private var torchStrengthLevel: Int = 1
    private var torchMaxStrengthLevel: Int = 1
    private var torchSosActive: Boolean = false
    private var sosJob: kotlinx.coroutines.Job? = null
    private var callbackRegistered = false
    private var clipboardListenerRegistered = false
    private var lastCapturedClipText: String = ""
    private var savedInterruptionFilterBeforePomodoro: Int? = null
    private val btBatteryByDeviceName = ConcurrentHashMap<String, Int>()

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        capturePrimaryClipboard()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backFlashCameraId) {
                torchEnabled = enabled
                if (!enabled && torchSosActive) {
                    // Preserve SOS while SOS coroutine toggles flash off between pulses
                    eventManager.updateTorchState(
                        isOn = true,
                        strengthLevel = torchStrengthLevel,
                        maxStrengthLevel = torchMaxStrengthLevel,
                        isSosActive = true,
                    )
                } else {
                    eventManager.updateTorchState(
                        isOn = enabled,
                        strengthLevel = torchStrengthLevel,
                        maxStrengthLevel = torchMaxStrengthLevel,
                        isSosActive = torchSosActive,
                    )
                }
            }
        }
    }

    fun start() {
        refreshAudioProfileState()
        if (!clipboardListenerRegistered) {
            runCatching {
                clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
                clipboardListenerRegistered = true
            }
        }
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

            backFlashCameraId?.let { id ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val maxLevel = runCatching {
                        cm.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
                    }.getOrNull() ?: 1
                    torchMaxStrengthLevel = maxLevel.coerceAtLeast(1)
                    torchStrengthLevel = torchStrengthLevel.coerceIn(1, torchMaxStrengthLevel)
                } else {
                    torchMaxStrengthLevel = 1
                    torchStrengthLevel = 1
                }
                eventManager.updateTorchState(
                    isOn = torchEnabled,
                    strengthLevel = torchStrengthLevel,
                    maxStrengthLevel = torchMaxStrengthLevel,
                    isSosActive = torchSosActive,
                )
                cm.registerTorchCallback(torchCallback, mainHandler)
                callbackRegistered = true
            }
        }
    }

    fun stop() {
        val shouldDisableTorch = torchSosActive || torchEnabled
        stopSosLoop()
        if (shouldDisableTorch) {
            val cm = cameraManager
            val id = backFlashCameraId
            if (cm != null && id != null) {
                applyTorchHardwareState(cm, id, enabled = false, strength = torchStrengthLevel)
            }
            torchEnabled = false
            eventManager.updateTorchState(
                isOn = false,
                strengthLevel = torchStrengthLevel,
                maxStrengthLevel = torchMaxStrengthLevel,
                isSosActive = false,
            )
            updateFlashlightIslandEvent(active = false)
        }
        if (clipboardListenerRegistered) {
            runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
            clipboardListenerRegistered = false
        }
        if (!callbackRegistered) return
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        callbackRegistered = false
    }

    fun toggleFlashlight(): Boolean {
        val cm = cameraManager ?: return false
        val id = backFlashCameraId ?: return false
        val next = !(torchEnabled || torchSosActive)
        if (!next) {
            stopSosLoop()
        }
        val ok = applyTorchHardwareState(cm, id, enabled = next, strength = torchStrengthLevel)
        if (ok) {
            torchEnabled = next
            eventManager.updateTorchState(
                isOn = next,
                strengthLevel = torchStrengthLevel,
                maxStrengthLevel = torchMaxStrengthLevel,
                isSosActive = false,
            )
            updateFlashlightIslandEvent(active = next)
        }
        return ok
    }

    fun setTorchStrengthLevel(level: Int): Boolean {
        val clamped = level.coerceIn(1, torchMaxStrengthLevel.coerceAtLeast(1))
        val cm = cameraManager
        val id = backFlashCameraId
        if (!torchSosActive) {
            if (cm == null || id == null) return false
            val ok = applyTorchHardwareState(cm, id, enabled = true, strength = clamped)
            if (!ok) return false
            torchStrengthLevel = clamped
            torchEnabled = true
            updateFlashlightIslandEvent(active = true)
        } else {
            torchStrengthLevel = clamped
        }
        eventManager.updateTorchState(
            isOn = torchEnabled || torchSosActive,
            strengthLevel = clamped,
            maxStrengthLevel = torchMaxStrengthLevel,
            isSosActive = torchSosActive,
        )
        return true
    }

    fun toggleTorchSos(): Boolean {
        val nextSos = !torchSosActive
        if (!nextSos) {
            stopSosLoop()
            val cm = cameraManager
            val id = backFlashCameraId
            if (cm != null && id != null) {
                applyTorchHardwareState(cm, id, enabled = false, strength = torchStrengthLevel)
            }
            torchEnabled = false
            eventManager.updateTorchState(
                isOn = false,
                strengthLevel = torchStrengthLevel,
                maxStrengthLevel = torchMaxStrengthLevel,
                isSosActive = false,
            )
            updateFlashlightIslandEvent(active = false)
            return true
        }

        val cm = cameraManager ?: return false
        val id = backFlashCameraId ?: return false
        torchSosActive = true
        torchEnabled = true
        eventManager.updateTorchState(
            isOn = true,
            strengthLevel = torchStrengthLevel,
            maxStrengthLevel = torchMaxStrengthLevel,
            isSosActive = true,
        )
        updateFlashlightIslandEvent(active = true, sos = true)

        sosJob?.cancel()
        sosJob = hardwareScope.launch {
            // Morse SOS: ... --- ... (unit = 160ms)
            val sequence = listOf(
                true to 160L, false to 140L,
                true to 160L, false to 140L,
                true to 160L, false to 320L,
                true to 420L, false to 140L,
                true to 420L, false to 140L,
                true to 420L, false to 320L,
                true to 160L, false to 140L,
                true to 160L, false to 140L,
                true to 160L, false to 900L,
            )
            var idx = 0
            while (isActive && torchSosActive) {
                val (on, durationMs) = sequence[idx]
                applyTorchHardwareState(cm, id, enabled = on, strength = torchStrengthLevel)
                kotlinx.coroutines.delay(durationMs)
                idx = (idx + 1) % sequence.size
            }
        }
        return true
    }

    private fun stopSosLoop() {
        torchSosActive = false
        sosJob?.cancel()
        sosJob = null
    }

    private fun applyTorchHardwareState(
        cm: CameraManager,
        cameraId: String,
        enabled: Boolean,
        strength: Int,
    ): Boolean = runCatching {
        if (!enabled) {
            cm.setTorchMode(cameraId, false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && torchMaxStrengthLevel > 1) {
            cm.turnOnTorchWithStrengthLevel(cameraId, strength.coerceIn(1, torchMaxStrengthLevel))
        } else {
            cm.setTorchMode(cameraId, true)
        }
        true
    }.getOrElse {
        runCatching {
            cm.setTorchMode(cameraId, enabled)
            true
        }.getOrDefault(false)
    }

    private fun svc() = AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    private fun updateFlashlightIslandEvent(active: Boolean, sos: Boolean = false) {
        if (active) {
            val strings = svc()
            val subtitle = when {
                sos -> strings.torchSosSub
                torchMaxStrengthLevel > 1 -> strings.torchStrengthSub(torchStrengthLevel, torchMaxStrengthLevel)
                else -> strings.torchDefaultSub
            }
            eventManager.upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "sys_flashlight",
                    kind = SystemExtraKind.FLASHLIGHT,
                    title = if (sos) strings.torchSosTitle else strings.torchTitle,
                    subtitle = subtitle,
                    progress = if (torchMaxStrengthLevel > 1) {
                        torchStrengthLevel.toFloat() / torchMaxStrengthLevel.toFloat()
                    } else {
                        null
                    },
                    isPersistent = true,
                ),
                autoExpandIfAllowed = false,
            )
        } else {
            eventManager.removeEvent("sys_flashlight")
        }
    }

    private fun capturePrimaryClipboard() {
        if (!eventManager.preferences.value.enableClipVault) return
        val cm = clipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return
        val text = runCatching {
            clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        }.getOrNull().orEmpty()
        if (text.isBlank() || text == lastCapturedClipText) return
        lastCapturedClipText = text
        val label = clip.description?.label?.toString()?.takeIf { it.isNotBlank() } ?: svc().clipboardLabel
        val looksOtp = Regex("""^\d{4,8}$""").matches(text)
        eventManager.recordClipVaultItem(
            text = text,
            sourceLabel = label,
            isOtp = looksOtp,
            isQuickNote = false,
        )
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
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && d.type == AudioDeviceInfo.TYPE_USB_HEADSET) ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }
        if (preferred != null) {
            val strings = svc()
            val rawLabel = preferred.productName?.toString()?.trim().orEmpty()
            val label = when {
                rawLabel.isNotBlank() -> rawLabel
                preferred.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> strings.btAudioLabel
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && preferred.type == AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
                else -> strings.headphonesLabel
            }
            val battery = btBatteryByDeviceName[label]
                ?: btBatteryByDeviceName.entries.firstOrNull { (k, _) ->
                    k.equals(label, ignoreCase = true) || label.contains(k, ignoreCase = true)
                }?.value
            return label to battery
        }
        return svc().speakerLabel to null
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

    fun copyToClipboard(label: String, text: String, recordInVault: Boolean = true): Boolean {
        if (text.isBlank()) return false
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        val trimmed = text.trim()
        val previousCaptured = lastCapturedClipText
        lastCapturedClipText = trimmed
        val ok = runCatching {
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
        if (!ok) {
            lastCapturedClipText = previousCaptured
            return false
        }
        if (recordInVault && eventManager.preferences.value.enableClipVault) {
            eventManager.recordClipVaultItem(
                text = trimmed,
                sourceLabel = label.ifBlank { "Clip" },
                isOtp = Regex("""^\d{4,8}$""").matches(trimmed),
                isQuickNote = false,
            )
        }
        return true
    }

    fun toggleCallMute(): Boolean {
        val am = audioManager ?: return false
        val next = !am.isMicrophoneMute
        runCatching { am.isMicrophoneMute = next }
        return runCatching { am.isMicrophoneMute }.getOrDefault(next)
    }

    fun toggleCallMicrophoneMute(): Boolean = toggleCallMute()

    fun isCallMuted(): Boolean =
        runCatching { audioManager?.isMicrophoneMute ?: false }.getOrDefault(false)

    fun toggleCallSpeakerphone(): Boolean = toggleCallSpeaker()

    @Suppress("DEPRECATION")
    fun toggleCallSpeaker(): Boolean {
        val am = audioManager ?: return false
        val next = !isCallSpeakerOn()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (next) {
                val speakerDev = am.availableCommunicationDevices
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                if (speakerDev != null) {
                    runCatching { am.setCommunicationDevice(speakerDev) }
                } else {
                    runCatching { am.isSpeakerphoneOn = true }
                }
            } else {
                runCatching { am.clearCommunicationDevice() }
                runCatching { am.isSpeakerphoneOn = false }
            }
        } else {
            runCatching { am.isSpeakerphoneOn = next }
        }
        return isCallSpeakerOn()
    }

    @Suppress("DEPRECATION")
    fun isCallSpeakerOn(): Boolean {
        val am = audioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                am.communicationDevice?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER || am.isSpeakerphoneOn
            }.getOrDefault(false)
        } else {
            runCatching { am.isSpeakerphoneOn }.getOrDefault(false)
        }
    }

    fun openLyricsSearch(title: String, artist: String): Boolean {
        val query = listOf(title, artist, "lyrics")
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (query.isBlank()) return false
        val uri = android.net.Uri.parse(
            "https://www.google.com/search?q=${android.net.Uri.encode(query)}",
        )
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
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
