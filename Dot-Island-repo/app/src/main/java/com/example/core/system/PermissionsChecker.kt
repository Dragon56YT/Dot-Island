package com.example.core.system

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.overlay.DotIslandAccessibilityService

data class PermissionStatusSnapshot(
    val overlayGranted: Boolean,
    val accessibilityGranted: Boolean = false,
    val notificationListenerGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val bluetoothConnectGranted: Boolean,
    val recordAudioGranted: Boolean,
    val writeSettingsGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false,
) {
    val anyOverlayReady: Boolean
        get() = accessibilityGranted || overlayGranted

    val corePermissionsReady: Boolean
        get() = anyOverlayReady && notificationListenerGranted
}

object PermissionsChecker {

    fun snapshot(context: Context): PermissionStatusSnapshot {
        val overlay = Settings.canDrawOverlays(context)
        val accessibility = isAccessibilityServiceEnabled(context)
        val notifListener = NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)

        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val btConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val audio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val writeSettings = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

        val dndPolicy = runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.isNotificationPolicyAccessGranted ?: false
        }.getOrDefault(false)

        return PermissionStatusSnapshot(
            overlayGranted = overlay,
            accessibilityGranted = accessibility,
            notificationListenerGranted = notifListener,
            postNotificationsGranted = postNotif,
            bluetoothConnectGranted = btConnect,
            recordAudioGranted = audio,
            writeSettingsGranted = writeSettings,
            dndPolicyGranted = dndPolicy,
        )
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (DotIslandAccessibilityService.isRunning) return true
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0,
        )
        if (enabled != 1) return false
        val expected = ComponentName(context, DotIslandAccessibilityService::class.java)
        val flattenedFull = expected.flattenToString()
        val flattenedShort = expected.flattenToShortString()
        val rawServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        return rawServices.split(':').any { entry ->
            entry.equals(flattenedFull, ignoreCase = true) ||
                entry.equals(flattenedShort, ignoreCase = true)
        }
    }

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun writeSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun dndPolicySettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun notificationListenerSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun appDetailsSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
