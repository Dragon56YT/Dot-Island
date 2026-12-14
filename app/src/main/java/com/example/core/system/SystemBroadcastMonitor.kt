package com.example.core.system

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.usb.UsbManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import androidx.core.content.ContextCompat
import com.example.core.engine.IslandEventManager
import com.example.domain.model.BluetoothDeviceKind
import com.example.domain.model.IslandEvent
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.AppStringsCatalog

class SystemBroadcastMonitor(
    private val context: Context,
    private val eventManager: IslandEventManager,
    private val onBluetoothBatteryChanged: ((deviceName: String, batteryPercent: Int?) -> Unit)? = null,
    private val onOptimalChargeAlert: ((targetPercent: Int) -> Unit)? = null,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

    private var registered = false
    private var displayListenerRegistered = false
    private var lastChargingState: Boolean? = null
    private var lastKnownFastCharging: Boolean = false
    private var lastReportedFullLevel: Boolean = false
    private var optimalTargetAlertedSession: Boolean = false
    private var lastAlertedTargetPercent: Int? = null
    private var lastRingerMode: Int? = null
    private val connectedBtAddresses = mutableSetOf<String>()

    private fun svc() = AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val state = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.state ?: return
            val interactiveNow = powerManager?.isInteractive ?: true
            val isOffOrDoze = state == Display.STATE_OFF ||
                state == Display.STATE_DOZE ||
                state == Display.STATE_DOZE_SUSPEND
            if (isOffOrDoze && !interactiveNow) {
                eventManager.onDeviceLockTransition(screenInteractive = false, deviceLocked = true)
            } else if (state == Display.STATE_ON || interactiveNow) {
                val locked = keyguardManager?.isKeyguardLocked ?: false
                eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = locked)
            }
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                Intent.ACTION_POWER_CONNECTED -> handlePowerTransition(connected = true)
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerTransition(connected = false)
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothEvent(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothEvent(intent, connected = false)
                ACTION_BT_BATTERY_LEVEL_CHANGED -> handleBluetoothBatteryUpdate(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerModeChanged(intent)
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> handleDndChanged()
                Intent.ACTION_SCREEN_ON -> {
                    val locked = keyguardManager?.isKeyguardLocked ?: false
                    eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = locked)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    eventManager.onDeviceLockTransition(screenInteractive = false, deviceLocked = true)
                }
                Intent.ACTION_USER_PRESENT -> {
                    eventManager.setScreenAndLockState(screenInteractive = true, deviceLocked = false)
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val strings = svc()
                    eventManager.upsertEvent(
                        IslandEvent.SystemExtraEvent(
                            id = "sys_usb",
                            kind = SystemExtraKind.USB,
                            title = strings.usbTitle,
                            subtitle = strings.usbSubtitle,
                            isPersistent = false,
                        ),
                        autoExpandIfAllowed = true,
                        transientTimeoutSec = 5,
                    )
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    eventManager.removeEvent("sys_usb")
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ACTION_BT_BATTERY_LEVEL_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        val stickyBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        stickyBattery?.let { handleBatteryChanged(it) }

        val initialInteractive = powerManager?.isInteractive ?: true
        val initialLocked = keyguardManager?.isKeyguardLocked ?: false
        eventManager.setScreenAndLockState(screenInteractive = initialInteractive, deviceLocked = initialLocked)

        syncInitialAudioProfile()

        if (!displayListenerRegistered) {
            runCatching {
                displayManager?.registerDisplayListener(displayListener, mainHandler)
                displayListenerRegistered = true
            }
        }
        registered = true
    }

    fun stop() {
        if (displayListenerRegistered) {
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
            displayListenerRegistered = false
        }
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        connectedBtAddresses.clear()
        registered = false
    }

    private fun syncInitialAudioProfile() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val ringer = runCatching { am?.ringerMode }.getOrNull() ?: AudioManager.RINGER_MODE_NORMAL
        lastRingerMode = ringer
        val dndActive = runCatching {
            val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }.getOrDefault(false)
        eventManager.updateAudioProfileState(ringer, dndActive)
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100

        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val maxCurrentUa = intent.getIntExtra("max_charging_current", 0)
        val isFast = plugged == BatteryManager.BATTERY_PLUGGED_AC && (maxCurrentUa == 0 || maxCurrentUa >= 1_500_000)
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val tempC = if (tempTenths > 0) tempTenths / 10f else null

        eventManager.updateBatteryMeta(pct, isCharging)

        val wasCharging = lastChargingState
        lastChargingState = isCharging
        lastKnownFastCharging = if (isCharging) isFast else false

        if (!isCharging) {
            optimalTargetAlertedSession = false
            lastAlertedTargetPercent = null
        }

        val prefs = eventManager.preferences.value
        val targetPct = prefs.optimalChargeTargetPercent.coerceIn(70, 100)
        if (isCharging && (
                pct < (targetPct - 3) ||
                    (lastAlertedTargetPercent != null && targetPct > lastAlertedTargetPercent!! && pct < targetPct)
                )
        ) {
            optimalTargetAlertedSession = false
        }

        if (!prefs.enableBatteryBluetoothModule) {
            return
        }

        if (wasCharging != null && wasCharging != isCharging) {
            eventManager.upsertEvent(
                IslandEvent.BatteryEvent(
                    id = "real_battery_state",
                    levelPercent = pct,
                    isCharging = isCharging,
                    isFastCharging = isFast,
                    isFull = isFull,
                    temperatureC = tempC,
                    isPersistent = false,
                ),
                autoExpandIfAllowed = true,
                transientTimeoutSec = 5,
            )
        } else if (isCharging && isFull && !lastReportedFullLevel) {
            lastReportedFullLevel = true
            eventManager.upsertEvent(
                IslandEvent.BatteryEvent(
                    id = "real_battery_state",
                    levelPercent = pct,
                    isCharging = true,
                    isFastCharging = isFast,
                    isFull = true,
                    temperatureC = tempC,
                    isPersistent = false,
                ),
                autoExpandIfAllowed = true,
                transientTimeoutSec = 6,
            )
        } else if (!isFull) {
            lastReportedFullLevel = false
        }

        if (isCharging &&
            prefs.enableOptimalChargeAlarm &&
            pct >= targetPct &&
            !optimalTargetAlertedSession
        ) {
            optimalTargetAlertedSession = true
            lastAlertedTargetPercent = targetPct
            eventManager.upsertEvent(
                IslandEvent.BatteryEvent(
                    id = "real_battery_charge_limit",
                    levelPercent = pct,
                    isCharging = true,
                    isFastCharging = isFast,
                    isFull = isFull,
                    temperatureC = tempC,
                    reachedTargetPercent = targetPct,
                    isPersistent = false,
                ),
                autoExpandIfAllowed = true,
                transientTimeoutSec = 8,
            )
            onOptimalChargeAlert?.invoke(targetPct)
        }
    }

    private fun handlePowerTransition(connected: Boolean) {
        if (!connected) {
            lastKnownFastCharging = false
        }
        if (!eventManager.preferences.value.enableBatteryBluetoothModule) return
        val current = eventManager.state.value
        val existingFast = (current.activeEvents.firstOrNull { it.id == "real_battery_state" } as? IslandEvent.BatteryEvent)
            ?.isFastCharging
            ?: lastKnownFastCharging
        eventManager.upsertEvent(
            IslandEvent.BatteryEvent(
                id = "real_battery_state",
                levelPercent = current.batteryLevel,
                isCharging = connected,
                isFastCharging = if (connected) existingFast else false,
                isFull = current.batteryLevel >= 100,
                isPersistent = false,
            ),
            autoExpandIfAllowed = true,
            transientTimeoutSec = 5,
        )
    }

    private fun handleBluetoothEvent(intent: Intent, connected: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val device = extractBluetoothDevice(intent) ?: return
        val address = device.address ?: return
        val devType = runCatching { device.type }.getOrDefault(BluetoothDevice.DEVICE_TYPE_UNKNOWN)
        if (devType == BluetoothDevice.DEVICE_TYPE_LE) return

        val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: svc().btDefaultDevice
        if (connected) {
            connectedBtAddresses.add(address)
        } else {
            val wasTracked = connectedBtAddresses.remove(address)
            onBluetoothBatteryChanged?.invoke(name, null)
            if (!wasTracked) return
        }

        val kind = classifyBluetoothDevice(device)
        if (!eventManager.preferences.value.enableBatteryBluetoothModule) return
        eventManager.upsertEvent(
            IslandEvent.BluetoothEvent(
                id = "real_bt_$address",
                deviceName = name,
                deviceKind = kind,
                isConnected = connected,
                batteryPercent = null,
                isPersistent = false,
            ),
            autoExpandIfAllowed = true,
            transientTimeoutSec = if (connected) 5 else 3,
        )
    }

    private fun handleBluetoothBatteryUpdate(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val device = extractBluetoothDevice(intent) ?: return
        val address = device.address ?: return
        val battery = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
        if (battery !in 0..100) return
        val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
        connectedBtAddresses.add(address)
        onBluetoothBatteryChanged?.invoke(name, battery)
        if (!eventManager.preferences.value.enableBatteryBluetoothModule) return
        eventManager.upsertEvent(
            IslandEvent.BluetoothEvent(
                id = "real_bt_$address",
                deviceName = name,
                deviceKind = classifyBluetoothDevice(device),
                isConnected = true,
                batteryPercent = battery,
                isPersistent = false,
            ),
            autoExpandIfAllowed = false,
            transientTimeoutSec = 6,
        )
    }

    @Suppress("DEPRECATION")
    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun classifyBluetoothDevice(device: BluetoothDevice): BluetoothDeviceKind {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return BluetoothDeviceKind.DEVICE
        }
        val btClass = runCatching { device.bluetoothClass }.getOrNull() ?: return BluetoothDeviceKind.DEVICE
        return when (btClass.deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> BluetoothDeviceKind.EARBUDS
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES -> BluetoothDeviceKind.HEADPHONES
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO -> BluetoothDeviceKind.SPEAKER
            BluetoothClass.Device.WEARABLE_WRIST_WATCH -> BluetoothDeviceKind.WATCH
            else -> BluetoothDeviceKind.DEVICE
        }
    }

    private fun handleRingerModeChanged(intent: Intent) {
        val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
        if (mode == -1) return
        eventManager.updateAudioProfileState(ringerMode = mode, isDndActive = eventManager.state.value.isDndActive)

        val previous = lastRingerMode
        lastRingerMode = mode
        if (!eventManager.preferences.value.showSystemModeAlerts) return
        if (previous == null || previous == mode) return

        val strings = svc()
        val (title, subtitle) = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> strings.ringerSilentTitle to strings.ringerSilentSub
            AudioManager.RINGER_MODE_VIBRATE -> strings.ringerVibrateTitle to strings.ringerVibrateSub
            else -> strings.ringerNormalTitle to strings.ringerNormalSub
        }
        eventManager.upsertEvent(
            IslandEvent.SystemExtraEvent(
                id = "sys_ringer",
                kind = SystemExtraKind.RINGER_MODE,
                title = title,
                subtitle = subtitle,
                isPersistent = false,
            ),
            autoExpandIfAllowed = true,
            transientTimeoutSec = 3,
        )
    }

    private fun handleDndChanged() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val filter = nm.currentInterruptionFilter
        val active = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        eventManager.updateAudioProfileState(
            ringerMode = eventManager.state.value.audioRingerMode,
            isDndActive = active,
        )

        if (!eventManager.preferences.value.showSystemModeAlerts) return
        if (active) {
            val strings = svc()
            eventManager.upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "sys_dnd",
                    kind = SystemExtraKind.FOCUS_POMODORO,
                    title = strings.dndActiveTitle,
                    subtitle = strings.dndActiveSub,
                    isPersistent = false,
                ),
                autoExpandIfAllowed = true,
                transientTimeoutSec = 4,
            )
        } else {
            eventManager.removeEvent("sys_dnd")
        }
    }

    companion object {
        private const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
    }
}
