package com.example.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.Surface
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
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.LandscapeBehavior
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.CutoutDockSide
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandEventCategory
import com.example.domain.model.IslandStage
import com.example.ui.island.DotIslandCapsule
import com.example.ui.theme.DotIslandTheme
import com.example.ui.theme.IslandAccentPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private data class OverlayLayoutConfig(
    val verticalOffsetDp: Float,
    val horizontalOffsetDp: Float,
    val compactHeightDp: Float,
    val landscapeBehavior: LandscapeBehavior,
    val hideWhenStatusBarHidden: Boolean,
    val hideWhenIdle: Boolean,
    val hideOnLockscreen: Boolean,
    val isIdle: Boolean,
    val isScreenInteractive: Boolean,
    val isDeviceLocked: Boolean,
    val stage: IslandStage,
    val transparencyAlpha: Float,
    val renderMode: OverlayRenderMode,
    val expandBelowCamera: Boolean,
    val inlineReplyFocused: Boolean,
    val foregroundCapsuleProfile: AppCapsuleProfile,
    val primaryIsCall: Boolean,
    val isCapsulePaused: Boolean,
    val enableSmartFullscreenSuppression: Boolean,
    val isFullscreenMediaOrGame: Boolean,
)

private data class AppliedWindowSignature(
    val visibility: Int,
    val flags: Int,
    val blurBehindRadius: Int,
    val gravity: Int,
    val x: Int,
    val y: Int,
    val softInputMode: Int,
    val maxWidthDp: Float,
    val maxHeightDp: Float,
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
    private val mainHandler = Handler(Looper.getMainLooper())
    private var observerJob: Job? = null
    private var sleepHideJob: Job? = null
    private var statusBarHidePending: Boolean = false
    private val statusBarHideRunnable = Runnable {
        statusBarHidePending = false
        if (!isDestroyed && !statusBarHiddenByInsets) {
            statusBarHiddenByInsets = true
            syncCurrentLayout()
        }
    }
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isLandscape: Boolean =
        serviceContext.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    private var hasObservedVisibleStatusBar: Boolean = false
    private var statusBarHiddenByInsets: Boolean = false
    private var isDestroyed: Boolean = false
    private var yAnimator: ValueAnimator? = null
    private var targetAnimatedY: Int? = null
    private var lastAppliedSignature: AppliedWindowSignature? = null
    private var lastBlurCheckKey: Triple<Boolean, Boolean, Float>? = null
    private var cachedBlurEnabled: Boolean = false
    private var attachFailed: Boolean = false

    var lastAttachError: String? = null
        private set

    private val nativeBlurActiveState = mutableStateOf(false)
    private val maxBoundsDpState = mutableStateOf(400f to 420f)

    init {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    val isAttached: Boolean
        get() = overlayView != null

    internal val currentViewVisibility: Int?
        get() = overlayView?.visibility

    fun attach() {
        if (isDestroyed) return
        attachFailed = false
        startObservingLayout()

        val prefs = app.eventManager.preferences.value
        val state = app.eventManager.state.value
        val isIdle = state.activeEvents.isEmpty() && state.stage == IslandStage.COMPACT

        if (prefs.hideWhenIdle && isIdle) {
            detachWindowOnly()
            app.refreshOverlayHostStatus()
            return
        }

        if (overlayView != null) {
            syncCurrentLayout()
            app.refreshOverlayHostStatus()
            return
        }
        if (!attachFailed) {
            attachWindowOnly()
        }
    }

    private fun attachWindowOnly() {
        if (isDestroyed || overlayView != null) return

        val dispatcher = IslandActionDispatcher(app)
        val prefs = app.eventManager.preferences.value
        val state = app.eventManager.state.value
        val anchorBelow = shouldAnchorBelowStatusBar(prefs.overlayRenderMode)

        val geometry = computeOverlayGeometry(
            verticalOffsetDp = prefs.verticalOffsetDp,
            horizontalOffsetDp = prefs.horizontalOffsetDp,
            compactHeightDp = prefs.scaledCompactHeightDp(),
            anchorBelowStatusBar = anchorBelow,
            isExpanded = state.stage != IslandStage.COMPACT,
            expandBelowCamera = prefs.expandBelowCamera,
            landscapeBehavior = prefs.effectiveLandscapeBehavior(),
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
            gravity = geometry.gravity
            x = geometry.xPx
            y = geometry.yPx
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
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
                val recorderSnapshot by app.audioRecorder.snapshot.collectAsState()
                val accent = IslandAccentPreset.fromId(currentPrefs.accentColorId).color
                val nativeBlurActive by nativeBlurActiveState
                val maxBounds by maxBoundsDpState
                val appProfile = currentPrefs.capsuleProfileFor(islandState.foregroundPackage)

                DotIslandTheme(
                    accentColor = accent,
                    language = currentPrefs.appLanguage,
                ) {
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
                            recorderSnapshot = recorderSnapshot,
                            visualizerBandsFlow = app.eventManager.audioVisualizerBandsFlow,
                            densityOverride = if (appProfile == AppCapsuleProfile.MINI_CAPSULE) CapsuleDensity.MINI else null,
                            forceFullVisualizer = appProfile == AppCapsuleProfile.FULL_VISUALIZER,
                        )
                    }
                }
            }
        }

        val container = object : FrameLayout(serviceContext) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    app.setInlineReplyFocused(false)
                    if (app.eventManager.state.value.stage != IslandStage.COMPACT) {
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
            setOnApplyWindowInsetsListener { v, insets ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    windowType != WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                ) {
                    val statusBarVisible = insets.isVisible(WindowInsets.Type.statusBars())
                    if (statusBarVisible) {
                        mainHandler.removeCallbacks(statusBarHideRunnable)
                        statusBarHidePending = false
                        hasObservedVisibleStatusBar = true
                        if (statusBarHiddenByInsets) {
                            statusBarHiddenByInsets = false
                            mainHandler.post {
                                if (!isDestroyed) syncCurrentLayout()
                            }
                        }
                    } else if (hasObservedVisibleStatusBar && !statusBarHiddenByInsets) {
                        if (!statusBarHidePending) {
                            statusBarHidePending = true
                            mainHandler.postDelayed(statusBarHideRunnable, 320L)
                        }
                    }
                }
                v.onApplyWindowInsets(insets)
            }
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

        val initialHideForLockOrLandscape = (isLandscape && prefs.effectiveLandscapeBehavior() == LandscapeBehavior.HIDE) ||
            (prefs.hideOnLockscreen && state.isDeviceLocked)
        val initialAppProfile = prefs.capsuleProfileFor(state.foregroundPackage)
        val initialPrimaryIsCall = state.primaryEvent?.category == IslandEventCategory.CALL
        val initialHideForAppProfile = initialAppProfile == AppCapsuleProfile.HIDE_IN_APP &&
            !state.isDeviceLocked &&
            !initialPrimaryIsCall
        val initialHideForPause = state.isCapsulePaused && !initialPrimaryIsCall
        val initialHideForStatusBar = prefs.hideWhenStatusBarHidden && statusBarHiddenByInsets
        val initialHideForSmartFullscreen = prefs.enableSmartFullscreenSuppression &&
            state.isFullscreenMediaOrGame &&
            !initialPrimaryIsCall
        val initialHideImmediate = initialHideForLockOrLandscape ||
            initialHideForStatusBar ||
            initialHideForSmartFullscreen ||
            initialHideForAppProfile ||
            initialHideForPause
        if (initialHideImmediate) {
            container.visibility = if (initialHideForLockOrLandscape || initialHideForPause) View.GONE else View.INVISIBLE
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else if (!state.isScreenInteractive) {
            container.visibility = View.GONE
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        overlayView = container
        lastAttachError = null
        attachFailed = false
        val added = runCatching {
            windowManager.addView(container, params)
            true
        }.getOrElse { err ->
            android.util.Log.e("OverlayWindowHost", "Failed to add overlay view (type=$windowType)", err)
            lastAttachError = err.message ?: err::class.java.simpleName
            attachFailed = true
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
            syncCurrentLayout(state.stage)
            container.post {
                if (!isDestroyed && overlayView === container && container.isAttachedToWindow) {
                    syncCurrentLayout()
                }
            }
        }
        app.refreshOverlayHostStatus()
    }

    fun reattach() {
        detach()
        attach()
    }

    private fun detachWindowOnly() {
        sleepHideJob?.cancel()
        sleepHideJob = null
        mainHandler.removeCallbacks(statusBarHideRunnable)
        statusBarHidePending = false
        yAnimator?.cancel()
        yAnimator = null
        targetAnimatedY = null
        hasObservedVisibleStatusBar = false
        statusBarHiddenByInsets = false
        lastAppliedSignature = null
        lastBlurCheckKey = null
        cachedBlurEnabled = false
        app.setInlineReplyFocused(false)
        overlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { runCatching { windowManager.removeView(view) } }
        }
        overlayView = null
        layoutParams = null
        attachFailed = false
        if (!isDestroyed) {
            if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            }
            if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
        }
    }

    fun detach() {
        observerJob?.cancel()
        observerJob = null
        detachWindowOnly()
        app.refreshOverlayHostStatus()
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        syncCurrentLayout()
    }

    fun destroy() {
        isDestroyed = true
        sleepHideJob?.cancel()
        sleepHideJob = null
        mainHandler.removeCallbacksAndMessages(null)
        statusBarHidePending = false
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

    private data class LayoutPrefsSlice(
        val verticalOffsetDp: Float,
        val horizontalOffsetDp: Float,
        val compactHeightDp: Float,
        val landscapeBehavior: LandscapeBehavior,
        val hideWhenStatusBarHidden: Boolean,
        val hideWhenIdle: Boolean,
        val hideOnLockscreen: Boolean,
        val transparencyAlpha: Float,
        val renderMode: OverlayRenderMode,
        val expandBelowCamera: Boolean,
        val enableSmartFullscreenSuppression: Boolean,
        val appCapsuleProfiles: Map<String, AppCapsuleProfile>,
    )

    private data class LayoutStateSlice(
        val isIdle: Boolean,
        val isScreenInteractive: Boolean,
        val isDeviceLocked: Boolean,
        val stage: IslandStage,
        val foregroundPackage: String?,
        val primaryIsCall: Boolean,
        val isCapsulePaused: Boolean,
        val isFullscreenMediaOrGame: Boolean,
    )

    private fun startObservingLayout() {
        if (observerJob?.isActive == true) return
        observerJob = hostScope.launch {
            val prefsSliceFlow = app.eventManager.preferences
                .map { prefs ->
                    LayoutPrefsSlice(
                        verticalOffsetDp = prefs.verticalOffsetDp,
                        horizontalOffsetDp = prefs.horizontalOffsetDp,
                        compactHeightDp = prefs.scaledCompactHeightDp(),
                        landscapeBehavior = prefs.effectiveLandscapeBehavior(),
                        hideWhenStatusBarHidden = prefs.hideWhenStatusBarHidden,
                        hideWhenIdle = prefs.hideWhenIdle,
                        hideOnLockscreen = prefs.hideOnLockscreen,
                        transparencyAlpha = prefs.transparencyAlpha,
                        renderMode = prefs.overlayRenderMode,
                        expandBelowCamera = prefs.expandBelowCamera,
                        enableSmartFullscreenSuppression = prefs.enableSmartFullscreenSuppression,
                        appCapsuleProfiles = prefs.appCapsuleProfiles,
                    )
                }
                .distinctUntilChanged()

            val stateSliceFlow = app.eventManager.state
                .map { state ->
                    LayoutStateSlice(
                        isIdle = state.activeEvents.isEmpty() && state.stage == IslandStage.COMPACT,
                        isScreenInteractive = state.isScreenInteractive,
                        isDeviceLocked = state.isDeviceLocked,
                        stage = state.stage,
                        foregroundPackage = state.foregroundPackage,
                        primaryIsCall = state.primaryEvent?.category == IslandEventCategory.CALL,
                        isCapsulePaused = state.isCapsulePaused,
                        isFullscreenMediaOrGame = state.isFullscreenMediaOrGame,
                    )
                }
                .distinctUntilChanged()

            combine(
                prefsSliceFlow,
                stateSliceFlow,
                app.inlineReplyFocused,
            ) { prefsSlice, stateSlice, inlineReplyFocused ->
                val fgPkg = stateSlice.foregroundPackage?.trim().orEmpty()
                val fgProfile = if (fgPkg.isBlank()) {
                    AppCapsuleProfile.FOLLOW_GLOBAL
                } else {
                    prefsSlice.appCapsuleProfiles[fgPkg] ?: AppCapsuleProfile.FOLLOW_GLOBAL
                }
                OverlayLayoutConfig(
                    verticalOffsetDp = prefsSlice.verticalOffsetDp,
                    horizontalOffsetDp = prefsSlice.horizontalOffsetDp,
                    compactHeightDp = prefsSlice.compactHeightDp,
                    landscapeBehavior = prefsSlice.landscapeBehavior,
                    hideWhenStatusBarHidden = prefsSlice.hideWhenStatusBarHidden,
                    hideWhenIdle = prefsSlice.hideWhenIdle,
                    hideOnLockscreen = prefsSlice.hideOnLockscreen,
                    isIdle = stateSlice.isIdle,
                    isScreenInteractive = stateSlice.isScreenInteractive,
                    isDeviceLocked = stateSlice.isDeviceLocked,
                    stage = stateSlice.stage,
                    transparencyAlpha = prefsSlice.transparencyAlpha,
                    renderMode = prefsSlice.renderMode,
                    expandBelowCamera = prefsSlice.expandBelowCamera,
                    inlineReplyFocused = inlineReplyFocused,
                    foregroundCapsuleProfile = fgProfile,
                    primaryIsCall = stateSlice.primaryIsCall,
                    isCapsulePaused = stateSlice.isCapsulePaused,
                    enableSmartFullscreenSuppression = prefsSlice.enableSmartFullscreenSuppression,
                    isFullscreenMediaOrGame = stateSlice.isFullscreenMediaOrGame,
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
                compactHeightDp = p.scaledCompactHeightDp(),
                landscapeBehavior = p.effectiveLandscapeBehavior(),
                hideWhenStatusBarHidden = p.hideWhenStatusBarHidden,
                hideWhenIdle = p.hideWhenIdle,
                hideOnLockscreen = p.hideOnLockscreen,
                isIdle = isIdle,
                isScreenInteractive = s.isScreenInteractive,
                isDeviceLocked = s.isDeviceLocked,
                stage = stage,
                transparencyAlpha = p.transparencyAlpha,
                renderMode = p.overlayRenderMode,
                expandBelowCamera = p.expandBelowCamera,
                inlineReplyFocused = app.inlineReplyFocused.value,
                foregroundCapsuleProfile = p.capsuleProfileFor(s.foregroundPackage),
                primaryIsCall = s.primaryEvent?.category == IslandEventCategory.CALL,
                isCapsulePaused = s.isCapsulePaused,
                enableSmartFullscreenSuppression = p.enableSmartFullscreenSuppression,
                isFullscreenMediaOrGame = s.isFullscreenMediaOrGame,
            ),
        )
    }

    private fun shouldAnchorBelowStatusBar(renderMode: OverlayRenderMode): Boolean {
        return renderMode == OverlayRenderMode.BELOW_STATUS_BAR
    }

    private fun updateOverlayLayout(cfg: OverlayLayoutConfig) {
        if (cfg.hideWhenIdle && cfg.isIdle) {
            if (overlayView != null) {
                detachWindowOnly()
                app.refreshOverlayHostStatus()
            }
            return
        }
        if (overlayView == null && !attachFailed && !isDestroyed) {
            attachWindowOnly()
        }
        val view = overlayView ?: return
        val params = layoutParams ?: return
        sleepHideJob?.cancel()
        sleepHideJob = null

        val hideForLockOrLandscape = (isLandscape && cfg.landscapeBehavior == LandscapeBehavior.HIDE) ||
            (cfg.hideOnLockscreen && cfg.isDeviceLocked)
        val hideForAppProfile = cfg.foregroundCapsuleProfile == AppCapsuleProfile.HIDE_IN_APP &&
            !cfg.isDeviceLocked &&
            !cfg.primaryIsCall
        val hideForPause = cfg.isCapsulePaused && !cfg.primaryIsCall
        val hideForStatusBar = cfg.hideWhenStatusBarHidden && statusBarHiddenByInsets
        val hideForSmartFullscreen = cfg.enableSmartFullscreenSuppression &&
            cfg.isFullscreenMediaOrGame &&
            !cfg.primaryIsCall
        val hideImmediate = hideForLockOrLandscape || hideForStatusBar || hideForSmartFullscreen || hideForAppProfile || hideForPause
        val isSleeping = !cfg.isScreenInteractive

        if (hideImmediate) {
            if (cfg.stage != IslandStage.COMPACT) {
                app.eventManager.collapseToCompact()
            }
            // Keep View.INVISIBLE when hidden solely by immersive status bar so WindowInsets still dispatch on exit
            view.visibility = if (hideForLockOrLandscape || hideForPause) View.GONE else View.INVISIBLE
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        } else if (isSleeping) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            if (view.visibility == View.VISIBLE) {
                sleepHideJob = hostScope.launch {
                    delay(180L)
                    val currentView = overlayView ?: return@launch
                    val currentParams = layoutParams ?: return@launch
                    if (!isDestroyed && !app.eventManager.state.value.isScreenInteractive) {
                        currentView.visibility = View.GONE
                        lastAppliedSignature = lastAppliedSignature?.copy(visibility = View.GONE)
                        if (currentView.isAttachedToWindow) {
                            runCatching { windowManager.updateViewLayout(currentView, currentParams) }
                        }
                    }
                }
            }
        } else {
            view.visibility = View.VISIBLE
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            if (cfg.stage != IslandStage.COMPACT) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            }
        }

        val allowImeFocus = cfg.inlineReplyFocused &&
            !hideImmediate &&
            !isSleeping &&
            (cfg.stage == IslandStage.INTERACTIVE_EXPANDED || cfg.stage == IslandStage.FULL_PANEL)
        if (allowImeFocus) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        } else {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            if (cfg.inlineReplyFocused) {
                app.setInlineReplyFocused(false)
            }
        }

        var nativeBlurActive = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wantBlur = !hideImmediate &&
                !isSleeping &&
                cfg.stage != IslandStage.COMPACT &&
                cfg.transparencyAlpha < 0.98f
            val blurKey = Triple(wantBlur, cfg.stage == IslandStage.FULL_PANEL, cfg.transparencyAlpha)
            if (wantBlur) {
                if (lastBlurCheckKey?.first != true) {
                    cachedBlurEnabled = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
                }
                lastBlurCheckKey = blurKey
            } else {
                cachedBlurEnabled = false
                lastBlurCheckKey = blurKey
            }
            if (wantBlur && cachedBlurEnabled) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.blurBehindRadius = if (cfg.stage == IslandStage.FULL_PANEL) 28 else 18
                nativeBlurActive = true
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.blurBehindRadius = 0
            }
        }
        if (nativeBlurActiveState.value != nativeBlurActive) {
            nativeBlurActiveState.value = nativeBlurActive
        }

        val anchorBelow = shouldAnchorBelowStatusBar(cfg.renderMode)
        val geometry = computeOverlayGeometry(
            verticalOffsetDp = cfg.verticalOffsetDp,
            horizontalOffsetDp = cfg.horizontalOffsetDp,
            compactHeightDp = cfg.compactHeightDp,
            anchorBelowStatusBar = anchorBelow,
            isExpanded = cfg.stage != IslandStage.COMPACT,
            expandBelowCamera = cfg.expandBelowCamera,
            landscapeBehavior = cfg.landscapeBehavior,
        )
        val nextBounds = geometry.maxAvailableWidthDp to geometry.maxAvailableHeightDp
        if (maxBoundsDpState.value != nextBounds) {
            maxBoundsDpState.value = nextBounds
        }
        params.gravity = geometry.gravity
        params.x = geometry.xPx

        val currentY = params.y
        val destY = geometry.yPx
        if (!view.isAttachedToWindow) {
            yAnimator?.cancel()
            params.y = destY
            targetAnimatedY = destY
            lastAppliedSignature = null
            return
        }

        val nextSignature = AppliedWindowSignature(
            visibility = view.visibility,
            flags = params.flags,
            blurBehindRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) params.blurBehindRadius else 0,
            gravity = params.gravity,
            x = params.x,
            y = destY,
            softInputMode = params.softInputMode,
            maxWidthDp = geometry.maxAvailableWidthDp,
            maxHeightDp = geometry.maxAvailableHeightDp,
        )

        if (currentY == destY || Looper.myLooper() == null) {
            yAnimator?.cancel()
            params.y = destY
            targetAnimatedY = destY
            if (lastAppliedSignature != nextSignature) {
                lastAppliedSignature = nextSignature
                runCatching { windowManager.updateViewLayout(view, params) }
            }
        } else if (targetAnimatedY != destY) {
            targetAnimatedY = destY
            yAnimator?.cancel()
            lastAppliedSignature = nextSignature.copy(y = currentY)
            runCatching { windowManager.updateViewLayout(view, params) }
            yAnimator = ValueAnimator.ofInt(currentY, destY).apply {
                duration = 195L
                interpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                addUpdateListener { anim ->
                    val currentView = overlayView ?: return@addUpdateListener
                    val currentParams = layoutParams ?: return@addUpdateListener
                    if (!currentView.isAttachedToWindow || isDestroyed) return@addUpdateListener
                    val stepY = anim.animatedValue as Int
                    currentParams.y = stepY
                    lastAppliedSignature = nextSignature.copy(y = stepY)
                    runCatching { windowManager.updateViewLayout(currentView, currentParams) }
                }
                start()
            }
        } else if (lastAppliedSignature != nextSignature) {
            lastAppliedSignature = nextSignature
            runCatching { windowManager.updateViewLayout(view, params) }
        }
        if (allowImeFocus && view.isAttachedToWindow) {
            view.requestFocus()
        }
    }

    private fun computeOverlayGeometry(
        verticalOffsetDp: Float,
        horizontalOffsetDp: Float,
        compactHeightDp: Float,
        anchorBelowStatusBar: Boolean,
        isExpanded: Boolean,
        expandBelowCamera: Boolean,
        landscapeBehavior: LandscapeBehavior,
    ): OverlayPositionResult {
        val dm = serviceContext.resources.displayMetrics
        val density = dm.density
        var displayWidthPx = dm.widthPixels
        var displayHeightPx = dm.heightPixels
        var cutoutCenterY: Int? = null
        var cutoutCenterX: Int? = null
        var cutoutHeight = 0
        var cutoutBottom: Int? = null
        var cutoutLeftWidth = 0
        var cutoutRightWidth = 0
        var cutoutSideCenterY: Int? = null
        var safeInsetTop = 0
        var statusBarTop = 0
        var navBarBottom = 0

        val displayRotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { serviceContext.display?.rotation }.getOrNull() ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            runCatching { windowManager.defaultDisplay?.rotation }.getOrNull() ?: Surface.ROTATION_0
        }

        var cutoutDockSide = CutoutDockSide.CENTER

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
            val leftRect = cutout?.boundingRectLeft
            if (leftRect != null && !leftRect.isEmpty) {
                cutoutLeftWidth = leftRect.width()
                cutoutSideCenterY = leftRect.centerY()
            }
            val rightRect = cutout?.boundingRectRight
            if (rightRect != null && !rightRect.isEmpty) {
                cutoutRightWidth = rightRect.width()
                if (cutoutSideCenterY == null) {
                    cutoutSideCenterY = rightRect.centerY()
                }
            }
            safeInsetTop = cutout?.safeInsetTop ?: 0
            val statusInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            val navInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            statusBarTop = statusInsets.top
            navBarBottom = navInsets.bottom

            cutoutDockSide = when {
                cutoutRightWidth > cutoutLeftWidth -> CutoutDockSide.RIGHT
                cutoutLeftWidth > cutoutRightWidth -> CutoutDockSide.LEFT
                isLandscape && displayRotation == Surface.ROTATION_270 -> CutoutDockSide.RIGHT
                isLandscape && displayRotation == Surface.ROTATION_90 -> CutoutDockSide.LEFT
                else -> CutoutDockSide.CENTER
            }

            val primaryCutoutRect = when {
                topRect != null && !topRect.isEmpty -> topRect
                leftRect != null && !leftRect.isEmpty -> leftRect
                rightRect != null && !rightRect.isEmpty -> rightRect
                else -> null
            }
            app.eventManager.updateCutoutTelemetry(
                CutoutTelemetry(
                    hasCutout = primaryCutoutRect != null,
                    screenWidthPx = displayWidthPx,
                    screenHeightPx = displayHeightPx,
                    density = density,
                    cutoutLeftPx = primaryCutoutRect?.left ?: 0,
                    cutoutTopPx = primaryCutoutRect?.top ?: 0,
                    cutoutWidthPx = primaryCutoutRect?.width() ?: 0,
                    cutoutHeightPx = primaryCutoutRect?.height() ?: 0,
                    safeTopInsetPx = safeInsetTop,
                    displayRotation = displayRotation,
                    cutoutSide = cutoutDockSide,
                ),
            )
        } else {
            val resId = serviceContext.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) {
                statusBarTop = serviceContext.resources.getDimensionPixelSize(resId)
            }
            cutoutDockSide = when {
                isLandscape && displayRotation == Surface.ROTATION_270 -> CutoutDockSide.RIGHT
                isLandscape && displayRotation == Surface.ROTATION_90 -> CutoutDockSide.LEFT
                else -> CutoutDockSide.CENTER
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
            landscapeBehavior = landscapeBehavior,
            cutoutLeftWidth = cutoutLeftWidth,
            cutoutRightWidth = cutoutRightWidth,
            cutoutSideCenterY = cutoutSideCenterY,
            displayRotation = displayRotation,
            cutoutDockSide = cutoutDockSide,
        )
    }
}
