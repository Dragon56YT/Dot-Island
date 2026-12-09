package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.NothingDevicePreset
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import androidx.compose.animation.core.snap
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.island.DotMatrixLedPulse
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
fun NothingSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = NothingGrayLight,
                    letterSpacing = 1.4.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = NothingCharcoal,
                border = BorderStroke(0.8.dp, NothingBorder),
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = NothingGrayLight,
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NothingCharcoal,
    borderColor: Color = NothingBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
fun NothingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (checked && accent == NothingWhite) NothingObsidian else NothingWhite,
                checkedTrackColor = accent,
                uncheckedThumbColor = NothingGrayLight,
                uncheckedTrackColor = NothingSurfaceElevated,
                uncheckedBorderColor = NothingBorder,
            ),
        )
    }
}

@Composable
fun NothingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
) {
    val accent = LocalIslandAccent.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = NothingSurfaceElevated,
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accent,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = NothingWhite,
                activeTrackColor = accent,
                inactiveTrackColor = NothingSurfaceElevated,
            ),
        )
    }
}

@Composable
fun <T> NothingOptionChips(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) accent else NothingSurfaceElevated,
                label = "chip_bg",
            )
            val textColor = if (isSelected && accent == NothingWhite) NothingObsidian else NothingWhite
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(option) },
                shape = RoundedCornerShape(50),
                color = bg,
                border = BorderStroke(1.dp, if (isSelected) accent else NothingBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun PreviewScopedCallbacks(
    delegate: IslandActionCallbacks,
    currentStage: IslandStage,
    onSelectStage: (IslandStage) -> Unit,
): IslandActionCallbacks = androidx.compose.runtime.remember(delegate, currentStage, onSelectStage) {
    object : IslandActionCallbacks by delegate {
        override fun onTap() {
            val next = when (currentStage) {
                IslandStage.COMPACT -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.AUTO_EXPANDED -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.INTERACTIVE_EXPANDED -> IslandStage.FULL_PANEL
                IslandStage.FULL_PANEL -> IslandStage.COMPACT
            }
            onSelectStage(next)
        }

        override fun onLongPress() {
            onSelectStage(
                if (currentStage == IslandStage.FULL_PANEL) IslandStage.COMPACT else IslandStage.FULL_PANEL,
            )
        }

        override fun onCollapse() {
            onSelectStage(IslandStage.COMPACT)
        }

        override fun onExpandNextStage() {
            val next = when (currentStage) {
                IslandStage.COMPACT -> IslandStage.AUTO_EXPANDED
                IslandStage.AUTO_EXPANDED -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.INTERACTIVE_EXPANDED, IslandStage.FULL_PANEL -> IslandStage.FULL_PANEL
            }
            onSelectStage(next)
        }
    }
}

@Composable
fun LiveIslandPhoneBezelPreview(
    state: IslandState,
    prefs: IslandPreferences,
    callbacks: IslandActionCallbacks,
    onSelectStage: (IslandStage) -> Unit,
    modifier: Modifier = Modifier,
    previewStage: IslandStage = state.stage,
) {
    val accent = LocalIslandAccent.current
    val homeStrings = LocalAppStrings.current.home
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val activeModelBadge = androidx.compose.runtime.remember(prefs.deviceProfileId) {
        (NothingDevicePreset.fromId(prefs.deviceProfileId)
            ?: NothingDevicePreset.detectHardwareModel())
            .displayName
            .removePrefix("Nothing ")
            .uppercase()
    }
    val previewState = androidx.compose.runtime.remember(state, previewStage) {
        if (state.stage == previewStage) state else state.copy(stage = previewStage)
    }
    val previewCallbacks = PreviewScopedCallbacks(
        delegate = callbacks,
        currentStage = previewStage,
        onSelectStage = onSelectStage,
    )
    val isExpandedBelowCamera = previewStage != IslandStage.COMPACT && prefs.expandBelowCamera
    val cameraDropPadding by animateDpAsState(
        targetValue = if (isExpandedBelowCamera) 30.dp else 0.dp,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "preview_camera_drop",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = NothingPitchBlack,
        border = BorderStroke(1.2.dp, NothingBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Nothing Phone (3a) Bezel Simulation Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF101012), NothingPitchBlack),
                        )
                    )
                    .padding(top = 12.dp, bottom = 18.dp, start = 12.dp, end = 12.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isExpandedBelowCamera) homeStrings.previewBelowCameraActive else homeStrings.previewLiveBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (isExpandedBelowCamera) NothingEmerald else NothingGrayLight,
                                fontSize = 9.sp,
                            ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            DotMatrixLedPulse(
                                color = accent,
                                isPulsing = true,
                                showHalo = false,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = activeModelBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingGrayLight,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Simulated Phone (3a) top bar + physical punch-hole camera lens
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "17:26",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = NothingGrayLight.copy(alpha = 0.65f),
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF050507))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A2238)),
                                )
                            }
                            Text(
                                text = "5G ${previewState.batteryLevel}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = NothingGrayLight.copy(alpha = 0.65f),
                                ),
                            )
                        }

                        // Island capsule bounded strictly inside bezel width so nothing clips or crashes
                        androidx.compose.foundation.layout.BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = cameraDropPadding + (prefs.verticalOffsetDp.coerceAtLeast(0f) * 0.35f).dp,
                                    start = (prefs.horizontalOffsetDp.coerceAtLeast(0f) * 0.35f).dp,
                                    end = ((-prefs.horizontalOffsetDp).coerceAtLeast(0f) * 0.35f).dp,
                                ),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            DotIslandCapsule(
                                state = previewState,
                                prefs = prefs,
                                callbacks = previewCallbacks,
                                showCameraCutoutHole = prefs.showCameraCutoutHole,
                                maxAvailableWidthDp = maxWidth.value.coerceAtLeast(220f),
                                maxAvailableHeightDp = 390f,
                            )
                        }
                    }
                }
            }

            // Stage Selector Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(0.8.dp, NothingBorder))
                    .background(NothingCharcoal)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val stages = listOf(
                    IslandStage.COMPACT to homeStrings.stageCompact,
                    IslandStage.AUTO_EXPANDED to homeStrings.stageAuto,
                    IslandStage.INTERACTIVE_EXPANDED to homeStrings.stageControls,
                    IslandStage.FULL_PANEL to homeStrings.stagePanel,
                )
                stages.forEach { (stage, label) ->
                    val selected = previewStage == stage
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectStage(stage) }
                            .testTag("preview_stage_${stage.name.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) accent else NothingSurfaceElevated,
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
