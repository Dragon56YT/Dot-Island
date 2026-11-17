package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.DotIslandApplication
import com.example.MainActivity
import com.example.R
import com.example.core.system.PermissionsChecker
import com.example.domain.model.IslandStage
import com.example.ui.island.DotIslandCapsule
import com.example.ui.theme.DotIslandTheme
import com.example.ui.theme.IslandAccentPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private data class OverlayLayoutConfig(
    val verticalOffsetDp: Float,
    val horizontalOffsetDp: Float,
    val compactHeightDp: Float,
    val hideLandscape: Boolean,
    val hideWhenIdle: Boolean,
    val isIdle: Boolean,
    val stage: IslandStage,
    val transparencyAlpha: Float,
)

class DotIslandOverlayService :
    Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isLandscape: Boolean = false
    private var isServiceDestroyed: Boolean = false

    private val nativeBlurActiveState = mutableStateOf(false)
    private val maxBoundsDpState = mutableStateOf(400f to 420f)

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        createNotificationChannel()
        startAsForeground()

        if (!PermissionsChecker.snapshot(this).overlayGranted) {
            stopSelf()
            return
        }

        attachOverlayView()
        observePreferencesForPositionAndVisibility()

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_OVERLAY) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!PermissionsChecker.snapshot(this).overlayGranted) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REATTACH_OVERLAY) {
            attachOverlayView()
        } else if (overlayView == null) {
            attachOverlayView()
        }
        syncCurrentLayout()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        syncCurrentLayout()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isServiceDestroyed = true
        serviceScope.cancel()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        detachOverlayView()
        store.clear()
        super.onDestroy()
    }

    private fun detachOverlayView() {
        overlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { runCatching { windowManager.removeView(view) } }
        }
        overlayView = null
        layoutParams = null
    }

    private fun attachOverlayView() {
        if (isServiceDestroyed) return
        if (overlayView != null) {
            detachOverlayView()
        }

        val app = application as DotIslandApplication
        val dispatcher = IslandActionDispatcher(app)
        val prefs = app.eventManager.preferences.value
        val state = app.eventManager.state.value

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val geometry = computeOverlayGeometry(prefs.verticalOffsetDp, prefs.horizontalOffsetDp, prefs.compactHeightDp)
        maxBoundsDpState.value = geometry.maxAvailableWidthDp to geometry.maxAvailableHeightDp

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = geometry.xPx
            y = geometry.yPx
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@DotIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@DotIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DotIslandOverlayService)

            setContent {
                val islandState by app.eventManager.state.collectAsState()
                val currentPrefs by app.eventManager.preferences.collectAsState()
                val accent = IslandAccentPreset.fromId(currentPrefs.accentColorId).color
                val nativeBlurActive by nativeBlurActiveState
                val maxBounds by maxBoundsDpState

                DotIslandTheme(accentColor = accent) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DotIslandCapsule(
                            state = islandState,
                            prefs = currentPrefs,
                            callbacks = dispatcher,
                            showCameraCutoutHole = currentPrefs.showCameraCutoutHole,
                            nativeBlurActive = nativeBlurActive,
                            maxAvailableWidthDp = maxBounds.first,
                            maxAvailableHeightDp = maxBounds.second,
                        )
                    }
                }
            }
        }
        val container = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    if (visibility == View.VISIBLE && app.eventManager.state.value.stage != IslandStage.COMPACT) {
                        app.eventManager.collapseToCompact()
                    }
                    return false
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            setViewTreeLifecycleOwner(this@DotIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@DotIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DotIslandOverlayService)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        overlayView = container
        runCatching { windowManager.addView(container, params) }
            .onFailure {
                overlayView = null
                layoutParams = null
            }
        syncCurrentLayout(state.stage)
    }

    private fun observePreferencesForPositionAndVisibility() {
        val app = application as DotIslandApplication
        serviceScope.launch {
            combine(
                app.eventManager.preferences,
                app.eventManager.state,
            ) { prefs, state ->
                val isIdle = state.activeEvents.isEmpty() && state.stage == IslandStage.COMPACT
                OverlayLayoutConfig(
                    verticalOffsetDp = prefs.verticalOffsetDp,
                    horizontalOffsetDp = prefs.horizontalOffsetDp,
                    compactHeightDp = prefs.compactHeightDp,
                    hideLandscape = prefs.hideInLandscapeFullscreen,
                    hideWhenIdle = prefs.hideWhenIdle,
                    isIdle = isIdle,
                    stage = state.stage,
                    transparencyAlpha = prefs.transparencyAlpha,
                )
            }
                .distinctUntilChanged()
                .collect { cfg ->
                    updateOverlayLayout(cfg)
                }
        }
    }

    private fun syncCurrentLayout(stageOverride: IslandStage? = null) {
        val app = application as DotIslandApplication
        val p = app.eventManager.preferences.value
        val s = app.eventManager.state.value
        val stage = stageOverride ?: s.stage
        val isIdle = s.activeEvents.isEmpty() && stage == IslandStage.COMPACT
        updateOverlayLayout(
            OverlayLayoutConfig(
                verticalOffsetDp = p.verticalOffsetDp,
                horizontalOffsetDp = p.horizontalOffsetDp,
                compactHeightDp = p.compactHeightDp,
                hideLandscape = p.hideInLandscapeFullscreen,
                hideWhenIdle = p.hideWhenIdle,
                isIdle = isIdle,
                stage = stage,
                transparencyAlpha = p.transparencyAlpha,
            ),
        )
    }

    private fun updateOverlayLayout(cfg: OverlayLayoutConfig) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val shouldHide = (isLandscape && cfg.hideLandscape) || (cfg.hideWhenIdle && cfg.isIdle)
        view.visibility = if (shouldHide) View.GONE else View.VISIBLE

        if (shouldHide) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            if (cfg.stage != IslandStage.COMPACT) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            }
        }

        var nativeBlurActive = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurEnabled = !shouldHide &&
                cfg.stage != IslandStage.COMPACT &&
                cfg.transparencyAlpha < 0.98f &&
                runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
            if (blurEnabled) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.blurBehindRadius = if (cfg.stage == IslandStage.FULL_PANEL) 28 else 18
                nativeBlurActive = true
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.blurBehindRadius = 0
            }
        }
        nativeBlurActiveState.value = nativeBlurActive

        val geometry = computeOverlayGeometry(cfg.verticalOffsetDp, cfg.horizontalOffsetDp, cfg.compactHeightDp)
        maxBoundsDpState.value = geometry.maxAvailableWidthDp to geometry.maxAvailableHeightDp
        params.x = geometry.xPx
        params.y = geometry.yPx
        if (view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun computeOverlayGeometry(
        verticalOffsetDp: Float,
        horizontalOffsetDp: Float,
        compactHeightDp: Float,
    ): OverlayPositionResult {
        val dm = resources.displayMetrics
        val density = dm.density
        var displayWidthPx = dm.widthPixels
        var displayHeightPx = dm.heightPixels
        var cutoutCenterY: Int? = null
        var cutoutCenterX: Int? = null
        var cutoutHeight = 0
        var safeInsetTop = 0
        var statusBarTop = 0
        var navBarBottom = 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            displayWidthPx = metrics.bounds.width()
            displayHeightPx = metrics.bounds.height()
            val insets = metrics.windowInsets
            val cutout = insets.displayCutout
            val topRect = cutout?.boundingRectTop
            if (topRect != null && !topRect.isEmpty) {
                cutoutHeight = topRect.height()
                cutoutCenterY = topRect.centerY()
                cutoutCenterX = topRect.centerX()
            }
            safeInsetTop = cutout?.safeInsetTop ?: 0
            val statusInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            val navInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            statusBarTop = statusInsets.top
            navBarBottom = navInsets.bottom
        } else {
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) {
                statusBarTop = resources.getDimensionPixelSize(resId)
            }
        }

        return OverlayPositionCalculator.calculate(
            displayWidthPx = displayWidthPx,
            displayHeightPx = displayHeightPx,
            density = density,
            verticalOffsetDp = verticalOffsetDp,
            horizontalOffsetDp = horizontalOffsetDp,
            compactHeightDp = compactHeightDp,
            cutoutTopRectCenterY = cutoutCenterY,
            cutoutTopRectCenterX = cutoutCenterX,
            cutoutTopRectHeight = cutoutHeight,
            safeInsetTop = safeInsetTop,
            statusBarTopInset = statusBarTop,
            navigationBarBottomInset = navBarBottom,
            isLandscape = isLandscape,
        )
    }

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

    private fun startAsForeground() {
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
            .setSmallIcon(R.drawable.ic_dot_island_fg_1794900465789)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val ACTION_REATTACH_OVERLAY = "com.example.action.REATTACH_OVERLAY"
        const val ACTION_STOP_OVERLAY = "com.example.action.STOP_OVERLAY"
        private const val CHANNEL_ID = "dot_island_core_channel"
        private const val NOTIFICATION_ID = 5001
    }
}
