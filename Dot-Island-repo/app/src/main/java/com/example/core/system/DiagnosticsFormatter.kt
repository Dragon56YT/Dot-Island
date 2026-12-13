package com.example.core.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.example.OverlayHostStatus
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.CutoutTelemetry

object DiagnosticsFormatter {

    fun format(
        context: Context,
        prefs: IslandPreferences,
        permissions: PermissionStatusSnapshot,
        cutoutTelemetry: CutoutTelemetry,
        hostStatus: OverlayHostStatus,
        hostError: String?,
        activeEventsCount: Int,
        glyphHardwareSupported: Boolean,
    ): String {
        val detectedPreset = NothingDevicePreset.detectHardwareModel()
        val selectedPreset = NothingDevicePreset.fromId(prefs.deviceProfileId)
        val certSha256 = readInstalledCertSha256(context) ?: "N/A"
        val enabledPlugins = buildList {
            if (prefs.enableCallsModule) add("calls")
            if (prefs.enableNavigationModule) add("navigation")
            if (prefs.enableMediaModule) add("media")
            if (prefs.enableTimersModule) add("timers")
            if (prefs.enableAudioRecorderModule) add("recorder")
            if (prefs.enableBatteryBluetoothModule) add("battery_bt")
            if (prefs.enableNetworkSpeedMonitor) add("network_speed")
            if (prefs.enableClipVault) add("clip_vault")
            if (prefs.enableLiveActivities) add("live_activities")
            if (prefs.enableGlyphSync) add("glyph_sync")
        }

        return buildString {
            appendLine("### Dot Island Support Diagnostics")
            appendLine("- **App Version**: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("- **Package**: ${context.packageName}")
            appendLine("- **Language**: ${prefs.appLanguage.code} (${prefs.appLanguage.nativeLabel})")
            appendLine("- **Android**: Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("- **Device**: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("- **Detected Preset**: ${detectedPreset.displayName} [${detectedPreset.id}]")
            appendLine("- **Selected Preset**: ${selectedPreset?.displayName ?: "auto (${prefs.deviceProfileId})"}")
            appendLine(
                "- **DisplayCutout**: hasCutout=${cutoutTelemetry.hasCutout}, " +
                    "screen=${cutoutTelemetry.screenWidthPx}x${cutoutTelemetry.screenHeightPx}, " +
                    "density=${"%.2f".format(cutoutTelemetry.density)}, " +
                    "bounds=[left=${cutoutTelemetry.cutoutLeftPx}, top=${cutoutTelemetry.cutoutTopPx}, " +
                    "w=${cutoutTelemetry.cutoutWidthPx}, h=${cutoutTelemetry.cutoutHeightPx}], " +
                    "safeTop=${cutoutTelemetry.safeTopInsetPx}px",
            )
            appendLine(
                "- **Capsule Geometry**: w=${prefs.compactWidthDp.toInt()}dp, h=${prefs.compactHeightDp.toInt()}dp, " +
                    "offsetX=${prefs.horizontalOffsetDp}dp, offsetY=${prefs.verticalOffsetDp}dp, " +
                    "radius=${prefs.cornerRadiusDp.toInt()}dp, alpha=${"%.2f".format(prefs.transparencyAlpha)}, " +
                    "density=${prefs.capsuleDensity.name}, cutoutHole=${prefs.showCameraCutoutHole}",
            )
            appendLine(
                "- **Overlay Host**: status=${hostStatus.name}, mode=${prefs.overlayRenderMode.name}, " +
                    "islandEnabled=${prefs.islandEnabled}, activeEvents=$activeEventsCount" +
                    if (!hostError.isNullOrBlank()) ", error=\"$hostError\"" else "",
            )
            appendLine(
                "- **Permissions**: overlay=${permissions.overlayGranted}, " +
                    "a11y=${permissions.accessibilityGranted}, " +
                    "notifListener=${permissions.notificationListenerGranted}, " +
                    "postNotif=${permissions.postNotificationsGranted}, " +
                    "bt=${permissions.bluetoothConnectGranted}, " +
                    "mic=${permissions.recordAudioGranted}, " +
                    "writeSettings=${permissions.writeSettingsGranted}, " +
                    "dnd=${permissions.dndPolicyGranted}",
            )
            appendLine("- **Glyph Hardware**: $glyphHardwareSupported")
            appendLine("- **Active Modules**: ${enabledPlugins.joinToString(", ").ifEmpty { "none" }}")
            appendLine("- **Signing Cert SHA-256**: $certSha256")
            append("- **Update Repo**: ${prefs.updateRepoSlug}")
        }
    }

    fun readInstalledCertSha256(context: Context): String? {
        val pm = context.packageManager
        val pkgName = context.packageName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val modern = runCatching {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkgName, flags)
                }
            }.getOrNull()
            val cert = modern?.let { GitHubUpdateChecker.getPackageSigningCertSha256(it) }
            if (!cert.isNullOrBlank()) return cert
        }
        val legacy = runCatching {
            @Suppress("DEPRECATION")
            val flags = PackageManager.GET_SIGNATURES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgName, flags)
            }
        }.getOrNull()
        return legacy?.let { GitHubUpdateChecker.getPackageSigningCertSha256(it) }
    }
}
