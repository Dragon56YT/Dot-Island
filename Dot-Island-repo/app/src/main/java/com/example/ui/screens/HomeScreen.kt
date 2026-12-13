package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.OverlayHostStatus
import com.example.core.system.InternalTimerEngine
import com.example.core.system.NetworkSpeedMonitor
import com.example.core.system.NothingDevicePreset
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.components.LiveIslandPhoneBezelPreview
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSwitchRow
import com.example.ui.i18n.HomeStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotMatrixLedPulse
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun HomeScreen(
    prefs: IslandPreferences,
    islandState: IslandState,
    permissions: PermissionStatusSnapshot,
    overlayHostStatus: OverlayHostStatus = OverlayHostStatus.STOPPED,
    overlayHostError: String? = null,
    callbacks: IslandActionCallbacks,
    onToggleMaster: (Boolean) -> Unit,
    onSelectStage: (IslandStage) -> Unit,
    onNavigatePermissions: () -> Unit,
    onNavigateCalibrator: () -> Unit,
    onNavigateLab: () -> Unit,
    contentPadding: PaddingValues,
    previewStage: IslandStage = islandState.stage,
    isExpandedLayout: Boolean = false,
    onResumeCapsule: () -> Unit = {},
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    onNavigateAppearance: () -> Unit = {},
    onNavigateBehavior: () -> Unit = {},
    onQuickPauseCapsule15m: () -> Unit = {},
    onTriggerQuickDemo: () -> Unit = {},
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val strings = appStrings.home

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isExpandedLayout) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding() + 12.dp,
                        start = 16.dp,
                        end = 16.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        LiveIslandPhoneBezelPreview(
                            state = islandState,
                            prefs = prefs,
                            callbacks = callbacks,
                            onSelectStage = onSelectStage,
                            previewStage = previewStage,
                            visualizerBandsFlow = visualizerBandsFlow,
                        )
                    }
                    item {
                        CockpitShortcutsRow(
                            strings = strings,
                            accent = accent,
                            onNavigateCalibrator = onNavigateCalibrator,
                            onNavigateLab = onNavigateLab,
                        )
                    }
                    item {
                        HomeQuickControlsRow(
                            strings = strings,
                            islandState = islandState,
                            accent = accent,
                            onNavigateAppearance = onNavigateAppearance,
                            onQuickPause15m = onQuickPauseCapsule15m,
                            onResumeCapsule = onResumeCapsule,
                            onTriggerDemo = onTriggerQuickDemo,
                        )
                    }
                    item {
                        FooterCreditLine(strings)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item { HomeTopHeader(strings, prefs, permissions) }
                    item { TelemetryBentoStrip(strings, prefs, permissions, islandState, accent) }
                    if (islandState.isCapsulePaused) {
                        item {
                            PausedCapsuleBanner(
                                pausedUntilMs = islandState.capsulePausedUntilMs,
                                strings = strings,
                                accent = accent,
                                onResume = onResumeCapsule,
                            )
                        }
                    }
                    item {
                        MasterPowerCard(
                            prefs = prefs,
                            islandState = islandState,
                            permissions = permissions,
                            overlayHostStatus = overlayHostStatus,
                            overlayHostError = overlayHostError,
                            unknownError = appStrings.system.unknownError,
                            strings = strings,
                            accent = accent,
                            onToggleMaster = onToggleMaster,
                            onNavigatePermissions = onNavigatePermissions,
                            onNavigateCalibrator = onNavigateCalibrator,
                            onNavigateBehavior = onNavigateBehavior,
                        )
                    }
                    if (!permissions.corePermissionsReady) {
                        item {
                            MissingCorePermsBanner(strings, onNavigatePermissions)
                        }
                    } else if (!permissions.accessibilityGranted && prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR) {
                        item {
                            A11yTipBanner(strings, accent) {
                                context.startActivity(PermissionsChecker.accessibilitySettingsIntent())
                            }
                        }
                    }
                    item {
                        NothingSectionHeader(
                            title = strings.activeQueueTitle,
                            trailing = strings.activeQueueCount(islandState.activeEvents.size),
                        )
                    }
                    item {
                        ActiveQueueCard(
                            islandState = islandState,
                            strings = strings,
                            accent = accent,
                            callbacks = callbacks,
                            onNavigateLab = onNavigateLab,
                            onTriggerDemo = onTriggerQuickDemo,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { HomeTopHeader(strings, prefs, permissions) }

                item { TelemetryBentoStrip(strings, prefs, permissions, islandState, accent) }

                if (islandState.isCapsulePaused) {
                    item {
                        PausedCapsuleBanner(
                            pausedUntilMs = islandState.capsulePausedUntilMs,
                            strings = strings,
                            accent = accent,
                            onResume = onResumeCapsule,
                        )
                    }
                }

                item {
                    MasterPowerCard(
                        prefs = prefs,
                        islandState = islandState,
                        permissions = permissions,
                        overlayHostStatus = overlayHostStatus,
                        overlayHostError = overlayHostError,
                        unknownError = appStrings.system.unknownError,
                        strings = strings,
                        accent = accent,
                        onToggleMaster = onToggleMaster,
                        onNavigatePermissions = onNavigatePermissions,
                        onNavigateCalibrator = onNavigateCalibrator,
                        onNavigateBehavior = onNavigateBehavior,
                    )
                }

                if (!permissions.corePermissionsReady) {
                    item { MissingCorePermsBanner(strings, onNavigatePermissions) }
                } else if (!permissions.accessibilityGranted && prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR) {
                    item {
                        A11yTipBanner(strings, accent) {
                            context.startActivity(PermissionsChecker.accessibilitySettingsIntent())
                        }
                    }
                }

                item {
                    LiveIslandPhoneBezelPreview(
                        state = islandState,
                        prefs = prefs,
                        callbacks = callbacks,
                        onSelectStage = onSelectStage,
                        previewStage = previewStage,
                        visualizerBandsFlow = visualizerBandsFlow,
                    )
                }

                item {
                    CockpitShortcutsRow(
                        strings = strings,
                        accent = accent,
                        onNavigateCalibrator = onNavigateCalibrator,
                        onNavigateLab = onNavigateLab,
                    )
                }

                item {
                    HomeQuickControlsRow(
                        strings = strings,
                        islandState = islandState,
                        accent = accent,
                        onNavigateAppearance = onNavigateAppearance,
                        onQuickPause15m = onQuickPauseCapsule15m,
                        onResumeCapsule = onResumeCapsule,
                        onTriggerDemo = onTriggerQuickDemo,
                    )
                }

                item {
                    NothingSectionHeader(
                        title = strings.activeQueueTitle,
                        trailing = strings.activeQueueCount(islandState.activeEvents.size),
                    )
                }

                item {
                    ActiveQueueCard(
                        islandState = islandState,
                        strings = strings,
                        accent = accent,
                        callbacks = callbacks,
                        onNavigateLab = onNavigateLab,
                        onTriggerDemo = onTriggerQuickDemo,
                    )
                }

                item { FooterCreditLine(strings) }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    strings: HomeStrings,
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                    fontSize = 30.sp,
                ),
            )
            Text(
                text = strings.headerSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val activeReady = prefs.islandEnabled && permissions.anyOverlayReady
        Surface(
            shape = RoundedCornerShape(50),
            color = NothingCharcoal,
            border = BorderStroke(1.dp, if (activeReady) NothingEmerald else NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DotMatrixLedPulse(
                    color = if (activeReady) NothingEmerald else NothingRed,
                    isPulsing = activeReady,
                    showHalo = false,
                    modifier = Modifier.size(10.dp),
                )
                Text(
                    text = if (activeReady) strings.statusOnline else strings.statusStandby,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (activeReady) NothingEmerald else NothingGrayLight,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TelemetryBentoStrip(
    strings: HomeStrings,
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
    islandState: IslandState,
    accent: Color,
) {
    val activeEngineShort = when {
        !prefs.islandEnabled || !permissions.anyOverlayReady -> strings.engineInactive
        permissions.accessibilityGranted &&
            (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted) ->
            strings.engineA11y
        prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR -> strings.engineBelowBar
        else -> strings.engineStandard
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TelemetryBentoPill(
            label = strings.bentoEngine,
            value = activeEngineShort,
            highlight = prefs.islandEnabled && permissions.anyOverlayReady,
            accentColor = NothingEmerald,
            modifier = Modifier.weight(1f),
        )
        TelemetryBentoPill(
            label = strings.bentoBattery,
            value = "${islandState.batteryLevel}%${if (islandState.isCharging) " ⚡" else ""}",
            highlight = islandState.isCharging,
            accentColor = NothingEmerald,
            modifier = Modifier.weight(1f),
        )
        if (prefs.enableNetworkSpeedMonitor && prefs.islandEnabled) {
            TelemetryBentoPill(
                label = strings.bentoNetDown,
                value = NetworkSpeedMonitor.formatSpeed(islandState.networkSpeed.rxBytesPerSec),
                highlight = islandState.networkSpeed.rxBytesPerSec > 0L,
                accentColor = accent,
                modifier = Modifier.weight(1f),
            )
        } else {
            TelemetryBentoPill(
                label = strings.bentoQueued,
                value = "${islandState.activeEvents.size}",
                highlight = islandState.activeEvents.isNotEmpty(),
                accentColor = accent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PausedCapsuleBanner(
    pausedUntilMs: Long,
    strings: HomeStrings,
    accent: Color,
    onResume: () -> Unit,
) {
    var nowMs by remember(pausedUntilMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(pausedUntilMs) {
        if (pausedUntilMs <= 0L) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val remainingMin = (((pausedUntilMs - nowMs).coerceAtLeast(60_000L) + 59_999L) / 60_000L)
        .toInt()
        .coerceAtLeast(1)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_paused_banner"),
        shape = RoundedCornerShape(22.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, tint = accent)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.pausedBannerTitle(remainingMin),
                    style = MaterialTheme.typography.titleMedium,
                    color = NothingWhite,
                )
                Text(
                    text = strings.pausedBannerSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
            OutlinedButton(
                onClick = onResume,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("resume_capsule_button"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accent),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NothingWhite),
            ) {
                Text(strings.resumeCapsuleBtn, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MasterPowerCard(
    prefs: IslandPreferences,
    islandState: IslandState,
    permissions: PermissionStatusSnapshot,
    overlayHostStatus: OverlayHostStatus,
    overlayHostError: String?,
    unknownError: String,
    strings: HomeStrings,
    accent: Color,
    onToggleMaster: (Boolean) -> Unit,
    onNavigatePermissions: () -> Unit,
    onNavigateCalibrator: () -> Unit,
    onNavigateBehavior: () -> Unit = {},
) {
    val activeModulesCount = listOf(
        prefs.enableCallsModule,
        prefs.enableNavigationModule,
        prefs.enableMediaModule,
        prefs.enableTimersModule,
        prefs.enableAudioRecorderModule,
        prefs.enableBatteryBluetoothModule,
    ).count { it }
    val activePresetLabel = remember(prefs.deviceProfileId) {
        NothingDevicePreset.fromId(prefs.deviceProfileId)?.displayName
            ?: NothingDevicePreset.detectHardwareModel().displayName
    }
    val engineLabel = when {
        !permissions.anyOverlayReady -> strings.engineNeedPerms
        !prefs.islandEnabled -> strings.engineDisabled
        overlayHostStatus == OverlayHostStatus.ATTACH_ERROR ->
            strings.engineAttachError(overlayHostError ?: unknownError)
        overlayHostStatus == OverlayHostStatus.WAITING_ACCESSIBILITY_BIND ->
            strings.engineWaitingA11y
        prefs.hideWhenIdle && islandState.activeEvents.isEmpty() ->
            strings.engineIdleSleep
        overlayHostStatus == OverlayHostStatus.ACTIVE_ACCESSIBILITY ||
            (permissions.accessibilityGranted &&
                (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted)) ->
            strings.engineActiveA11y
        prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR ->
            strings.engineActiveBelowBar
        else ->
            strings.engineActiveStandard
    }
    NothingCard {
        NothingSwitchRow(
            title = strings.masterSwitchLabel,
            subtitle = engineLabel,
            checked = prefs.islandEnabled && permissions.anyOverlayReady,
            testTag = "master_island_switch",
            onCheckedChange = { wantEnable ->
                if (wantEnable && !permissions.anyOverlayReady) {
                    onNavigatePermissions()
                } else {
                    onToggleMaster(wantEnable)
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onNavigateCalibrator),
                shape = RoundedCornerShape(50),
                color = NothingSurfaceElevated,
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = activePresetLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingGrayLight,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = strings.calibratorTitle,
                        tint = NothingGrayLight,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onNavigateBehavior)
                    .testTag("home_modules_badge"),
                shape = RoundedCornerShape(50),
                color = if (prefs.enableAodMinimalMode) accent.copy(alpha = 0.14f) else NothingSurfaceElevated,
                border = BorderStroke(1.dp, if (prefs.enableAodMinimalMode) accent.copy(alpha = 0.5f) else NothingBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (prefs.enableAodMinimalMode) "AOD · MODS $activeModulesCount/6" else "MODS $activeModulesCount/6",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (prefs.enableAodMinimalMode) accent else NothingGrayLight,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingCorePermsBanner(
    strings: HomeStrings,
    onNavigatePermissions: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onNavigatePermissions),
        shape = RoundedCornerShape(22.dp),
        color = NothingRed.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = NothingRed)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.bannerCoreMissingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NothingWhite,
                )
                Text(
                    text = strings.bannerCoreMissingSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = NothingGrayLight,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun A11yTipBanner(
    strings: HomeStrings,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.bannerA11yTipTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NothingWhite,
                )
                Text(
                    text = strings.bannerA11yTipSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = NothingGrayLight,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun CockpitShortcutsRow(
    strings: HomeStrings,
    accent: Color,
    onNavigateCalibrator: () -> Unit,
    onNavigateLab: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onNavigateCalibrator)
                .testTag("home_calibrator_shortcut"),
            shape = RoundedCornerShape(20.dp),
            color = NothingSurfaceElevated,
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.calibratorTitle, style = MaterialTheme.typography.titleSmall, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(strings.calibratorSub, style = MaterialTheme.typography.labelSmall, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(18.dp))
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onNavigateLab)
                .testTag("home_lab_shortcut"),
            shape = RoundedCornerShape(20.dp),
            color = NothingSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesomeMotion, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.labTitle, style = MaterialTheme.typography.titleSmall, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(strings.labSub, style = MaterialTheme.typography.labelSmall, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HomeQuickControlsRow(
    strings: HomeStrings,
    islandState: IslandState,
    accent: Color,
    onNavigateAppearance: () -> Unit,
    onQuickPause15m: () -> Unit,
    onResumeCapsule: () -> Unit,
    onTriggerDemo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("home_quick_controls_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onNavigateAppearance)
                .testTag("home_appearance_shortcut"),
            shape = RoundedCornerShape(50),
            color = NothingSurfaceElevated,
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = strings.quickDesignChip,
                    style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            }
        }

        val paused = islandState.isCapsulePaused
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable { if (paused) onResumeCapsule() else onQuickPause15m() }
                .testTag("home_quick_pause_chip"),
            shape = RoundedCornerShape(50),
            color = if (paused) accent.copy(alpha = 0.2f) else NothingSurfaceElevated,
            border = BorderStroke(1.dp, if (paused) accent else NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = if (paused) accent else NothingGrayLight,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (paused) strings.resumeCapsuleBtn else strings.quickPause15mChip,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (paused) accent else NothingWhite,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onTriggerDemo)
                .testTag("home_quick_demo_chip"),
            shape = RoundedCornerShape(50),
            color = NothingSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = strings.quickDemoChip,
                    style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ActiveQueueCard(
    islandState: IslandState,
    strings: HomeStrings,
    accent: Color,
    callbacks: IslandActionCallbacks,
    onNavigateLab: () -> Unit,
    onTriggerDemo: () -> Unit = {},
) {
    NothingCard {
        if (islandState.activeEvents.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.activeQueueEmpty,
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onTriggerDemo,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_empty_try_demo"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NothingWhite),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.tryDemoBtn,
                            modifier = Modifier.padding(start = 6.dp),
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateLab),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = strings.openLabLink,
                            style = MaterialTheme.typography.labelMedium.copy(color = accent, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                islandState.activeEvents.forEach { ev ->
                    ActiveEventRow(
                        event = ev,
                        isSelected = ev.id == islandState.primaryEvent?.id,
                        strings = strings,
                        onSelect = { callbacks.onSelectEvent(ev.id) },
                        onDismiss = { callbacks.onDismissEvent(ev.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterCreditLine(strings: HomeStrings) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = strings.footerCredit(BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                color = NothingGrayLight,
            ),
        )
    }
}

@Composable
private fun ActiveEventRow(
    event: IslandEvent,
    isSelected: Boolean,
    strings: HomeStrings,
    onSelect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalIslandAccent.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = NothingSurfaceElevated,
        border = BorderStroke(1.dp, if (isSelected) accent else NothingBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = event.category.shortCode,
                        style = MaterialTheme.typography.labelSmall.copy(color = accent),
                    )
                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = strings.activePillBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = accent,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (event.isDemo) {
                        Text(
                            text = LocalAppStrings.current.island.demoBadge,
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingRed, fontWeight = FontWeight.Bold),
                        )
                    }
                }
                val descriptionText = describeEvent(event, strings)
                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "${strings.dismissCdPrefix} ${describeEvent(event, strings)}", tint = NothingGrayLight)
            }
        }
    }
}

private fun describeEvent(event: IslandEvent, strings: HomeStrings): String = when (event) {
    is IslandEvent.CallEvent -> "${event.callerName} • ${event.subtitle}"
    is IslandEvent.NavigationEvent -> "${event.distanceText} • ${event.instruction}"
    is IslandEvent.MediaEvent -> "${event.title} — ${event.artist}"
    is IslandEvent.NotificationEvent -> "${event.sender}: ${event.message}"
    is IslandEvent.TimerEvent -> "${event.label} (${InternalTimerEngine.formatDuration(event.currentMs)})"
    is IslandEvent.RecordingEvent -> "${event.label} (${InternalTimerEngine.formatDuration(event.elapsedMs)})"
    is IslandEvent.BluetoothEvent -> "${event.deviceName} (${if (event.isConnected) strings.btConnectedShort else strings.btDisconnectedShort})"
    is IslandEvent.BatteryEvent -> strings.batteryPrefix(event.levelPercent)
    is IslandEvent.LiveActivityEvent -> "${event.title} (${event.primaryMetric})"
    is IslandEvent.SystemExtraEvent -> event.title
}

@Composable
private fun TelemetryBentoPill(
    label: String,
    value: String,
    highlight: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = NothingCharcoal,
        border = BorderStroke(1.dp, if (highlight) accentColor.copy(alpha = 0.5f) else NothingBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = NothingGrayLight,
                    fontSize = 9.sp,
                ),
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DotoFontFamily,
                    color = if (highlight) accentColor else NothingWhite,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
