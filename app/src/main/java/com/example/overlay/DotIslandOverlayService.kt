package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.DotIslandApplication
import com.example.MainActivity
import com.example.R
import com.example.core.system.PermissionsChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DotIslandOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowHost: OverlayWindowHost? = null
    private var startWaitJob: Job? = null
    private var foregroundStartFailed = false

    override fun onCreate() {
        super.onCreate()
        val app = application as DotIslandApplication
        createNotificationChannel()
        val foregroundError = startAsForeground()
        if (foregroundError != null) {
            foregroundStartFailed = true
            app.reportOverlayHostAttachError(foregroundError)
            stopSelf()
            return
        }
        instance = this

        if (app.hasLoadedPreferences.value &&
            (!PermissionsChecker.snapshot(this).overlayGranted || !app.shouldRunStandardOverlayService())
        ) {
            stopSelf()
            app.refreshOverlayHostStatus()
            return
        }

        if (app.hasLoadedPreferences.value) {
            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            windowHost = OverlayWindowHost(
                serviceContext = this,
                app = app,
                windowType = overlayType,
            ).also { it.attach() }
            app.refreshOverlayHostStatus()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (foregroundStartFailed) {
            startWaitJob?.cancel()
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP_OVERLAY) {
            startWaitJob?.cancel()
            stopSelf()
            return START_NOT_STICKY
        }
        val app = application as DotIslandApplication
        if (!app.hasLoadedPreferences.value) {
            startWaitJob?.cancel()
            startWaitJob = serviceScope.launch {
                app.hasLoadedPreferences.first { it }
                applyStartIntent(intent)
            }
            return START_STICKY
        }
        applyStartIntent(intent)
        return START_STICKY
    }

    private fun applyStartIntent(intent: Intent?) {
        if (intent?.action == ACTION_STOP_OVERLAY) {
            stopSelf()
            return
        }
        val app = application as DotIslandApplication
        if (!PermissionsChecker.snapshot(this).overlayGranted || !app.shouldRunStandardOverlayService()) {
            stopSelf()
            app.refreshOverlayHostStatus()
            return
        }

        val host = windowHost ?: OverlayWindowHost(
            serviceContext = this,
            app = app,
            windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
        ).also { windowHost = it }

        if (intent?.action == ACTION_REATTACH_OVERLAY) {
            host.reattach()
        } else if (!host.isAttached) {
            host.attach()
        } else {
            host.syncCurrentLayout()
        }
        app.refreshOverlayHostStatus()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        windowHost?.onConfigurationChanged(newConfig)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        startWaitJob?.cancel()
        startWaitJob = null
        serviceScope.cancel()
        if (instance === this) instance = null
        windowHost?.destroy()
        windowHost = null
        if (!foregroundStartFailed) {
            (application as? DotIslandApplication)?.refreshOverlayHostStatus()
        }
        super.onDestroy()
    }

    fun isOverlayAttached(): Boolean = windowHost?.isAttached == true

    fun lastAttachError(): String? = windowHost?.lastAttachError

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.service_notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun startAsForeground(): String? {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dot_island_status)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            null
        }.getOrElse { err ->
            android.util.Log.e("DotIslandOverlayService", "Failed to start foreground service", err)
            err.message ?: err::class.java.simpleName
        }
    }

    companion object {
        @Volatile
        var instance: DotIslandOverlayService? = null
            private set

        const val ACTION_REATTACH_OVERLAY = "com.example.action.REATTACH_OVERLAY"
        const val ACTION_STOP_OVERLAY = "com.example.action.STOP_OVERLAY"
        private const val CHANNEL_ID = "dot_island_core_channel"
        private const val NOTIFICATION_ID = 5001
    }
}
