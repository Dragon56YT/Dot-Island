package com.example.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.PathInterpolator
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
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.IslandStage
import com.example.ui.island.DotIslandCapsule
import com.example.ui.theme.DotIslandTheme
import com.example.ui.theme.IslandAccentPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    val renderMode: OverlayRenderMode,
    val expandBelowCamera: Boolean,
)

class OverlayWindowHost(
    private val serviceContext: Context,
    private val app: DotIslandApplication,
    private val windowType: Int,
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val hostScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val windowManager = serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var observerJob: Job? = null
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isLandscape: Boolean =
        serviceContext.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    private var isDestroyed: Boolean = false
    private var yAnimator: ValueAnimator? = null
    private var targetAnimatedY: Int? = null

    private val nativeBlurActiveState = mutableStateOf(false)
    private val maxBoundsDpState = mutableStateOf(400f to 420f)

    init {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    val isAttached: Boolean
        get() = overlayView != null

    fun attach() {
        if (isDestroyed) return
        if (overlayView != null) {
            syncCurrentLayout()
            return
        }

        val dispatcher = IslandActionDispatcher(app)
        val prefs = app.eventManager.preferences.value
        val state = app.eventManager.state.value
        val anchorBelow = shouldAnchorBelowStatusBar(prefs.overlayRenderMode)

        val geometry = computeOverlayGeometry(
            verticalOffsetDp = prefs.verticalOffsetDp,
            horizontalOffsetDp = prefs.horizontalOffsetDp,
            compactHeightDp = prefs.compactHeightDp,
            anchorBelowStatusBar = anchorBelow,
            isExpanded = state.stage != IslandStage.COMPACT,
            expandBelowCamera = prefs.expandBelowCamera,
        )
        targetAnimatedY = geometry.yPx
        maxBoundsDpState.value = geometry.maxAvailableWidthDp to geometry.maxAvailableHeightDp

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = geometry.xPx
            y = geometry.yPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val composeView = ComposeView(serviceContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeViewModelStoreOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)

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

        val container = object : FrameLayout(serviceContext) {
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
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeViewModelStoreOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

        overlayView = container
        val added = runCatching {
            windowManager.addView(container, params)
            true
        }.getOrElse {
            overlayView = null
            layoutParams = null
            false
        }

        if (added) {
            if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            }
            if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            startObservingLayout()
            syncCurrentLayout(state.stage)
        }
    }

    fun reattach() {
        detach()
        attach()
    }

    fun detach() {
        yAnimator?.cancel()
        yAnimator = null
        targetAnimatedY = null
        observerJob?.cancel()
        observerJob = null
        overlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { runCatching { windowManager.removeView(view) } }
        }
        overlayView = null
        layoutParams = null
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        syncCurrentLayout()
    }

    fun destroy() {
        isDestroyed = true
        observerJob?.cancel()
        observerJob = null
        hostScope.cancel()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        detach()
        store.clear()
    }

    private fun startObservingLayout() {
        if (observerJob?.isActive == true) return
        observerJob = hostScope.launch {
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
                    renderMode = prefs.overlayRenderMode,
                    expandBelowCamera = prefs.expandBelowCamera,
                )
            }
                .distinctUntilChanged()
                .collect { cfg ->
                    updateOverlayLayout(cfg)
                }
        }
    }

    fun syncCurrentLayout(stageOverride: IslandStage? = null) {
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
                renderMode = p.overlayRenderMode,
                expandBelowCamera = p.expandBelowCamera,
            ),
        )
    }

    private fun shouldAnchorBelowStatusBar(renderMode: OverlayRenderMode): Boolean {
        return renderMode == OverlayRenderMode.BELOW_STATUS_BAR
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

        val anchorBelow = shouldAnchorBelowStatusBar(cfg.renderMode)
        val geometry = computeOverlayGeometry(
            verticalOffsetDp = cfg.verticalOffsetDp,
            horizontalOffsetDp = cfg.horizontalOffsetDp,
            compactHeightDp = cfg.compactHeightDp,
            anchorBelowStatusBar = anchorBelow,
            isExpanded = cfg.stage != IslandStage.COMPACT,
            expandBelowCamera = cfg.expandBelowCamera,
        )
        maxBoundsDpState.value = geometry.maxAvailableWidthDp to geometry.maxAvailableHeightDp
        params.x = geometry.xPx

        val currentY = params.y
        val destY = geometry.yPx
        if (!view.isAttachedToWindow) {
            yAnimator?.cancel()
            params.y = destY
            targetAnimatedY = destY
            return
        }

        if (currentY == destY || Looper.myLooper() == null) {
            yAnimator?.cancel()
            params.y = destY
            targetAnimatedY = destY
            runCatching { windowManager.updateViewLayout(view, params) }
        } else if (targetAnimatedY != destY) {
            targetAnimatedY = destY
            yAnimator?.cancel()
            // Flush flags/blur/width immediately before sliding Y cleanly below camera cutout
            runCatching { windowManager.updateViewLayout(view, params) }
            yAnimator = ValueAnimator.ofInt(currentY, destY).apply {
                duration = 195L
                interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                addUpdateListener { anim ->
                    val currentView = overlayView ?: return@addUpdateListener
                    val currentParams = layoutParams ?: return@addUpdateListener
                    if (!currentView.isAttachedToWindow || isDestroyed) return@addUpdateListener
                    currentParams.y = anim.animatedValue as Int
                    runCatching { windowManager.updateViewLayout(currentView, currentParams) }
                }
                start()
            }
        } else {
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun computeOverlayGeometry(
        verticalOffsetDp: Float,
        horizontalOffsetDp: Float,
        compactHeightDp: Float,
        anchorBelowStatusBar: Boolean,
        isExpanded: Boolean,
        expandBelowCamera: Boolean,
    ): OverlayPositionResult {
        val dm = serviceContext.resources.displayMetrics
        val density = dm.density
        var displayWidthPx = dm.widthPixels
        var displayHeightPx = dm.heightPixels
        var cutoutCenterY: Int? = null
        var cutoutCenterX: Int? = null
        var cutoutHeight = 0
        var cutoutBottom: Int? = null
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
                cutoutBottom = topRect.bottom
            }
            safeInsetTop = cutout?.safeInsetTop ?: 0
            val statusInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            val navInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            statusBarTop = statusInsets.top
            navBarBottom = navInsets.bottom
        } else {
            val resId = serviceContext.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) {
                statusBarTop = serviceContext.resources.getDimensionPixelSize(resId)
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
            cutoutTopRectBottom = cutoutBottom,
            safeInsetTop = safeInsetTop,
            statusBarTopInset = statusBarTop,
            navigationBarBottomInset = navBarBottom,
            isLandscape = isLandscape,
            anchorBelowStatusBar = anchorBelowStatusBar,
            isExpanded = isExpanded,
            expandBelowCamera = expandBelowCamera,
        )
    }
}
