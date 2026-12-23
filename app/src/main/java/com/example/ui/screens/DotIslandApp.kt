package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.OverlayHostStatus
import com.example.R
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.OtaDownloadState
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.AppNotificationRule
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.NavStrings
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.theme.DotIslandTheme
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import com.example.ui.viewmodel.DotIslandViewModel
import java.io.File
import java.util.Locale

object NavRoutes {
    const val HOME = "home"
    const val APPEARANCE = "appearance"
    const val CALIBRATOR = "calibrator"
    const val BEHAVIOR = "behavior"
    const val APPS = "apps"
    const val LAB = "lab"
    const val PERMISSIONS = "permissions"
}

private data class NavTabItem(
    val route: String,
    val labelSelector: (NavStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopTabs = listOf(
    NavTabItem(NavRoutes.HOME, { it.home }, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    NavTabItem(NavRoutes.APPEARANCE, { it.appearance }, Icons.Rounded.Palette, Icons.Outlined.Palette, "tab_appearance"),
    NavTabItem(NavRoutes.BEHAVIOR, { it.behavior }, Icons.Rounded.Tune, Icons.Outlined.Tune, "tab_behavior"),
    NavTabItem(NavRoutes.LAB, { it.motion }, Icons.Rounded.AutoAwesomeMotion, Icons.Outlined.AutoAwesomeMotion, "tab_animations"),
    NavTabItem(NavRoutes.PERMISSIONS, { it.system }, Icons.Rounded.Security, Icons.Outlined.Security, "tab_permissions"),
)

@Composable
fun DotIslandApp(viewModel: DotIslandViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val islandState by viewModel.islandState.collectAsStateWithLifecycle()
    val previewStage by viewModel.previewStage.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val overlayHostStatus by viewModel.overlayHostStatus.collectAsStateWithLifecycle()
    val overlayHostError by viewModel.overlayHostError.collectAsStateWithLifecycle()
    val timerSnapshot by viewModel.timerSnapshot.collectAsStateWithLifecycle()
    val timerSnapshots by viewModel.timerSnapshots.collectAsStateWithLifecycle()
    val recorderSnapshot by viewModel.recorderSnapshot.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val updateCheckLoading by viewModel.updateCheckLoading.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val otaDownloadState by viewModel.otaDownloadState.collectAsStateWithLifecycle()
    val showStartupOtaPrompt by viewModel.showStartupOtaPrompt.collectAsStateWithLifecycle()
    val showPostUpdateFeedbackDialog by viewModel.showPostUpdateFeedbackDialog.collectAsStateWithLifecycle()
    val canUndoGeometry by viewModel.canUndoGeometry.collectAsStateWithLifecycle()
    val configTransferStatus by viewModel.configTransferStatus.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
        val currentOta = otaDownloadState
        if (currentOta is OtaDownloadState.PermissionRequired &&
            GitHubUpdateChecker.canInstallPackages(context)
        ) {
            viewModel.retryInstallDownloadedApk(currentOta.apkFile)
        }
    }

    val accent = IslandAccentPreset.fromId(prefs.accentColorId).color

    DotIslandTheme(
        accentColor = accent,
        language = prefs.appLanguage,
    ) {
        if (!prefs.onboardingCompleted) {
            OnboardingScreen(
                permissions = permissions,
                selectedLanguage = prefs.appLanguage,
                onLanguageChange = viewModel::setAppLanguage,
                onRefreshPermissions = viewModel::refreshPermissions,
                onComplete = viewModel::completeOnboarding,
                onImportConfigJson = viewModel::importConfigJson,
                configTransferStatus = configTransferStatus,
                onSetConfigTransferStatus = viewModel::setConfigTransferStatus,
                onCompleteWithPreset = viewModel::completeOnboarding,
            )
            return@DotIslandTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

        val customRulesCount = remember(prefs.appNotificationRules, prefs.blockedNotificationPackages, prefs.appGlyphPatterns) {
            (prefs.appNotificationRules.filterValues { it != AppNotificationRule.FOLLOW_GLOBAL }.keys +
                prefs.blockedNotificationPackages +
                prefs.appGlyphPatterns.keys).distinct().size
        }

        val navigateTopTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val reducedMotion = DotIslandMotion.rememberReducedMotion()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(viewModel) {
            viewModel.snackbarEvents.collect { event ->
                val result = snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    event.onAction?.invoke()
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(NothingObsidian),
        ) {
            val useNavigationRail = maxWidth >= 600.dp
            val isExpandedLayout = maxWidth >= 840.dp
            val showTopLevelNav = currentRoute !in setOf(NavRoutes.APPS, NavRoutes.CALIBRATOR)

            DotMatrixGridBackdrop(modifier = Modifier.fillMaxSize())

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && showTopLevelNav) {
                    NothingNavigationRail(
                        currentRoute = currentRoute,
                        onSelectRoute = navigateTopTab,
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                containerColor = NothingCharcoal,
                                contentColor = NothingWhite,
                                actionContentColor = accent,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("central_snackbar"),
                                action = {
                                    data.visuals.actionLabel?.let { label ->
                                        TextButton(
                                            onClick = { data.performAction() },
                                            modifier = Modifier.testTag("snackbar_action_button"),
                                        ) {
                                            Text(label, color = accent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                },
                            ) {
                                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail && showTopLevelNav) {
                            NothingBottomNavigationBar(
                                currentRoute = currentRoute,
                                onSelectRoute = navigateTopTab,
                            )
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME,
                        enterTransition = {
                            if (reducedMotion) EnterTransition.None
                            else fadeIn(tween(210)) + scaleIn(initialScale = 0.98f, animationSpec = tween(210))
                        },
                        exitTransition = {
                            if (reducedMotion) ExitTransition.None else fadeOut(tween(150))
                        },
                    ) {
                        composable(NavRoutes.HOME) {
                            HomeScreen(
                                prefs = prefs,
                                islandState = islandState,
                                permissions = permissions,
                                overlayHostStatus = overlayHostStatus,
                                overlayHostError = overlayHostError,
                                callbacks = viewModel.actionDispatcher,
                                onToggleMaster = viewModel::setIslandEnabled,
                                onSelectStage = viewModel::setPreviewStage,
                                onNavigatePermissions = {
                                    viewModel.requestActivationAfterPermissions()
                                    navigateTopTab(NavRoutes.PERMISSIONS)
                                },
                                onNavigateCalibrator = { navController.navigate(NavRoutes.CALIBRATOR) },
                                onNavigateLab = { navigateTopTab(NavRoutes.LAB) },
                                contentPadding = innerPadding,
                                previewStage = previewStage,
                                isExpandedLayout = isExpandedLayout,
                                onResumeCapsule = viewModel::resumeCapsule,
                                visualizerBandsFlow = viewModel.audioVisualizerBandsFlow,
                                onNavigateAppearance = { navigateTopTab(NavRoutes.APPEARANCE) },
                                onNavigateBehavior = { navigateTopTab(NavRoutes.BEHAVIOR) },
                                onQuickPauseCapsule15m = { viewModel.pauseCapsule(15) },
                            )
                        }

                        composable(NavRoutes.APPEARANCE) {
                            AppearanceScreen(
                                prefs = prefs,
                                islandState = islandState,
                                callbacks = viewModel.actionDispatcher,
                                onSelectStage = viewModel::setPreviewStage,
                                onCapsuleDensityChange = viewModel::updateCapsuleDensity,
                                onWidthChange = viewModel::updateCompactWidth,
                                onHeightChange = viewModel::updateCompactHeight,
                                onVerticalOffsetChange = viewModel::updateVerticalOffset,
                                onHorizontalOffsetChange = viewModel::updateHorizontalOffset,
                                onCornerRadiusChange = viewModel::updateCornerRadius,
                                onTransparencyChange = viewModel::updateTransparency,
                                onAccentChange = viewModel::updateAccentColor,
                                onShowCameraCutoutChange = viewModel::setShowCameraCutout,
                                onExpandBelowCameraChange = viewModel::setExpandBelowCamera,
                                onEnableSplitPillChange = viewModel::setEnableSplitPill,
                                onEnableLiquidMetaballChange = viewModel::setEnableLiquidMetaball,
                                onEnableRealAudioVisualizerChange = viewModel::setEnableRealAudioVisualizer,
                                onEnableAlbumArtTintingChange = viewModel::setEnableAlbumArtTinting,
                                onEnableMarqueeTextChange = viewModel::setEnableMarqueeText,
                                onEnableBounceFeedbackChange = viewModel::setEnableBounceFeedback,
                                onOpenCalibrator = { navController.navigate(NavRoutes.CALIBRATOR) },
                                onApplyThemePreset = viewModel::applyThemePreset,
                                onReset = viewModel::resetAppearance,
                                contentPadding = innerPadding,
                                previewStage = previewStage,
                                onEnableAodMinimalModeChange = viewModel::setEnableAodMinimalMode,
                                onEnableAodBurnInShiftChange = viewModel::setEnableAodBurnInShift,
                                onApplyQuickBundle = viewModel::applyAppearanceQuickBundle,
                                isExpandedLayout = isExpandedLayout,
                                visualizerBandsFlow = viewModel.audioVisualizerBandsFlow,
                                onVisualizerStyleChange = viewModel::setVisualizerStyle,
                                onEnableEdgeVipGlowChange = viewModel::setEnableEdgeVipGlow,
                                onEnableOutdoorHighContrastChange = viewModel::setEnableOutdoorHighContrast,
                                canUndoGeometry = canUndoGeometry,
                                onUndoAdjustment = { viewModel.undoLastGeometryAdjustment() },
                            )
                        }

                    composable(NavRoutes.CALIBRATOR) {
                        CalibratorScreen(
                            prefs = prefs,
                            onWidthChange = viewModel::updateCompactWidth,
                            onHeightChange = viewModel::updateCompactHeight,
                            onVerticalOffsetChange = viewModel::updateVerticalOffset,
                            onHorizontalOffsetChange = viewModel::updateHorizontalOffset,
                            onCornerRadiusChange = viewModel::updateCornerRadius,
                            onShowCameraCutoutChange = viewModel::setShowCameraCutout,
                            onExpandBelowCameraChange = viewModel::setExpandBelowCamera,
                            onBack = { navController.popBackStack() },
                            contentPadding = innerPadding,
                            telemetry = islandState.cutoutTelemetry,
                            onSelectDevicePreset = viewModel::applyDevicePreset,
                            onAutoCalibrateCutout = viewModel::autoCalibrateCutoutFromHardware,
                            isExpandedLayout = isExpandedLayout,
                            canUndoGeometry = canUndoGeometry,
                            onUndoAdjustment = { viewModel.undoLastGeometryAdjustment() },
                            stateBatteryLevel = islandState.batteryLevel,
                        )
                    }

                    composable(NavRoutes.BEHAVIOR) {
                        BehaviorScreen(
                            prefs = prefs,
                            permissions = permissions,
                            isGlyphHardwareAvailable = viewModel.isGlyphHardwareAvailable,
                            customRulesCount = customRulesCount,
                            onAutoExpandChange = viewModel::setAutoExpand,
                            onNotificationDurationChange = viewModel::setNotificationDuration,
                            onAutoCollapseChange = viewModel::setAutoCollapse,
                            onTapActionChange = viewModel::setTapAction,
                            onLongPressActionChange = viewModel::setLongPressAction,
                            onDismissSwipeBehaviorChange = viewModel::setDismissSwipeBehavior,
                            onMultiEventModeChange = viewModel::setMultiEventMode,
                            onQueueBehaviorModeChange = viewModel::setQueueBehaviorMode,
                            onNotificationSuppressionModeChange = viewModel::setNotificationSuppressionMode,
                            onOverlayRenderModeChange = viewModel::setOverlayRenderMode,
                            onLandscapeBehaviorChange = viewModel::setLandscapeBehavior,
                            onHideWhenStatusBarHiddenChange = viewModel::setHideWhenStatusBarHidden,
                            onHideWhenIdleChange = viewModel::setHideWhenIdle,
                            onPrivacyMaskChange = viewModel::setPrivacyMaskNotifications,
                            onPrivacyMaskLockscreenChange = viewModel::setPrivacyMaskOnLockscreen,
                            onHideOnLockscreenChange = viewModel::setHideOnLockscreen,
                            onSystemModeAlertsChange = viewModel::setShowSystemModeAlerts,
                            onEnableQuickRepliesChange = viewModel::setEnableQuickReplies,
                            onEnableVoiceQuickReplyChange = viewModel::setEnableVoiceQuickReply,
                            onEnableOtpDetectorChange = viewModel::setEnableOtpDetector,
                            onEnableSmartNotifGroupingChange = viewModel::setEnableSmartNotifGrouping,
                            onAutoDndOnPomodoroChange = viewModel::setAutoDndOnPomodoro,
                            onShowBluetoothAudioBatteryChange = viewModel::setShowBluetoothAudioBattery,
                            onUpdateQuickReplyPresets = viewModel::updateQuickReplyPresets,
                            onEdgeSwipeControlChange = viewModel::setEdgeSwipeControl,
                            onToggleStandbyShortcut = viewModel::toggleStandbyShortcut,
                            installedApps = installedApps,
                            onSetStandbyShortcutAtSlot = viewModel::setStandbyShortcutAtSlot,
                            onMoveStandbyShortcut = viewModel::moveStandbyShortcut,
                            onResetStandbyShortcuts = viewModel::resetStandbyShortcuts,
                            onEnableGlyphSyncChange = viewModel::setEnableGlyphSync,
                            onTestGlyphPulse = viewModel::testGlyphSyncPulse,
                            onEnableNetworkSpeedMonitorChange = viewModel::setEnableNetworkSpeedMonitor,
                            onEnableGlyphProgressBarChange = viewModel::setEnableGlyphProgressBar,
                            onAddEssentialSender = viewModel::addEssentialSender,
                            onRemoveEssentialSender = viewModel::removeEssentialSender,
                            onEnableOptimalChargeAlarmChange = viewModel::setEnableOptimalChargeAlarm,
                            onOptimalChargeTargetPercentChange = viewModel::setOptimalChargeTargetPercent,
                            onEnableClipVaultChange = viewModel::setEnableClipVault,
                            onEnableBurstAntiSpamChange = viewModel::setEnableBurstAntiSpam,
                            onEnableLiveActivitiesChange = viewModel::setEnableLiveActivities,
                            onMovePriorityUp = viewModel::movePriorityUp,
                            onMovePriorityDown = viewModel::movePriorityDown,
                            onOpenAppsFilter = {
                                viewModel.refreshApps()
                                navController.navigate(NavRoutes.APPS)
                            },
                            contentPadding = innerPadding,
                            onDoubleTapActionChange = viewModel::setCompactDoubleTapAction,
                            onHorizontalSwipeActionChange = viewModel::setCompactHorizontalSwipeAction,
                            onCallsModuleChange = viewModel::setCallsModuleEnabled,
                            onNavigationModuleChange = viewModel::setNavigationModuleEnabled,
                            onMediaModuleChange = viewModel::setMediaModuleEnabled,
                            onTimersModuleChange = viewModel::setTimersModuleEnabled,
                            onAudioRecorderModuleChange = viewModel::setAudioRecorderModuleEnabled,
                            onBatteryBluetoothModuleChange = viewModel::setBatteryBluetoothModuleEnabled,
                            onContextSmartGesturesChange = viewModel::setEnableContextSmartGestures,
                            onSmartFullscreenSuppressionChange = viewModel::setEnableSmartFullscreenSuppression,
                            onShareShelfChange = viewModel::setEnableShareShelf,
                            onGlyphCallPatternChange = viewModel::setGlyphCallPattern,
                            onGlyphCallIntensityChange = viewModel::setGlyphCallIntensity,
                            onGlyphVipPatternChange = viewModel::setGlyphVipPattern,
                            onGlyphVipIntensityChange = viewModel::setGlyphVipIntensity,
                            onGlyphDeliveryPatternChange = viewModel::setGlyphDeliveryPattern,
                            onGlyphDeliveryIntensityChange = viewModel::setGlyphDeliveryIntensity,
                            onTestGlyphContextPreview = viewModel::testGlyphPatternPreview,
                            onFullPanelShowHeaderCountChange = viewModel::setFullPanelShowHeaderCount,
                            onFullPanelShowSubTabsChange = viewModel::setFullPanelShowSubTabs,
                            onFullPanelShowEventSwitcherChange = viewModel::setFullPanelShowEventSwitcher,
                            onFullPanelShowPauseBarChange = viewModel::setFullPanelShowPauseBar,
                            onFullPanelShowTimerPresetsChange = viewModel::setFullPanelShowTimerPresets,
                            onFullPanelShowQuickToolsChange = viewModel::setFullPanelShowQuickTools,
                            onToggleFullPanelTimerPresetSec = viewModel::toggleFullPanelTimerPresetSec,
                            onToggleFullPanelQuickTool = viewModel::toggleFullPanelQuickTool,
                            onMoveFullPanelQuickTool = viewModel::moveFullPanelQuickTool,
                            onResetFullPanelDefaults = viewModel::resetFullPanelDefaults,
                        )
                    }

                    composable(NavRoutes.APPS) {
                        AppsScreen(
                            apps = installedApps,
                            isLoading = appsLoading,
                            prefs = prefs,
                            onSetAppRule = viewModel::setAppNotificationRule,
                            onToggleEssentialPackage = viewModel::toggleEssentialPackage,
                            onAddKeywordFilter = viewModel::addNotificationKeywordFilter,
                            onRemoveKeywordFilter = viewModel::removeNotificationKeywordFilter,
                            onClearCustomRules = viewModel::clearBlockedApps,
                            onBack = { navController.popBackStack() },
                            contentPadding = innerPadding,
                            onSetAppCapsuleProfile = viewModel::setAppCapsuleProfile,
                            isExpandedLayout = isExpandedLayout,
                            onSetAppGlyphPattern = viewModel::setAppGlyphPattern,
                        )
                    }

                    composable(NavRoutes.LAB) {
                        LabToolsScreen(
                            prefs = prefs,
                            islandState = islandState,
                            permissions = permissions,
                            timerSnapshot = timerSnapshot,
                            timerSnapshots = timerSnapshots,
                            recorderSnapshot = recorderSnapshot,
                            onStartTimer = viewModel::startCountdown,
                            onStartStopwatch = viewModel::startStopwatch,
                            onStartPomodoro = { viewModel.startPomodoro() },
                            onSkipPomodoroPhase = viewModel::skipPomodoroPhase,
                            onToggleTimerPause = viewModel::toggleTimerPause,
                            onAddTimerMinute = viewModel::addTimerMinute,
                            onStopTimer = viewModel::stopTimer,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onSetTorchStrengthLevel = viewModel::setTorchStrengthLevel,
                            onToggleTorchSos = viewModel::toggleTorchSos,
                            onAddQuickClipNote = viewModel::addQuickClipNote,
                            onCopyClipItem = viewModel::copyClipItem,
                            onDeleteClipItem = viewModel::deleteClipItem,
                            onClearClipVault = viewModel::clearClipVault,
                            onStartRecording = viewModel::startRecording,
                            onToggleRecordingPause = viewModel::toggleRecordingPause,
                            onStopRecording = viewModel::stopRecording,
                            onTogglePlayback = viewModel::toggleRecordingPlayback,
                            onDeleteRecording = viewModel::scheduleDeleteRecording,
                            onTriggerDemo = viewModel::triggerDemo,
                            onTriggerComboDemo = viewModel::triggerMusicPlusNotifDemo,
                            onTestGlyphPulse = viewModel::testGlyphSyncPulse,
                            onClearDemos = viewModel::clearDemoEvents,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onProfileChange = viewModel::updateAnimationProfile,
                            onSpeedChange = viewModel::updateAnimationSpeed,
                            onIntensityChange = viewModel::updateAnimationIntensity,
                            onDotMatrixChange = viewModel::setDotMatrixEffects,
                            onMicroInteractionsChange = viewModel::setMicroInteractions,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onBounceFeedbackChange = viewModel::setEnableBounceFeedback,
                            contentPadding = innerPadding,
                            onShareRecording = { file -> viewModel.shareRecording(file) },
                            isExpandedLayout = isExpandedLayout,
                            onNavigatePermissions = { navigateTopTab(NavRoutes.PERMISSIONS) },
                        )
                    }

                    composable(NavRoutes.PERMISSIONS) {
                        PermissionsScreen(
                            prefs = prefs,
                            permissions = permissions,
                            overlayHostStatus = overlayHostStatus,
                            overlayHostError = overlayHostError,
                            updateCheckLoading = updateCheckLoading,
                            updateCheckResult = updateCheckResult,
                            otaDownloadState = otaDownloadState,
                            configTransferStatus = configTransferStatus,
                            onLanguageChange = viewModel::setAppLanguage,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onActivateIsland = { viewModel.setIslandEnabled(true) },
                            onRestartOverlay = viewModel::restartOverlayService,
                            onUpdateRepoSlug = viewModel::updateRepoSlug,
                            onAutoCheckUpdatesChange = viewModel::setAutoCheckUpdates,
                            onUpdateGithubToken = viewModel::updateGithubToken,
                            onCheckForUpdate = { viewModel.checkForAppUpdate(isAutoStartup = false) },
                            onStartOtaInstall = viewModel::startOtaInstall,
                            onRetryInstallApk = viewModel::retryInstallDownloadedApk,
                            onResetOtaState = viewModel::resetOtaDownloadState,
                            onExportConfigJson = viewModel::buildExportConfigJson,
                            onImportConfigJson = viewModel::importConfigJson,
                            onSetConfigTransferStatus = viewModel::setConfigTransferStatus,
                            contentPadding = innerPadding,
                            onForceInstallApk = { apk -> viewModel.forceInstallDownloadedApk(apk) },
                            onSaveApkToDownloads = { apk, ver -> viewModel.saveDownloadedApkToDownloads(apk, ver) },
                            onBackupAndSaveApk = { apk, ver -> viewModel.backupJsonAndSaveApkToDownloads(apk, ver) },
                            onShareDownloadedApk = { apk, ver -> viewModel.shareDownloadedApk(apk, ver) },
                            onUninstallCurrentApp = { viewModel.uninstallCurrentApp() },
                            onNotifyExportSaved = { viewModel.notifyConfigExported(copiedToClipboard = false) },
                            onExportConfigCopied = { viewModel.notifyConfigExported(copiedToClipboard = true) },
                            onBuildDiagnosticsReport = viewModel::buildDiagnosticsReport,
                            onDiagnosticsCopied = viewModel::notifyDiagnosticsCopied,
                            isExpandedLayout = isExpandedLayout,
                        )
                    }
                    }
                }
            }

            val availableUpdate = updateCheckResult as? UpdateCheckResult.UpdateAvailable
            val isOtaPromptVisible = showStartupOtaPrompt && availableUpdate != null
            if (isOtaPromptVisible) {
                OtaUpdatePromptDialog(
                    update = availableUpdate,
                    otaDownloadState = otaDownloadState,
                    onInstallNow = { viewModel.startOtaInstall(availableUpdate) },
                    onRetryInstall = viewModel::retryInstallDownloadedApk,
                    onLater = { viewModel.dismissUpdateForLater(availableUpdate.latestVersion) },
                    onDismissOnly = viewModel::dismissStartupPromptOnly,
                    onOpenBackup = {
                        viewModel.dismissStartupPromptOnly()
                        navigateTopTab(NavRoutes.PERMISSIONS)
                    },
                    onForceInstallApk = { apk -> viewModel.forceInstallDownloadedApk(apk) },
                    onSaveApkToDownloads = { apk, ver -> viewModel.saveDownloadedApkToDownloads(apk, ver) },
                    onBackupAndSaveApk = { apk, ver -> viewModel.backupJsonAndSaveApkToDownloads(apk, ver) },
                    onShareApk = { apk, ver -> viewModel.shareDownloadedApk(apk, ver) },
                    onUninstallCurrentApp = { viewModel.uninstallCurrentApp() },
                )
            } else if (showPostUpdateFeedbackDialog) {
                PostUpdateCreatorFeedbackDialog(
                    onSendFeedback = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/Dragon56YT/Dot-Island/issues/new"),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                        viewModel.dismissPostUpdateFeedbackDialog()
                    },
                    onDismiss = viewModel::dismissPostUpdateFeedbackDialog,
                )
            }
        }
    }
}

@Composable
internal fun PostUpdateCreatorFeedbackDialog(
    onSendFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalIslandAccent.current
    val systemStrings = LocalAppStrings.current.system
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("post_update_feedback_dialog"),
        containerColor = NothingCharcoal,
        titleContentColor = NothingWhite,
        textContentColor = NothingGrayLight,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "DOT ISLAND v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = accent,
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = systemStrings.welcomeFeedbackTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
            }
        },
        text = {
            Text(
                text = systemStrings.welcomeFeedbackBody,
                style = MaterialTheme.typography.bodySmall,
                color = NothingGrayLight,
            )
        },
        confirmButton = {
            Button(
                onClick = onSendFeedback,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_post_update_feedback_send"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                ),
            ) {
                Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(systemStrings.welcomeFeedbackSendBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_post_update_feedback_dismiss"),
            ) {
                Text(systemStrings.welcomeFeedbackDismissBtn, color = NothingGrayLight)
            }
        },
    )
}

@Composable
internal fun OtaUpdatePromptDialog(
    update: UpdateCheckResult.UpdateAvailable,
    otaDownloadState: OtaDownloadState,
    onInstallNow: () -> Unit,
    onRetryInstall: (File) -> Unit,
    onLater: () -> Unit,
    onDismissOnly: () -> Unit,
    onOpenBackup: () -> Unit = {},
    onForceInstallApk: (File) -> Unit = {},
    onSaveApkToDownloads: (File, String) -> Unit = { _, _ -> },
    onBackupAndSaveApk: (File, String) -> Unit = { _, _ -> },
    onShareApk: (File, String) -> Unit = { _, _ -> },
    onUninstallCurrentApp: () -> Unit = {},
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current
    val otaStrings = LocalAppStrings.current.ota
    val installedCertFull = remember {
        GitHubUpdateChecker.getInstalledSigningCertSha256(context).orEmpty()
    }

    AlertDialog(
        onDismissRequest = {
            if (otaDownloadState !is OtaDownloadState.Downloading && otaDownloadState !is OtaDownloadState.Verifying) {
                onDismissOnly()
            }
        },
        containerColor = NothingCharcoal,
        titleContentColor = NothingWhite,
        textContentColor = NothingGrayLight,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = otaStrings.dialogTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NothingEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → v${update.latestVersion}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingEmerald,
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = update.releaseNotes.ifBlank { otaStrings.dialogDefaultNotes },
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )

                val expectedRemoteCert = update.expectedSigningCertSha256
                val isEarlyKeyMismatch = !expectedRemoteCert.isNullOrBlank() &&
                    installedCertFull.isNotBlank() &&
                    !expectedRemoteCert.equals(installedCertFull, ignoreCase = true)
                if (isEarlyKeyMismatch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NothingRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("ota_dialog_early_mismatch"),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = NothingRed, modifier = Modifier.size(16.dp))
                            Text(
                                text = otaStrings.preDownloadMismatchWarn(expectedRemoteCert.take(12), installedCertFull.take(12)),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingWhite,
                            )
                        }
                    }
                }

                when (otaDownloadState) {
                    is OtaDownloadState.Downloading -> {
                        val frac = if (otaDownloadState.progressPercent >= 0) otaDownloadState.progressPercent / 100f else 0f
                        if (otaDownloadState.progressPercent >= 0) {
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth(),
                                color = NothingEmerald,
                                trackColor = NothingSurfaceElevated,
                            )
                            val mbRead = String.format(Locale.US, "%.1f", otaDownloadState.bytesRead / (1024f * 1024f))
                            Text(
                                text = otaStrings.dialogDownloadingPctMb(otaDownloadState.progressPercent, mbRead),
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingWhite,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = NothingEmerald,
                                trackColor = NothingSurfaceElevated,
                            )
                            Text(otaStrings.dialogDownloadingUnknown, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                        }
                    }

                    OtaDownloadState.Verifying -> {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = NothingEmerald,
                            trackColor = NothingSurfaceElevated,
                        )
                        Text(otaStrings.dialogVerifying, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                    }

                    is OtaDownloadState.PermissionRequired -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = otaStrings.dialogAllowUnknownNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingWhite,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    is OtaDownloadState.SignatureMismatch -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NothingRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.6f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = NothingRed, modifier = Modifier.size(16.dp))
                                    Text(otaStrings.dialogSigMismatchTitle, style = MaterialTheme.typography.titleSmall, color = NothingWhite)
                                }
                                Text(
                                    text = otaDownloadState.detailMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                                Text(
                                    text = otaStrings.sigMismatchMigrationHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingWhite,
                                )
                                if (otaDownloadState.apkFileSha256.isNotBlank()) {
                                    Text(
                                        text = otaStrings.otaShaLabel(otaDownloadState.apkFileSha256.take(16)),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = NothingWhite,
                                        ),
                                    )
                                }
                                val apkFile = otaDownloadState.apkFile
                                if (apkFile != null && apkFile.exists()) {
                                    Button(
                                        onClick = { onBackupAndSaveApk(apkFile, otaDownloadState.versionName) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("ota_dialog_backup_and_save"),
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NothingEmerald,
                                            contentColor = NothingObsidian,
                                        ),
                                    ) {
                                        Text(otaStrings.dialogBackupAndSaveBtn, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onSaveApkToDownloads(apkFile, otaDownloadState.versionName) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("ota_dialog_save_apk"),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.7f)),
                                        ) {
                                            Text(otaStrings.dialogSaveApkBtn, color = NothingEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onShareApk(apkFile, otaDownloadState.versionName) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("ota_dialog_share_apk"),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, NothingBorder),
                                        ) {
                                            Text(otaStrings.dialogShareApkBtn, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = onUninstallCurrentApp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("ota_dialog_uninstall_app"),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.75f)),
                                        ) {
                                            Text(otaStrings.dialogUninstallAppBtn, color = NothingRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onForceInstallApk(apkFile) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("ota_dialog_force_install"),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, NothingBorder),
                                        ) {
                                            Text(otaStrings.dialogForceInstallBtn, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is OtaDownloadState.Error -> {
                        Text(
                            text = otaDownloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = NothingRed,
                        )
                    }

                    is OtaDownloadState.ReadyToInstall -> {
                        Text(
                            text = otaStrings.dialogReadyHint(otaDownloadState.versionName),
                            style = MaterialTheme.typography.bodySmall,
                            color = NothingEmerald,
                        )
                    }

                    OtaDownloadState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when (otaDownloadState) {
                is OtaDownloadState.Downloading, OtaDownloadState.Verifying -> {
                    TextButton(
                        onClick = onDismissOnly,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(otaStrings.dialogHideBtn, color = NothingGrayLight)
                    }
                }
                is OtaDownloadState.PermissionRequired -> {
                    Button(
                        onClick = { GitHubUpdateChecker.openUnknownSourcesSettings(context) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                    ) {
                        Text(otaStrings.dialogAllowAndInstallBtn)
                    }
                }
                is OtaDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = { onRetryInstall(otaDownloadState.apkFile) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                    ) {
                        Text(otaStrings.dialogInstallApkBtn)
                    }
                }
                is OtaDownloadState.SignatureMismatch -> {
                    Button(
                        onClick = onOpenBackup,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite),
                    ) {
                        Text(otaStrings.dialogBackupJsonBtn)
                    }
                }
                else -> {
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ota_dialog_install_now"),
                        colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(otaStrings.dialogInstallNowBtn)
                    }
                }
            }
        },
        dismissButton = {
            if (otaDownloadState !is OtaDownloadState.Downloading && otaDownloadState !is OtaDownloadState.Verifying) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (otaDownloadState is OtaDownloadState.Error) {
                        TextButton(
                            onClick = {
                                GitHubUpdateChecker.openReleaseInBrowser(
                                    context,
                                    update.directApkUrl ?: update.releaseUrl,
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(otaStrings.dialogBrowserBtn, color = NothingGrayLight)
                        }
                    }
                    TextButton(
                        onClick = onLater,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ota_dialog_later"),
                    ) {
                        Text(otaStrings.dialogLaterBtn, color = NothingGrayLight)
                    }
                }
            }
        },
    )
}

