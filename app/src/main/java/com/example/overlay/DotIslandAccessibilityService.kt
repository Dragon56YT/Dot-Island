package com.example.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.DotIslandApplication

class DotIslandAccessibilityService : AccessibilityService() {

    private var windowHost: OverlayWindowHost? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as DotIslandApplication
        windowHost = OverlayWindowHost(
            serviceContext = this,
            app = app,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        )
        instance = this
        isRunning = true
        app.syncOverlayHosts()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        windowHost?.onConfigurationChanged(newConfig)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        if (instance === this) instance = null
        windowHost?.detach()
        (application as? DotIslandApplication)?.syncOverlayHosts()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isRunning = false
        if (instance === this) instance = null
        windowHost?.destroy()
        windowHost = null
        (application as? DotIslandApplication)?.syncOverlayHosts()
        super.onDestroy()
    }

    fun setOverlayActive(active: Boolean) {
        val host = windowHost ?: return
        if (active) {
            host.attach()
        } else {
            host.detach()
        }
    }

    fun reattachOverlay() {
        windowHost?.reattach()
    }

    fun isOverlayAttached(): Boolean = windowHost?.isAttached == true

    fun lastAttachError(): String? = windowHost?.lastAttachError

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var instance: DotIslandAccessibilityService? = null
            private set
    }
}
