package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.prefs.CapsuleDensity
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.NothingThemePreset
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.components.LiveIslandPhoneBezelPreview
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingOptionChips
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    prefs: IslandPreferences,
    islandState: IslandState,
    callbacks: IslandActionCallbacks,
    onSelectStage: (IslandStage) -> Unit,
    onCapsuleDensityChange: (CapsuleDensity) -> Unit,
    onWidthChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onVerticalOffsetChange: (Float) -> Unit,
    onHorizontalOffsetChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onAccentChange: (String) -> Unit,
    onShowCameraCutoutChange: (Boolean) -> Unit,
    onExpandBelowCameraChange: (Boolean) -> Unit,
    onEnableSplitPillChange: (Boolean) -> Unit,
    onEnableLiquidMetaballChange: (Boolean) -> Unit,
    onEnableRealAudioVisualizerChange: (Boolean) -> Unit,
    onEnableAlbumArtTintingChange: (Boolean) -> Unit,
    onEnableMarqueeTextChange: (Boolean) -> Unit,
    onEnableBounceFeedbackChange: (Boolean) -> Unit,
    onOpenCalibrator: () -> Unit,
    onApplyThemePreset: (NothingThemePreset) -> Unit,
    onReset: () -> Unit,
    contentPadding: PaddingValues,
    previewStage: IslandStage = islandState.stage,
) {
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.appearance
    var previewExpanded by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.screenTitle,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = NothingWhite,
                            ),
                        )
                        Text(
                            text = strings.screenSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { previewExpanded = !previewExpanded }
                            .testTag("toggle_sticky_preview"),
                        shape = RoundedCornerShape(50),
                        color = NothingCharcoal,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (previewExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (previewExpanded) strings.hidePreviewCd else strings.showPreviewCd,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (previewExpanded) strings.hidePreviewBtn else strings.showPreviewBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingWhite,
                            )
                        }
                    }
                }
            }

            item(key = "live_preview") {
                AnimatedVisibility(visible = previewExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    ) {
                        LiveIslandPhoneBezelPreview(
                            state = islandState,
                            prefs = prefs,
                            callbacks = callbacks,
                            onSelectStage = onSelectStage,
                            previewStage = previewStage,
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenCalibrator),
                    shape = RoundedCornerShape(22.dp),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.calibratorCardTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = strings.calibratorCardSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight)
                    }
                }
            }

            item { NothingSectionHeader(title = strings.presetsTitle, trailing = strings.presetsBadge(NothingThemePreset.entries.size)) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NothingThemePreset.entries.forEach { preset ->
                        val presetColor = IslandAccentPreset.fromId(preset.accentColorId).color
                        val isActive = prefs.accentColorId == preset.accentColorId &&
                            prefs.capsuleDensity == preset.density &&
                            prefs.showCameraCutoutHole == preset.showCameraCutoutHole
                        PresetPill(
                            label = preset.label,
                            dotColor = presetColor,
                            isActive = isActive,
                            modifier = Modifier.testTag("theme_preset_${preset.id}"),
                        ) {
                            onApplyThemePreset(preset)
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = strings.geometryTitle) }

            item {
                NothingCard {
                    Text(
                        text = strings.densityTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = NothingWhite,
                    )
                    NothingOptionChips(
                        options = CapsuleDensity.entries,
                        selected = prefs.capsuleDensity,
                        labelOf = { it.label(lang) },
                        onSelect = onCapsuleDensityChange,
                    )
                    NothingSwitchRow(
                        title = strings.belowCamLabel,
                        subtitle = strings.belowCamDesc,
                        checked = prefs.expandBelowCamera,
                        onCheckedChange = onExpandBelowCameraChange,
                    )
                    NothingSwitchRow(
                        title = strings.cutoutLabel,
                        subtitle = strings.cutoutDesc,
                        checked = prefs.showCameraCutoutHole,
                        onCheckedChange = onShowCameraCutoutChange,
                    )
                    NothingSliderRow(
                        label = strings.widthSlider,
                        valueText = "${prefs.compactWidthDp.roundToInt()} ${strings.unitDp}",
                        value = prefs.compactWidthDp,
                        valueRange = 104f..200f,
                        onValueChange = onWidthChange,
                    )
                    NothingSliderRow(
                        label = strings.heightSlider,
                        valueText = "${prefs.compactHeightDp.roundToInt()} ${strings.unitDp}",
                        value = prefs.compactHeightDp,
                        valueRange = 28f..48f,
                        onValueChange = onHeightChange,
                    )
                    NothingSliderRow(
                        label = strings.verticalOffsetSlider,
                        valueText = "${if (prefs.verticalOffsetDp >= 0) "+" else ""}${prefs.verticalOffsetDp.roundToInt()} ${strings.unitDp}",
                        value = prefs.verticalOffsetDp,
                        valueRange = -12f..32f,
                        onValueChange = onVerticalOffsetChange,
                    )
                    NothingSliderRow(
                        label = strings.horizontalOffsetSlider,
                        valueText = "${if (prefs.horizontalOffsetDp >= 0) "+" else ""}${prefs.horizontalOffsetDp.roundToInt()} ${strings.unitDp}",
                        value = prefs.horizontalOffsetDp,
                        valueRange = -24f..24f,
                        onValueChange = onHorizontalOffsetChange,
                    )
                    NothingSliderRow(
                        label = strings.radiusSlider,
                        valueText = "${prefs.cornerRadiusDp.roundToInt()} ${strings.unitDp}",
                        value = prefs.cornerRadiusDp,
                        valueRange = 12f..36f,
                        onValueChange = onCornerRadiusChange,
                    )
                }
            }

            item { NothingSectionHeader(title = strings.glassSectionTitle) }

            item {
                NothingCard {
                    NothingSliderRow(
                        label = strings.alphaSlider,
                        valueText = "${(prefs.transparencyAlpha * 100).roundToInt()}${strings.unitPct}",
                        value = prefs.transparencyAlpha,
                        valueRange = 0.65f..1.0f,
                        onValueChange = onTransparencyChange,
                    )

                    Text(
                        text = strings.accentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = NothingWhite,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IslandAccentPreset.entries.forEach { preset ->
                            val selected = prefs.accentColorId == preset.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onAccentChange(preset.id) }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) NothingWhite else NothingBorder,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = preset.label,
                                            tint = if (preset == IslandAccentPreset.PURE_WHITE) NothingObsidian else NothingWhite,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = preset.label.split(" ").last(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) NothingWhite else NothingGrayLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = strings.visualPolishTitle, trailing = "v${BuildConfig.VERSION_NAME}") }

            item {
                NothingCard {
                    NothingSwitchRow(
                        title = strings.splitPillLabel,
                        subtitle = strings.splitPillDesc,
                        checked = prefs.enableSplitPill,
                        onCheckedChange = onEnableSplitPillChange,
                    )
                    NothingSwitchRow(
                        title = strings.metaballLabel,
                        subtitle = strings.metaballDesc,
                        checked = prefs.enableLiquidMetaball,
                        onCheckedChange = onEnableLiquidMetaballChange,
                        testTag = "switch_liquid_metaball",
                    )
                    NothingSwitchRow(
                        title = strings.visualizerLabel,
                        subtitle = strings.visualizerDesc,
                        checked = prefs.enableRealAudioVisualizer,
                        onCheckedChange = onEnableRealAudioVisualizerChange,
                        testTag = "switch_real_visualizer",
                    )
                    NothingSwitchRow(
                        title = strings.albumTintLabel,
                        subtitle = strings.albumTintDesc,
                        checked = prefs.enableAlbumArtTinting,
                        onCheckedChange = onEnableAlbumArtTintingChange,
                    )
                    NothingSwitchRow(
                        title = strings.marqueeLabel,
                        subtitle = strings.marqueeDesc,
                        checked = prefs.enableMarqueeText,
                        onCheckedChange = onEnableMarqueeTextChange,
                    )
                    NothingSwitchRow(
                        title = appStrings.lab.bounceLabel,
                        subtitle = appStrings.lab.bounceDesc,
                        checked = prefs.enableBounceFeedback,
                        onCheckedChange = onEnableBounceFeedbackChange,
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, NothingBorder),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.resetDefaultsBtn, color = NothingWhite)
                }
            }
        }
    }
}

@Composable
private fun PresetPill(
    label: String,
    dotColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = NothingSurfaceElevated,
        border = BorderStroke(if (isActive) 1.4.dp else 1.dp, if (isActive) dotColor else NothingBorder),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                ),
                color = NothingWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
