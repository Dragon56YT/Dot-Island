package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.prefs.VisualizerStyle
import kotlinx.coroutines.flow.StateFlow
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
import com.example.ui.island.ClassicAudioVisualizerBars
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixEqualizer
import com.example.ui.island.DotMatrixLedPulse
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PreviewHighlightKind {
    SIZE,
    OFFSET,
    RADIUS,
    GLASS,
}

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
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    onVisualizerStyleChange: (VisualizerStyle) -> Unit = {},
    onEnableEdgeVipGlowChange: (Boolean) -> Unit = {},
    canUndoGeometry: Boolean = false,
    onUndoAdjustment: () -> Unit = {},
    onEnableOutdoorHighContrastChange: (Boolean) -> Unit = {},
) {
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.appearance
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    var previewExpanded by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var highlightKind by remember { mutableStateOf<PreviewHighlightKind?>(null) }
    var highlightSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(highlightSeq) {
        if (highlightSeq > 0) {
            delay(950L)
            highlightKind = null
        }
    }
    val highlightBadgeText = when (highlightKind) {
        PreviewHighlightKind.SIZE ->
            "${strings.previewHighlightSize} • ${prefs.compactWidthDp.roundToInt()}×${prefs.compactHeightDp.roundToInt()} ${strings.unitDp}"
        PreviewHighlightKind.OFFSET ->
            "${strings.previewHighlightOffset} • X ${if (prefs.horizontalOffsetDp >= 0f) "+" else ""}${prefs.horizontalOffsetDp.roundToInt()} / Y ${if (prefs.verticalOffsetDp >= 0f) "+" else ""}${prefs.verticalOffsetDp.roundToInt()} ${strings.unitDp}"
        PreviewHighlightKind.RADIUS ->
            "${strings.previewHighlightRadius} • ${prefs.cornerRadiusDp.roundToInt()} ${strings.unitDp}"
        PreviewHighlightKind.GLASS ->
            "${strings.previewHighlightGlass} • ${(prefs.transparencyAlpha * 100f).roundToInt()}${strings.unitPct}"
        null -> null
    }
    val triggerHighlight: (PreviewHighlightKind) -> Unit = { kind ->
        highlightKind = kind
        highlightSeq += 1
    }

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
                        canUndoGeometry = canUndoGeometry,
                        onUndoAdjustment = onUndoAdjustment,
                        onTogglePreview = { previewExpanded = !previewExpanded },
                    )
                    AnimatedVisibility(
                        visible = previewExpanded,
                        enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                    ) {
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
                                visualizerBandsFlow = visualizerBandsFlow,
                                highlightActive = highlightKind != null,
                                highlightBadgeText = highlightBadgeText,
                            )
                        }
                    }
                    if (!previewExpanded) {
                        AppearanceCollapsedStageBar(
                            strings = strings,
                            previewStage = previewStage,
                            accent = accent,
                            onSelectStage = onSelectStage,
                        )
                    }
                    CalibratorShortcutCard(
                        strings = strings,
                        accent = accent,
                        onOpenCalibrator = onOpenCalibrator,
                    )
                    ResetAppearanceButton(strings = strings, onReset = onReset)
                }

                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppearanceSectionJumpBar(
                        strings = strings,
                        accent = accent,
                        baseOffset = 0,
                        onJumpToIndex = { idx ->
                            scope.launch { listState.animateScrollToItem(idx) }
                        },
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("appearance_lazy_column"),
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
                        reducedMotion = reducedMotion,
                        onOpenCalibrator = onOpenCalibrator,
                        onApplyQuickBundle = onApplyQuickBundle,
                        onApplyThemePreset = onApplyThemePreset,
                        onCapsuleDensityChange = onCapsuleDensityChange,
                        onExpandBelowCameraChange = onExpandBelowCameraChange,
                        onShowCameraCutoutChange = onShowCameraCutoutChange,
                        onWidthChange = {
                            triggerHighlight(PreviewHighlightKind.SIZE)
                            onWidthChange(it)
                        },
                        onHeightChange = {
                            triggerHighlight(PreviewHighlightKind.SIZE)
                            onHeightChange(it)
                        },
                        onVerticalOffsetChange = {
                            triggerHighlight(PreviewHighlightKind.OFFSET)
                            onVerticalOffsetChange(it)
                        },
                        onHorizontalOffsetChange = {
                            triggerHighlight(PreviewHighlightKind.OFFSET)
                            onHorizontalOffsetChange(it)
                        },
                        onCornerRadiusChange = {
                            triggerHighlight(PreviewHighlightKind.RADIUS)
                            onCornerRadiusChange(it)
                        },
                        onTransparencyChange = {
                            triggerHighlight(PreviewHighlightKind.GLASS)
                            onTransparencyChange(it)
                        },
                        onAccentChange = onAccentChange,
                        onEnableSplitPillChange = onEnableSplitPillChange,
                        onEnableLiquidMetaballChange = onEnableLiquidMetaballChange,
                        onEnableRealAudioVisualizerChange = onEnableRealAudioVisualizerChange,
                        onEnableAlbumArtTintingChange = onEnableAlbumArtTintingChange,
                        onEnableMarqueeTextChange = onEnableMarqueeTextChange,
                        onEnableBounceFeedbackChange = onEnableBounceFeedbackChange,
                        onEnableAodMinimalModeChange = onEnableAodMinimalModeChange,
                        onEnableAodBurnInShiftChange = onEnableAodBurnInShiftChange,
                        onVisualizerStyleChange = onVisualizerStyleChange,
                        onEnableEdgeVipGlowChange = onEnableEdgeVipGlowChange,
                        onEnableOutdoorHighContrastChange = onEnableOutdoorHighContrastChange,
                        onReset = onReset,
                    )
                    }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppearanceHeaderRow(
                        strings = strings,
                        accent = accent,
                        previewExpanded = previewExpanded,
                        canUndoGeometry = canUndoGeometry,
                        onUndoAdjustment = onUndoAdjustment,
                        onTogglePreview = { previewExpanded = !previewExpanded },
                    )
                    AnimatedVisibility(
                        visible = previewExpanded,
                        enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .testTag("appearance_sticky_preview"),
                        ) {
                            LiveIslandPhoneBezelPreview(
                                state = islandState,
                                prefs = prefs,
                                callbacks = callbacks,
                                onSelectStage = onSelectStage,
                                previewStage = previewStage,
                                visualizerBandsFlow = visualizerBandsFlow,
                                highlightActive = highlightKind != null,
                                highlightBadgeText = highlightBadgeText,
                            )
                        }
                    }
                    if (!previewExpanded) {
                        AppearanceCollapsedStageBar(
                            strings = strings,
                            previewStage = previewStage,
                            accent = accent,
                            onSelectStage = onSelectStage,
                        )
                    }
                    AppearanceSectionJumpBar(
                        strings = strings,
                        accent = accent,
                        baseOffset = 1,
                        onJumpToIndex = { idx ->
                            scope.launch { listState.animateScrollToItem(idx) }
                        },
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("appearance_lazy_column"),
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
                        reducedMotion = reducedMotion,
                        onOpenCalibrator = onOpenCalibrator,
                        onApplyQuickBundle = onApplyQuickBundle,
                        onApplyThemePreset = onApplyThemePreset,
                        onCapsuleDensityChange = onCapsuleDensityChange,
                        onExpandBelowCameraChange = onExpandBelowCameraChange,
                        onShowCameraCutoutChange = onShowCameraCutoutChange,
                        onWidthChange = {
                            triggerHighlight(PreviewHighlightKind.SIZE)
                            onWidthChange(it)
                        },
                        onHeightChange = {
                            triggerHighlight(PreviewHighlightKind.SIZE)
                            onHeightChange(it)
                        },
                        onVerticalOffsetChange = {
                            triggerHighlight(PreviewHighlightKind.OFFSET)
                            onVerticalOffsetChange(it)
                        },
                        onHorizontalOffsetChange = {
                            triggerHighlight(PreviewHighlightKind.OFFSET)
                            onHorizontalOffsetChange(it)
                        },
                        onCornerRadiusChange = {
                            triggerHighlight(PreviewHighlightKind.RADIUS)
                            onCornerRadiusChange(it)
                        },
                        onTransparencyChange = {
                            triggerHighlight(PreviewHighlightKind.GLASS)
                            onTransparencyChange(it)
                        },
                        onAccentChange = onAccentChange,
                        onEnableSplitPillChange = onEnableSplitPillChange,
                        onEnableLiquidMetaballChange = onEnableLiquidMetaballChange,
                        onEnableRealAudioVisualizerChange = onEnableRealAudioVisualizerChange,
                        onEnableAlbumArtTintingChange = onEnableAlbumArtTintingChange,
                        onEnableMarqueeTextChange = onEnableMarqueeTextChange,
                        onEnableBounceFeedbackChange = onEnableBounceFeedbackChange,
                        onEnableAodMinimalModeChange = onEnableAodMinimalModeChange,
                        onEnableAodBurnInShiftChange = onEnableAodBurnInShiftChange,
                        onVisualizerStyleChange = onVisualizerStyleChange,
                        onEnableEdgeVipGlowChange = onEnableEdgeVipGlowChange,
                        onEnableOutdoorHighContrastChange = onEnableOutdoorHighContrastChange,
                        onReset = onReset,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSectionJumpBar(
    strings: AppearanceStrings,
    accent: Color,
    baseOffset: Int,
    onJumpToIndex: (Int) -> Unit,
) {
    val sections = remember(strings, baseOffset) {
        listOf(
            strings.jumpBundles to baseOffset + 0,
            strings.jumpPresets to baseOffset + 2,
            strings.jumpGeometry to baseOffset + 4,
            strings.jumpGlass to baseOffset + 6,
            strings.jumpEffects to baseOffset + 8,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("appearance_section_jump_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEachIndexed { idx, (label, itemIdx) ->
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onJumpToIndex(itemIdx) }
                    .testTag("appearance_jump_$idx"),
                shape = RoundedCornerShape(50),
                color = NothingCharcoal,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingWhite,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceCollapsedStageBar(
    strings: AppearanceStrings,
    previewStage: IslandStage,
    accent: Color,
    onSelectStage: (IslandStage) -> Unit,
) {
    val stages = remember(strings) {
        listOf(
            IslandStage.COMPACT to strings.previewCompactBtn,
            IslandStage.AUTO_EXPANDED to strings.previewAutoBtn,
            IslandStage.INTERACTIVE_EXPANDED to strings.previewControlsBtn,
            IslandStage.FULL_PANEL to strings.previewPanelBtn,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("appearance_collapsed_stage_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        stages.forEach { (stage, label) ->
            val selected = previewStage == stage
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectStage(stage) },
                shape = RoundedCornerShape(50),
                color = if (selected) accent else NothingSurfaceElevated,
                border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        maxLines = 1,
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
    reducedMotion: Boolean = false,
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
    onVisualizerStyleChange: (VisualizerStyle) -> Unit,
    onEnableEdgeVipGlowChange: (Boolean) -> Unit,
    onEnableOutdoorHighContrastChange: (Boolean) -> Unit,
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
                sliderTestTag = "appearance_width_slider",
            )
            NothingSliderRow(
                label = strings.heightSlider,
                valueText = "${prefs.compactHeightDp.roundToInt()} ${strings.unitDp}",
                value = prefs.compactHeightDp,
                valueRange = 28f..48f,
                onValueChange = onHeightChange,
                sliderTestTag = "appearance_height_slider",
            )
            NothingSliderRow(
                label = strings.verticalOffsetSlider,
                valueText = "${if (prefs.verticalOffsetDp >= 0) "+" else ""}${prefs.verticalOffsetDp.roundToInt()} ${strings.unitDp}",
                value = prefs.verticalOffsetDp,
                valueRange = -30f..32f,
                onValueChange = onVerticalOffsetChange,
                sliderTestTag = "appearance_v_offset_slider",
            )
            NothingSliderRow(
                label = strings.horizontalOffsetSlider,
                valueText = "${if (prefs.horizontalOffsetDp >= 0) "+" else ""}${prefs.horizontalOffsetDp.roundToInt()} ${strings.unitDp}",
                value = prefs.horizontalOffsetDp,
                valueRange = -60f..60f,
                onValueChange = onHorizontalOffsetChange,
                sliderTestTag = "appearance_h_offset_slider",
            )
            NothingSliderRow(
                label = strings.radiusSlider,
                valueText = "${prefs.cornerRadiusDp.roundToInt()} ${strings.unitDp}",
                value = prefs.cornerRadiusDp,
                valueRange = 12f..36f,
                onValueChange = onCornerRadiusChange,
                sliderTestTag = "appearance_radius_slider",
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
                sliderTestTag = "appearance_alpha_slider",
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
                title = strings.outdoorContrastLabel,
                subtitle = strings.outdoorContrastDesc,
                checked = prefs.enableOutdoorHighContrast,
                onCheckedChange = onEnableOutdoorHighContrastChange,
                testTag = "switch_outdoor_high_contrast",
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
                title = strings.visualizerLabel,
                subtitle = strings.visualizerDesc,
                checked = prefs.enableRealAudioVisualizer,
                onCheckedChange = onEnableRealAudioVisualizerChange,
                testTag = "switch_real_visualizer",
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.visualizerStyleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NothingWhite,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisualizerStyle.entries.forEach { style ->
                        val selected = prefs.visualizerStyle == style
                        val textColor = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onVisualizerStyleChange(style) }
                                .testTag("visualizer_style_${style.name.lowercase()}"),
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent else NothingSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = style.label(lang),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = textColor,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = prefs.visualizerStyle.description(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
                // Interactive Equalizer Style Comparator
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appearance_visualizer_comparator"),
                    shape = RoundedCornerShape(16.dp),
                    color = NothingSurfaceElevated.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, NothingBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.visualizerComparatorTitle,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accent,
                            ),
                        )
                        Text(
                            text = strings.visualizerComparatorSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = NothingGrayLight,
                        )
                        val demoBands = remember { listOf(0.38f, 0.75f, 0.92f, 0.54f, 0.81f, 0.44f) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VisualizerStyle.entries.forEach { style ->
                                val selected = prefs.visualizerStyle == style
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onVisualizerStyleChange(style) }
                                        .testTag("comparator_tile_${style.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) accent.copy(alpha = 0.14f) else NothingCharcoal,
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 0.8.dp,
                                        color = if (selected) accent else NothingBorder,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.size(width = 44.dp, height = 22.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            when (style) {
                                                VisualizerStyle.CLASSIC_FFT -> ClassicAudioVisualizerBars(
                                                    isPlaying = true,
                                                    accentColor = accent,
                                                    enableAnimation = !reducedMotion,
                                                    spectrumBands = demoBands,
                                                    modifier = Modifier.size(width = 36.dp, height = 18.dp),
                                                )
                                                VisualizerStyle.DOT_MATRIX_EQ -> DotMatrixEqualizer(
                                                    isPlaying = true,
                                                    accentColor = accent,
                                                    enableAnimation = !reducedMotion,
                                                    spectrumBands = demoBands,
                                                    modifier = Modifier.size(width = 36.dp, height = 18.dp),
                                                )
                                                VisualizerStyle.CAPSULE_PULSE_GLOW -> Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    DotMatrixLedPulse(
                                                        color = accent,
                                                        isPulsing = true,
                                                        showHalo = true,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                    DotMatrixEqualizer(
                                                        isPlaying = true,
                                                        accentColor = accent,
                                                        enableAnimation = !reducedMotion,
                                                        spectrumBands = demoBands,
                                                        modifier = Modifier.size(width = 22.dp, height = 14.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = style.label(lang),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) NothingWhite else NothingGrayLight,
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
        }
    }

    item {
        var advancedExpanded by rememberSaveable { mutableStateOf(false) }
        val activeAdvancedCount = listOf(
            prefs.enableSplitPill,
            prefs.enableLiquidMetaball,
            prefs.enableEdgeVipGlow,
            prefs.enableAlbumArtTinting,
            prefs.enableAodMinimalMode,
        ).count { it }
        NothingCard(borderColor = if (advancedExpanded) accent.copy(alpha = 0.45f) else NothingBorder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { advancedExpanded = !advancedExpanded }
                    .testTag("appearance_advanced_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(strings.advancedSectionTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = strings.advancedActiveCountFmt(activeAdvancedCount),
                                style = MaterialTheme.typography.labelSmall.copy(color = accent, fontSize = 10.sp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.advancedSectionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                }
                Icon(
                    imageVector = if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = strings.advancedSectionTitle,
                    tint = accent,
                )
            }
            AnimatedVisibility(
                visible = advancedExpanded,
                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        title = strings.edgeVipGlowLabel,
                        subtitle = strings.edgeVipGlowDesc,
                        checked = prefs.enableEdgeVipGlow,
                        onCheckedChange = onEnableEdgeVipGlowChange,
                        testTag = "switch_edge_vip_glow",
                    )
                    NothingSwitchRow(
                        title = strings.albumTintLabel,
                        subtitle = strings.albumTintDesc,
                        checked = prefs.enableAlbumArtTinting,
                        onCheckedChange = onEnableAlbumArtTintingChange,
                    )
                    NothingSwitchRow(
                        title = strings.aodMinimalLabel,
                        subtitle = strings.aodMinimalDesc,
                        checked = prefs.enableAodMinimalMode,
                        onCheckedChange = onEnableAodMinimalModeChange,
                        testTag = "switch_aod_minimal_mode",
                    )
                    AnimatedVisibility(
                        visible = prefs.enableAodMinimalMode,
                        enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                    ) {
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
    canUndoGeometry: Boolean,
    onUndoAdjustment: () -> Unit,
    onTogglePreview: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                .clickable(enabled = canUndoGeometry, onClick = onUndoAdjustment)
                .testTag("appearance_undo_button"),
            shape = RoundedCornerShape(50),
            color = NothingCharcoal,
            border = BorderStroke(1.dp, if (canUndoGeometry) accent.copy(alpha = 0.7f) else NothingBorder.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = strings.undoAdjustmentBtn,
                    tint = if (canUndoGeometry) accent else NothingGrayLight.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = strings.undoAdjustmentBtn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canUndoGeometry) NothingWhite else NothingGrayLight.copy(alpha = 0.4f),
                )
            }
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
