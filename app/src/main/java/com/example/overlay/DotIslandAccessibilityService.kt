package com.example.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.DotIslandApplication

class DotIslandAccessibilityService : AccessibilityService() {

    private var windowHost: OverlayWindowHost? = null
    private var lastForegroundPackage: String? = null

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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString().orEmpty()
        val className = event.className?.toString().orEmpty()
        val classification = classifyWindowEvent(
            pkg = pkg,
            className = className,
            packageNameSelf = packageName,
        ) ?: return

        val app = application as? DotIslandApplication ?: return
        if (classification.foregroundPackage != lastForegroundPackage) {
            lastForegroundPackage = classification.foregroundPackage
            app.eventManager.updateForegroundPackage(classification.foregroundPackage)
        }
        app.eventManager.setFullscreenMediaOrGame(classification.isFullscreenMediaOrGame)
    }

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

    internal data class AccessibilityWindowClassification(
        val foregroundPackage: String,
        val isFullscreenMediaOrGame: Boolean,
    )

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var instance: DotIslandAccessibilityService? = null
            private set

        private val PIP_CLASS_MARKERS = listOf(
            "pictureinpicture",
            "pipmenu",
            "pipactivity",
            "pipwindow",
        )

        private val GAME_CLASS_MARKERS = listOf(
            "gameactivity",
            "unityplayeractivity",
            "unreal",
            "org.libsdl.app",
            "com.epicgames",
        )

        private fun isTransientNonAppWindow(lowerClass: String): Boolean {
            if (lowerClass.isBlank()) return false
            return lowerClass == "android.app.dialog" ||
                lowerClass == "android.app.alertdialog" ||
                lowerClass.endsWith(".alertdialog") ||
                lowerClass.endsWith(".dialog") ||
                lowerClass == "android.widget.popupwindow" ||
                lowerClass == "android.widget.toast" ||
                lowerClass.contains("inputmethod") ||
                lowerClass.contains("splashscreen") ||
                lowerClass.contains("startingwindow") ||
                lowerClass.contains("resolveractivity") ||
                lowerClass.contains("chooseractivity")
        }

        internal fun classifyWindowEvent(
            pkg: String,
            className: String,
            packageNameSelf: String,
        ): AccessibilityWindowClassification? {
            val cleanPkg = pkg.trim()
            if (cleanPkg.isBlank() || cleanPkg == packageNameSelf || cleanPkg == "com.android.systemui") {
                return null
            }
            val lowerPkg = cleanPkg.lowercase()
            if (lowerPkg.contains("inputmethod") ||
                lowerPkg.contains("keyboard") ||
                lowerPkg.contains("gboard") ||
                lowerPkg.contains("swiftkey")
            ) {
                return null
            }
            val lowerClass = className.trim().lowercase()
            val isPip = PIP_CLASS_MARKERS.any { lowerClass.contains(it) }
            val isDedicatedGame = GAME_CLASS_MARKERS.any { lowerClass.contains(it) }
            if (!isPip && !isDedicatedGame && isTransientNonAppWindow(lowerClass)) {
                return null
            }
            if (lowerPkg == "android" && !isPip) {
                return null
            }
            return AccessibilityWindowClassification(
                foregroundPackage = cleanPkg,
                isFullscreenMediaOrGame = isPip || isDedicatedGame,
            )
        }
    }
}
