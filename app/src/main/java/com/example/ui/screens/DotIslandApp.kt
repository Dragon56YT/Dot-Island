package com.example.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.OverlayHostStatus
import com.example.R
import com.example.data.prefs.AppNotificationRule
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.theme.DotIslandTheme
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingWhite
import com.example.ui.viewmodel.DotIslandViewModel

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
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopTabs = listOf(
    NavTabItem(NavRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    NavTabItem(NavRoutes.APPEARANCE, R.string.nav_appearance, Icons.Rounded.Palette, Icons.Outlined.Palette, "tab_appearance"),
    NavTabItem(NavRoutes.BEHAVIOR, R.string.nav_behavior, Icons.Rounded.Tune, Icons.Outlined.Tune, "tab_behavior"),
    NavTabItem(NavRoutes.LAB, R.string.nav_motion, Icons.Rounded.AutoAwesomeMotion, Icons.Outlined.AutoAwesomeMotion, "tab_animations"),
    NavTabItem(NavRoutes.PERMISSIONS, R.string.nav_system, Icons.Rounded.Security, Icons.Outlined.Security, "tab_permissions"),
)

@Composable
fun DotIslandApp(viewModel: DotIslandViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val islandState by viewModel.islandState.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val overlayHostStatus by viewModel.overlayHostStatus.collectAsStateWithLifecycle()
    val overlayHostError by viewModel.overlayHostError.collectAsStateWithLifecycle()
    val timerSnapshot by viewModel.timerSnapshot.collectAsStateWithLifecycle()
    val recorderSnapshot by viewModel.recorderSnapshot.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val updateCheckLoading by viewModel.updateCheckLoading.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val configTransferStatus by viewModel.configTransferStatus.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    val accent = IslandAccentPreset.fromId(prefs.accentColorId).color

    DotIslandTheme(accentColor = accent) {
        if (!prefs.onboardingCompleted) {
            OnboardingScreen(
                permissions = permissions,
                onRefreshPermissions = viewModel::refreshPermissions,
                onComplete = viewModel::completeOnboarding,
            )
            return@DotIslandTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.HOME

        val customRulesCount = remember(prefs.appNotificationRules, prefs.blockedNotificationPackages) {
            (prefs.appNotificationRules.filterValues { it != AppNotificationRule.FOLLOW_GLOBAL }.keys +
                prefs.blockedNotificationPackages).distinct().size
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NothingObsidian),
        ) {
            DotMatrixGridBackdrop(modifier = Modifier.fillMaxSize())

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                bottomBar = {
                    if (currentRoute !in setOf(NavRoutes.APPS, NavRoutes.CALIBRATOR)) {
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
                    enterTransition = { fadeIn(tween(210)) + scaleIn(initialScale = 0.98f, animationSpec = tween(210)) },
                    exitTransition = { fadeOut(tween(150)) },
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
                            onEnableGlyphSyncChange = viewModel::setEnableGlyphSync,
                            onTestGlyphPulse = viewModel::testGlyphSyncPulse,
                            onEnableNetworkSpeedMonitorChange = viewModel::setEnableNetworkSpeedMonitor,
                            onMovePriorityUp = viewModel::movePriorityUp,
                            onMovePriorityDown = viewModel::movePriorityDown,
                            onOpenAppsFilter = {
                                viewModel.refreshApps()
                                navController.navigate(NavRoutes.APPS)
                            },
                            contentPadding = innerPadding,
                        )
                    }

                    composable(NavRoutes.APPS) {
                        AppsScreen(
                            apps = installedApps,
                            isLoading = appsLoading,
                            prefs = prefs,
                            onSetAppRule = viewModel::setAppNotificationRule,
                            onAddKeywordFilter = viewModel::addNotificationKeywordFilter,
                            onRemoveKeywordFilter = viewModel::removeNotificationKeywordFilter,
                            onClearCustomRules = viewModel::clearBlockedApps,
                            onBack = { navController.popBackStack() },
                            contentPadding = innerPadding,
                        )
                    }

                    composable(NavRoutes.LAB) {
                        LabToolsScreen(
                            prefs = prefs,
                            islandState = islandState,
                            permissions = permissions,
                            timerSnapshot = timerSnapshot,
                            recorderSnapshot = recorderSnapshot,
                            onStartTimer = viewModel::startCountdown,
                            onStartStopwatch = viewModel::startStopwatch,
                            onStartPomodoro = { viewModel.startPomodoro() },
                            onSkipPomodoroPhase = viewModel::skipPomodoroPhase,
                            onToggleTimerPause = viewModel::toggleTimerPause,
                            onAddTimerMinute = viewModel::addTimerMinute,
                            onStopTimer = viewModel::stopTimer,
                            onStartRecording = viewModel::startRecording,
                            onToggleRecordingPause = viewModel::toggleRecordingPause,
                            onStopRecording = viewModel::stopRecording,
                            onTogglePlayback = viewModel::toggleRecordingPlayback,
                            onDeleteRecording = viewModel::deleteRecording,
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
                            configTransferStatus = configTransferStatus,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onActivateIsland = { viewModel.setIslandEnabled(true) },
                            onRestartOverlay = viewModel::restartOverlayService,
                            onUpdateRepoSlug = viewModel::updateRepoSlug,
                            onCheckForUpdate = viewModel::checkForAppUpdate,
                            onExportConfigJson = viewModel::buildExportConfigJson,
                            onImportConfigJson = viewModel::importConfigJson,
                            onSetConfigTransferStatus = viewModel::setConfigTransferStatus,
                            contentPadding = innerPadding,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingBottomNavigationBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
) {
    val accent = LocalIslandAccent.current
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
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tab.testTag)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onSelectRoute(tab.route) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) accent else NothingGrayLight,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = if (selected) NothingWhite else NothingGrayLight,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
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
