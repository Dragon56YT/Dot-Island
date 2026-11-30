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
                            text = "APARIENCIA",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = NothingWhite,
                            ),
                        )
                        Text(
                            text = "Temas, densidad, física líquida y despeje frontal",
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
                                contentDescription = if (previewExpanded) "Ocultar vista previa" else "Mostrar vista previa",
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (previewExpanded) "Ocultar" else "Mostrar",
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
                            Text("Abrir Calibrador Visual guiado", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = "Arrastra la cápsula sobre la retícula de la cámara del Phone (3a)",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight)
                    }
                }
            }

            item { NothingSectionHeader(title = "Temas y preajustes visuales", trailing = "5 TEMAS") }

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

            item { NothingSectionHeader(title = "Densidad y geometría") }

            item {
                NothingCard {
                    Text(
                        text = "Densidad de cápsula",
                        style = MaterialTheme.typography.titleMedium,
                        color = NothingWhite,
                    )
                    NothingOptionChips(
                        options = CapsuleDensity.entries,
                        selected = prefs.capsuleDensity,
                        labelOf = { it.label },
                        onSelect = onCapsuleDensityChange,
                    )
                    NothingSwitchRow(
                        title = "Desplegar bajo la cámara",
                        subtitle = "Al expandir la isla, desliza el panel debajo del recorte frontal para que la cámara nunca tape el texto",
                        checked = prefs.expandBelowCamera,
                        onCheckedChange = onExpandBelowCameraChange,
                    )
                    NothingSwitchRow(
                        title = "Integrar recorte de cámara",
                        subtitle = "Reserva un hueco central en estado compacto alrededor del lente frontal",
                        checked = prefs.showCameraCutoutHole,
                        onCheckedChange = onShowCameraCutoutChange,
                    )
                    NothingSliderRow(
                        label = "Anchura compacta",
                        valueText = "${prefs.compactWidthDp.roundToInt()} dp",
                        value = prefs.compactWidthDp,
                        valueRange = 104f..200f,
                        onValueChange = onWidthChange,
                    )
                    NothingSliderRow(
                        label = "Altura compacta",
                        valueText = "${prefs.compactHeightDp.roundToInt()} dp",
                        value = prefs.compactHeightDp,
                        valueRange = 28f..48f,
                        onValueChange = onHeightChange,
                    )
                    NothingSliderRow(
                        label = "Ajuste vertical (cámara)",
                        valueText = "${if (prefs.verticalOffsetDp >= 0) "+" else ""}${prefs.verticalOffsetDp.roundToInt()} dp",
                        value = prefs.verticalOffsetDp,
                        valueRange = -12f..32f,
                        onValueChange = onVerticalOffsetChange,
                    )
                    NothingSliderRow(
                        label = "Desplazamiento horizontal",
                        valueText = "${if (prefs.horizontalOffsetDp >= 0) "+" else ""}${prefs.horizontalOffsetDp.roundToInt()} dp",
                        value = prefs.horizontalOffsetDp,
                        valueRange = -24f..24f,
                        onValueChange = onHorizontalOffsetChange,
                    )
                    NothingSliderRow(
                        label = "Redondeo de bordes",
                        valueText = "${prefs.cornerRadiusDp.roundToInt()} dp",
                        value = prefs.cornerRadiusDp,
                        valueRange = 12f..36f,
                        onValueChange = onCornerRadiusChange,
                    )
                }
            }

            item { NothingSectionHeader(title = "Cristal y color de acento") }

            item {
                NothingCard {
                    NothingSliderRow(
                        label = "Opacidad / cristal esmerilado",
                        valueText = "${(prefs.transparencyAlpha * 100).roundToInt()}%",
                        value = prefs.transparencyAlpha,
                        valueRange = 0.65f..1.0f,
                        onValueChange = onTransparencyChange,
                    )

                    Text(
                        text = "Color de acento",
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

            item { NothingSectionHeader(title = "Pulido visual y metaball", trailing = "v1.0") }

            item {
                NothingCard {
                    NothingSwitchRow(
                        title = "Gota líquida dividida (Split Pill)",
                        subtitle = "Con 2+ eventos activos, divide la cápsula compacta mostrando el principal a la izquierda y el secundario a la derecha",
                        checked = prefs.enableSplitPill,
                        onCheckedChange = onEnableSplitPillChange,
                    )
                    NothingSwitchRow(
                        title = "Puente líquido orgánico (Metaball)",
                        subtitle = "Actívalo junto a Split Pill para unir ambos nodos con una estela fluida alrededor de la cámara",
                        checked = prefs.enableLiquidMetaball,
                        onCheckedChange = onEnableLiquidMetaballChange,
                        testTag = "switch_liquid_metaball",
                    )
                    NothingSwitchRow(
                        title = "Espectro FFT de audio real",
                        subtitle = "Las 6 columnas del ecualizador dot-matrix bailan al ritmo del audio en tiempo real",
                        checked = prefs.enableRealAudioVisualizer,
                        onCheckedChange = onEnableRealAudioVisualizerChange,
                        testTag = "switch_real_visualizer",
                    )
                    NothingSwitchRow(
                        title = "Color adaptativo por carátula",
                        subtitle = "Tiñe sutilmente el brillo y el borde de la cápsula con el color dominante del álbum",
                        checked = prefs.enableAlbumArtTinting,
                        onCheckedChange = onEnableAlbumArtTintingChange,
                    )
                    NothingSwitchRow(
                        title = "Texto deslizante (Marquee)",
                        subtitle = "Desplaza suavemente títulos largos de canciones o artistas sin cortarlos",
                        checked = prefs.enableMarqueeText,
                        onCheckedChange = onEnableMarqueeTextChange,
                    )
                    NothingSwitchRow(
                        title = "Rebote / shake de feedback",
                        subtitle = "Efecto elástico de aviso cuando una acción está bloqueada en pantalla de bloqueo",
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
                    Text("Restablecer valores de Nothing Phone (3a)", color = NothingWhite)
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