@Composable
private fun NothingNavigationRail(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
) {
    val accent = LocalIslandAccent.current
    val navStrings = LocalAppStrings.current.nav
    NavigationRail(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("adaptive_navigation_rail"),
        containerColor = NothingCharcoal.copy(alpha = 0.96f),
        contentColor = NothingWhite,
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        TopTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val tabLabel = tab.labelSelector(navStrings)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectRoute(tab.route) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tabLabel,
                    )
                },
                label = {
                    Text(
                        text = tabLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = accent,
                    selectedTextColor = NothingWhite,
                    indicatorColor = accent.copy(alpha = 0.16f),
                    unselectedIconColor = NothingGrayLight,
                    unselectedTextColor = NothingGrayLight,
                ),
            )
        }
    }
}

@Composable
private fun NothingBottomNavigationBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
) {
    val accent = LocalIslandAccent.current
    val navStrings = LocalAppStrings.current.nav
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = NothingCharcoal.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, NothingBorder),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tabLabel = tab.labelSelector(navStrings)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(tab.testTag)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                            .semantics {
                                this.selected = selected
                                role = Role.Tab
                            }
                            .clickable { onSelectRoute(tab.route) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tabLabel,
                            tint = if (selected) accent else NothingGrayLight,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = if (selected) NothingWhite else NothingGrayLight,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .width(if (selected) 14.dp else 4.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) accent else androidx.compose.ui.graphics.Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}
