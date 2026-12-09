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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.prefs.AppearanceQuickBundle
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
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppearanceStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.IslandAccentPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlin.math.abs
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
    onEnableAodMinimalModeChange: (Boolean) -> Unit = {},
    onEnableAodBurnInShiftChange: (Boolean) -> Unit = {},
    onApplyQuickBundle: (AppearanceQuickBundle) -> Unit = {},
    isExpandedLayout: Boolean = false,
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
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AppearanceHeaderRow(
                        strings = strings,
                        accent = accent,
                        previewExpanded = previewExpanded,
                        onTogglePreview = { previewExpanded = !previewExpanded },
                    )
                    AnimatedVisibility(visible = previewExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("appearance_sticky_preview"),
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
                    CalibratorShortcutCard(
                        strings = strings,
                        accent = accent,
                        onOpenCalibrator = onOpenCalibrator,
                    )
                    ResetAppearanceButton(strings = strings, onReset = onReset)
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(
                        bottom = contentPadding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    appearanceControlsItems(
                        prefs = prefs,
                        lang = lang,
                        strings = strings,
                        bounceLabel = appStrings.lab.bounceLabel,
                        bounceDesc = appStrings.lab.bounceDesc,
                        accent = accent,
                        includeCalibratorAndReset = false,
                        onOpenCalibrator = onOpenCalibrator,
                        onApplyQuickBundle = onApplyQuickBundle,
                        onApplyThemePreset = onApplyThemePreset,
                        onCapsuleDensityChange = onCapsuleDensityChange,
                        onExpandBelowCameraChange = onExpandBelowCameraChange,
                        onShowCameraCutoutChange = onShowCameraCutoutChange,
                        onWidthChange = onWidthChange,
                        onHeightChange = onHeightChange,
                        onVerticalOffsetChange = onVerticalOffsetChange,
                        onHorizontalOffsetChange = onHorizontalOffsetChange,
                        onCornerRadiusChange = onCornerRadiusChange,
                        onTransparencyChange = onTransparencyChange,
                        onAccentChange = onAccentChange,
                        onEnableSplitPillChange = onEnableSplitPillChange,
                        onEnableLiquidMetaballChange = onEnableLiquidMetaballChange,
                        onEnableRealAudioVisualizerChange = onEnableRealAudioVisualizerChange,
                        onEnableAlbumArtTintingChange = onEnableAlbumArtTintingChange,
                        onEnableMarqueeTextChange = onEnableMarqueeTextChange,
                        onEnableBounceFeedbackChange = onEnableBounceFeedbackChange,
                        onEnableAodMinimalModeChange = onEnableAodMinimalModeChange,
                        onEnableAodBurnInShiftChange = onEnableAodBurnInShiftChange,
                        onReset = onReset,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(top = contentPadding.calculateTopPadding() + 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppearanceHeaderRow(
                        strings = strings,
                        accent = accent,
                        previewExpanded = previewExpanded,
                        onTogglePreview = { previewExpanded = !previewExpanded },
                    )
                    AnimatedVisibility(visible = previewExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("appearance_sticky_preview"),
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

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        start = 16.dp,
                        end = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    appearanceControlsItems(
                        prefs = prefs,
                        lang = lang,
                        strings = strings,
                        bounceLabel = appStrings.lab.bounceLabel,
                        bounceDesc = appStrings.lab.bounceDesc,
                        accent = accent,
                        includeCalibratorAndReset = true,
                        onOpenCalibrator = onOpenCalibrator,
                        onApplyQuickBundle = onApplyQuickBundle,
                        onApplyThemePreset = onApplyThemePreset,
                        onCapsuleDensityChange = onCapsuleDensityChange,
                        onExpandBelowCameraChange = onExpandBelowCameraChange,
                        onShowCameraCutoutChange = onShowCameraCutoutChange,
                        onWidthChange = onWidthChange,
                        onHeightChange = onHeightChange,
                        onVerticalOffsetChange = onVerticalOffsetChange,
                        onHorizontalOffsetChange = onHorizontalOffsetChange,
                        onCornerRadiusChange = onCornerRadiusChange,
                        onTransparencyChange = onTransparencyChange,
                        onAccentChange = onAccentChange,
                        onEnableSplitPillChange = onEnableSplitPillChange,
                        onEnableLiquidMetaballChange = onEnableLiquidMetaballChange,
                        onEnableRealAudioVisualizerChange = onEnableRealAudioVisualizerChange,
                        onEnableAlbumArtTintingChange = onEnableAlbumArtTintingChange,
                        onEnableMarqueeTextChange = onEnableMarqueeTextChange,
                        onEnableBounceFeedbackChange = onEnableBounceFeedbackChange,
                        onEnableAodMinimalModeChange = onEnableAodMinimalModeChange,
                        onEnableAodBurnInShiftChange = onEnableAodBurnInShiftChange,
                        onReset = onReset,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.appearanceControlsItems(
    prefs: IslandPreferences,
    lang: AppLanguage,
    strings: AppearanceStrings,
    bounceLabel: String,
    bounceDesc: String,
    accent: Color,
    includeCalibratorAndReset: Boolean,
    onOpenCalibrator: () -> Unit,
    onApplyQuickBundle: (AppearanceQuickBundle) -> Unit,
    onApplyThemePreset: (NothingThemePreset) -> Unit,
    onCapsuleDensityChange: (CapsuleDensity) -> Unit,
    onExpandBelowCameraChange: (Boolean) -> Unit,
    onShowCameraCutoutChange: (Boolean) -> Unit,
    onWidthChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onVerticalOffsetChange: (Float) -> Unit,
    onHorizontalOffsetChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onAccentChange: (String) -> Unit,
    onEnableSplitPillChange: (Boolean) -> Unit,
    onEnableLiquidMetaballChange: (Boolean) -> Unit,
    onEnableRealAudioVisualizerChange: (Boolean) -> Unit,
    onEnableAlbumArtTintingChange: (Boolean) -> Unit,
    onEnableMarqueeTextChange: (Boolean) -> Unit,
    onEnableBounceFeedbackChange: (Boolean) -> Unit,
    onEnableAodMinimalModeChange: (Boolean) -> Unit,
    onEnableAodBurnInShiftChange: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    if (includeCalibratorAndReset) {
        item {
            CalibratorShortcutCard(
                strings = strings,
                accent = accent,
                onOpenCalibrator = onOpenCalibrator,
            )
        }
    }

    item {
        NothingSectionHeader(
            title = strings.quickBundlesTitle,
            trailing = "${AppearanceQuickBundle.entries.size}",
        )
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = strings.quickBundlesSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NothingGrayLight,
            )
            AppearanceQuickBundle.entries.forEach { bundle ->
                val target = prefs.withQuickBundle(bundle)
                val isSelected = prefs.accentColorId == target.accentColorId &&
                    prefs.capsuleDensity == target.capsuleDensity &&
                    abs(prefs.transparencyAlpha - target.transparencyAlpha) < 0.03f &&
                    prefs.enableDotMatrixEffects == target.enableDotMatrixEffects
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onApplyQuickBundle(bundle) }
                        .testTag("quick_bundle_${bundle.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) NothingSurfaceElevated else NothingCharcoal,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else NothingBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.2f) else NothingSurfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isSelected) accent else NothingGrayLight,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = bundle.title(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NothingWhite,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = bundle.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = accent,
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = bundle.description(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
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
                valueRange = -60f..60f,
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
                    val localizedLabel = preset.label(lang)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onAccentChange(preset.id) }
                            .semantics { contentDescription = localizedLabel }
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
                                    contentDescription = localizedLabel,
                                    tint = if (preset == IslandAccentPreset.PURE_WHITE) NothingObsidian else NothingWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = localizedLabel.split(" ").last(),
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
                title = bounceLabel,
                subtitle = bounceDesc,
                checked = prefs.enableBounceFeedback,
                onCheckedChange = onEnableBounceFeedbackChange,
            )
            NothingSwitchRow(
                title = strings.aodMinimalLabel,
                subtitle = strings.aodMinimalDesc,
                checked = prefs.enableAodMinimalMode,
                onCheckedChange = onEnableAodMinimalModeChange,
                testTag = "switch_aod_minimal_mode",
            )
            AnimatedVisibility(visible = prefs.enableAodMinimalMode) {
                NothingSwitchRow(
                    title = strings.aodBurnInLabel,
                    subtitle = strings.aodBurnInDesc,
                    checked = prefs.enableAodBurnInShift,
                    onCheckedChange = onEnableAodBurnInShiftChange,
                    testTag = "switch_aod_burn_in_shift",
                )
            }
        }
    }

    if (includeCalibratorAndReset) {
        item {
            ResetAppearanceButton(strings = strings, onReset = onReset)
        }
    }
}

@Composable
private fun AppearanceHeaderRow(
    strings: AppearanceStrings,
    accent: Color,
    previewExpanded: Boolean,
    onTogglePreview: () -> Unit,
) {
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
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onTogglePreview)
                .testTag("toggle_sticky_preview"),
            shape = RoundedCornerShape(50),
            color = NothingCharcoal,
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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

@Composable
private fun CalibratorShortcutCard(
    strings: AppearanceStrings,
    accent: Color,
    onOpenCalibrator: () -> Unit,
) {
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

@Composable
private fun ResetAppearanceButton(
    strings: AppearanceStrings,
    onReset: () -> Unit,
) {
    OutlinedButton(
        onClick = onReset,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, NothingBorder),
    ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.resetDefaultsBtn, color = NothingWhite)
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
            .heightIn(min = 48.dp)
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
