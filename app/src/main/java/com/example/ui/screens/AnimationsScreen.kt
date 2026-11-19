package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixEqualizer
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
fun AnimationsScreen(
    prefs: IslandPreferences,
    onProfileChange: (AnimationProfile) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onDotMatrixChange: (Boolean) -> Unit,
    onMicroInteractionsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    val accent = LocalIslandAccent.current
    var demoStage by remember { mutableStateOf(com.example.domain.model.IslandStage.COMPACT) }

    val springSpec = remember(prefs.animationProfile, prefs.animationSpeed, prefs.animationIntensity) {
        DotIslandMotion.dpSpring(prefs)
    }

    val demoWidth by animateDpAsState(
        targetValue = when (demoStage) {
            com.example.domain.model.IslandStage.COMPACT -> 136.dp
            com.example.domain.model.IslandStage.AUTO_EXPANDED -> 304.dp
            com.example.domain.model.IslandStage.INTERACTIVE_EXPANDED -> 328.dp
            com.example.domain.model.IslandStage.FULL_PANEL -> 340.dp
        },
        animationSpec = springSpec,
        label = "motion_lab_width",
    )
    val demoHeight by animateDpAsState(
        targetValue = when (demoStage) {
            com.example.domain.model.IslandStage.COMPACT -> 36.dp
            com.example.domain.model.IslandStage.AUTO_EXPANDED -> 68.dp
            com.example.domain.model.IslandStage.INTERACTIVE_EXPANDED -> 112.dp
            com.example.domain.model.IslandStage.FULL_PANEL -> 148.dp
        },
        animationSpec = springSpec,
        label = "motion_lab_height",
    )
    val demoRadius by animateDpAsState(
        targetValue = when (demoStage) {
            com.example.domain.model.IslandStage.COMPACT -> 18.dp
            com.example.domain.model.IslandStage.AUTO_EXPANDED -> 24.dp
            else -> 28.dp
        },
        animationSpec = springSpec,
        label = "motion_lab_radius",
    )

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
                Column {
                    Text(
                        text = "ANIMACIONES",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "Motor de física spring, morphing orgánico y micro-efectos",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            // Live Motion Physics Testbed
            item {
                NothingCard(containerColor = NothingPitchBlack) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Banco de física en vivo", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                        Text(
                            text = prefs.animationProfile.label.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(color = accent),
                        )
                    }
                    val dropTop by animateDpAsState(
                        targetValue = if (demoStage != com.example.domain.model.IslandStage.COMPACT && prefs.expandBelowCamera) 28.dp else 0.dp,
                        animationSpec = springSpec,
                        label = "motion_lab_drop",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.NothingObsidian),
                        )
                        Surface(
                            modifier = Modifier
                                .padding(top = dropTop)
                                .width(demoWidth)
                                .height(demoHeight)
                                .clip(RoundedCornerShape(demoRadius))
                                .clickable {
                                    val stages = com.example.domain.model.IslandStage.entries
                                    demoStage = stages[(demoStage.ordinal + 1) % stages.size]
                                },
                            shape = RoundedCornerShape(demoRadius),
                            color = NothingCharcoal,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                if (demoStage != com.example.domain.model.IslandStage.COMPACT) {
                                    Text(
                                        text = "${demoStage.name.replace("_", " ")} • ${prefs.animationProfile.label.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp),
                                    )
                                }
                                DotMatrixEqualizer(
                                    isPlaying = prefs.enableMicroInteractions,
                                    accentColor = accent,
                                    modifier = Modifier.size(width = 24.dp, height = 16.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.example.domain.model.IslandStage.entries.forEachIndexed { idx, st ->
                            val active = demoStage == st
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { demoStage = st },
                                shape = RoundedCornerShape(50),
                                color = if (active) accent else NothingSurfaceElevated,
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = listOf("Compact", "Auto", "Controles", "Panel")[idx],
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (active && accent == NothingWhite) NothingObsidian else NothingWhite,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = "Perfiles de movimiento") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnimationProfile.entries.forEach { profile ->
                        val selected = prefs.animationProfile == profile
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { onProfileChange(profile) },
                            shape = RoundedCornerShape(22.dp),
                            color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = profile.label.uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = DotoFontFamily,
                                                color = if (selected) accent else NothingWhite,
                                            ),
                                        )
                                        if (profile == AnimationProfile.ULTRA) {
                                            Text(
                                                text = "RECOMENDADO",
                                                style = MaterialTheme.typography.labelSmall.copy(color = accent),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(profile.subtitle, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else NothingBorder),
                                )
                            }
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = "Ajuste fino y efectos") }

            item {
                NothingCard {
                    NothingSliderRow(
                        label = "Velocidad de animación",
                        valueText = String.format("%.2fx", prefs.animationSpeed),
                        value = prefs.animationSpeed,
                        valueRange = 0.65f..1.55f,
                        onValueChange = onSpeedChange,
                    )
                    NothingSliderRow(
                        label = "Intensidad elástica",
                        valueText = String.format("%.2fx", prefs.animationIntensity),
                        value = prefs.animationIntensity,
                        valueRange = 0.50f..1.40f,
                        onValueChange = onIntensityChange,
                    )
                    NothingSwitchRow(
                        title = "Efectos Dot-Matrix",
                        subtitle = "Trama geométrica de puntos en el panel completo y gráficos",
                        checked = prefs.enableDotMatrixEffects,
                        onCheckedChange = onDotMatrixChange,
                    )
                    NothingSwitchRow(
                        title = "Microinteracciones vivas",
                        subtitle = "Ecualizador reactivo, halos LED y pulsos continuos",
                        checked = prefs.enableMicroInteractions,
                        onCheckedChange = onMicroInteractionsChange,
                    )
                    NothingSwitchRow(
                        title = "Respuesta háptica",
                        subtitle = "Vibración sutil al expandir, deslizar o mantener pulsado",
                        checked = prefs.enableHaptics,
                        onCheckedChange = onHapticsChange,
                    )
                }
            }
        }
    }
}
