package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.NothingDevicePreset
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.CutoutTelemetry
import com.example.domain.model.IslandState
import com.example.ui.components.IslandPreviewBezelMode
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.components.UnifiedIslandPreviewBezel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * On-screen guided visual calibrator for Phone (3a) & Android devices.
 * Lets users drag the pill directly over the punch-hole camera reticle
 * and tune width, height, and corner radius with sub-dp precision.
 */
@Composable
fun CalibratorScreen(
    prefs: IslandPreferences,
    onWidthChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onVerticalOffsetChange: (Float) -> Unit,
    onHorizontalOffsetChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onShowCameraCutoutChange: (Boolean) -> Unit,
    onExpandBelowCameraChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    telemetry: CutoutTelemetry = CutoutTelemetry(),
    onSelectDevicePreset: (NothingDevicePreset) -> Unit = {},
    onAutoCalibrateCutout: () -> Boolean = { false },
    isExpandedLayout: Boolean = false,
    canUndoGeometry: Boolean = false,
    onUndoAdjustment: () -> Unit = {},
    stateBatteryLevel: Int = 100,
) {
    BackHandler(onBack = onBack)
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.calibrator
    val appStr = appStrings.appearance

    var dragX by remember(prefs.horizontalOffsetDp) { mutableFloatStateOf(prefs.horizontalOffsetDp) }
    var dragY by remember(prefs.verticalOffsetDp) { mutableFloatStateOf(prefs.verticalOffsetDp) }
    var calibrationFeedback by remember { mutableStateOf<String?>(null) }
    val detectedPreset = remember { NothingDevicePreset.detectHardwareModel() }
    val activePreset = remember(prefs.deviceProfileId) {
        NothingDevicePreset.fromId(prefs.deviceProfileId) ?: detectedPreset
    }

    LaunchedEffect(calibrationFeedback) {
        if (calibrationFeedback != null) {
            delay(2500L)
            calibrationFeedback = null
        }
    }

    val headerBlock: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("calibrator_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd, tint = NothingWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
                Text(
                    text = strings.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
            OutlinedButton(
                onClick = {
                    onUndoAdjustment()
                    calibrationFeedback = appStr.undoAppliedFeedback
                },
                enabled = canUndoGeometry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("calibrator_undo_button"),
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    1.dp,
                    if (canUndoGeometry) accent.copy(alpha = 0.7f) else NothingBorder.copy(alpha = 0.5f),
                ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = strings.undoAdjustmentBtn,
                    tint = if (canUndoGeometry) accent else NothingGrayLight.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.undoAdjustmentBtn,
                    color = if (canUndoGeometry) NothingWhite else NothingGrayLight.copy(alpha = 0.4f),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val previewBlock: @Composable () -> Unit = {
        UnifiedIslandPreviewBezel(
            mode = IslandPreviewBezelMode.CALIBRATOR_DRAG,
            prefs = prefs,
            state = IslandState(batteryLevel = stateBatteryLevel),
            dragX = dragX,
            dragY = dragY,
            onDragOffset = { dxDp, dyDp ->
                dragX = (dragX + dxDp).coerceIn(-60f, 60f)
                dragY = (dragY + dyDp).coerceIn(-30f, 32f)
            },
            onDragCommit = { x, y ->
                onHorizontalOffsetChange(x)
                onVerticalOffsetChange(y)
            },
            onDragCancelReset = {
                dragX = prefs.horizontalOffsetDp
                dragY = prefs.verticalOffsetDp
            },
            dragHandleText = strings.dragHandleText,
            unitDp = appStr.unitDp,
        )
    }

    val actionButtonsBlock: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    dragX = 0f
                    dragY = 0f
                    onHorizontalOffsetChange(0f)
                    onVerticalOffsetChange(0f)
                    calibrationFeedback = "${strings.centerBtn} · X 0 / Y 0 ${appStr.unitDp}"
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = NothingWhite)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.centerBtn, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.doneBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    val presetsCardBlock: @Composable () -> Unit = {
        NothingCard(borderColor = accent.copy(alpha = 0.45f)) {
            NothingSectionHeader(
                title = strings.devicePresetTitle,
                trailing = if (prefs.deviceProfileId == "auto") "${strings.devicePresetAuto} • ${detectedPreset.displayName}" else activePreset.displayName,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NothingDevicePreset.entries.forEach { preset ->
                    val selected = activePreset == preset
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectDevicePreset(preset)
                                calibrationFeedback = "${preset.displayName} · ${preset.localizedPlacement(lang)}"
                            }
                            .testTag("device_preset_${preset.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) accent.copy(alpha = 0.2f) else NothingSurfaceElevated,
                        border = BorderStroke(if (selected) 1.4.dp else 1.dp, if (selected) accent else NothingBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = NothingWhite,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = preset.localizedPlacement(lang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) accent else NothingGrayLight,
                                    fontSize = 10.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.presetSafeHint,
                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            )

            Button(
                onClick = {
                    val hardwareMeasured = onAutoCalibrateCutout()
                    calibrationFeedback = if (hardwareMeasured) {
                        strings.autoCalibratedToast
                    } else {
                        strings.autoCalibrateFallbackToast
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_auto_calibrate_cutout"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                ),
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.autoCalibrateBtn)
            }

            Text(
                text = if (telemetry.hasCutout) {
                    strings.cutoutTelemetrySummary(
                        Build.MODEL.orEmpty().ifBlank { activePreset.displayName },
                        dragY,
                        dragX,
                    )
                } else {
                    "${strings.cutoutMissing} • ${strings.cutoutNoneDesc}"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (telemetry.hasCutout) NothingEmerald else NothingGrayLight,
                ),
            )

            calibrationFeedback?.let { feedback ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NothingEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.labelMedium,
                        color = NothingEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    val slidersCardBlock: @Composable () -> Unit = {
        NothingCard {
            NothingSliderRow(
                label = strings.horizontalSlider,
                valueText = "${if (dragX >= 0) "+" else ""}${dragX.roundToInt()} ${appStr.unitDp}",
                value = dragX,
                valueRange = -60f..60f,
                onValueChange = {
                    dragX = it
                    onHorizontalOffsetChange(it)
                },
            )
            NothingSliderRow(
                label = strings.verticalSlider,
                valueText = "${if (dragY >= 0) "+" else ""}${dragY.roundToInt()} ${appStr.unitDp}",
                value = dragY,
                valueRange = -30f..32f,
                onValueChange = {
                    dragY = it
                    onVerticalOffsetChange(it)
                },
            )
            NothingSliderRow(
                label = appStr.widthSlider,
                valueText = "${prefs.compactWidthDp.roundToInt()} ${appStr.unitDp}",
                value = prefs.compactWidthDp,
                valueRange = 104f..200f,
                onValueChange = onWidthChange,
            )
            NothingSliderRow(
                label = appStr.heightSlider,
                valueText = "${prefs.compactHeightDp.roundToInt()} ${appStr.unitDp}",
                value = prefs.compactHeightDp,
                valueRange = 28f..48f,
                onValueChange = onHeightChange,
            )
            NothingSliderRow(
                label = appStr.radiusSlider,
                valueText = "${prefs.cornerRadiusDp.roundToInt()} ${appStr.unitDp}",
                value = prefs.cornerRadiusDp,
                valueRange = 12f..36f,
                onValueChange = onCornerRadiusChange,
            )
            NothingSwitchRow(
                title = strings.cutoutSwitchTitle,
                subtitle = strings.cutoutSwitchSub,
                checked = prefs.showCameraCutoutHole,
                onCheckedChange = onShowCameraCutoutChange,
            )
            NothingSwitchRow(
                title = strings.belowCamSwitchTitle,
                subtitle = strings.belowCamSwitchSub,
                checked = prefs.expandBelowCamera,
                onCheckedChange = onExpandBelowCameraChange,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingObsidian),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isExpandedLayout) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        start = 16.dp,
                        end = 16.dp,
                    )
                    .testTag("calibrator_two_pane_layout"),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    headerBlock()
                    previewBlock()
                    actionButtonsBlock()
                }
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    presetsCardBlock()
                    slidersCardBlock()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        start = 16.dp,
                        end = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                headerBlock()
                previewBlock()
                presetsCardBlock()
                slidersCardBlock()
                actionButtonsBlock()
            }
        }
    }
}

