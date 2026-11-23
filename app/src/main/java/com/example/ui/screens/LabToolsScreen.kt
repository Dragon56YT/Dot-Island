package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.engine.DemoScenario
import com.example.core.system.InternalTimerEngine
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixCircularRing
import com.example.ui.island.DotMatrixEqualizer
import com.example.ui.island.DotMatrixWaveform
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import java.io.File
import java.util.Locale

/**
 * Lab & Tools: consolida Herramientas Nativas (Temporizador y Grabadora),
 * Banco de Pruebas Demo, Física de Animaciones y Guía rápida de gestos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabToolsScreen(
    prefs: IslandPreferences,
    islandState: IslandState,
    permissions: PermissionStatusSnapshot,
    timerSnapshot: InternalTimerSnapshot,
    recorderSnapshot: RecorderSnapshot,
    onStartTimer: (Long, String) -> Unit,
    onStartStopwatch: () -> Unit,
    onStartPomodoro: () -> Unit = {},
    onSkipPomodoroPhase: () -> Unit = {},
    onToggleTimerPause: () -> Unit,
    onAddTimerMinute: () -> Unit,
    onStopTimer: () -> Unit,
    onStartRecording: () -> Boolean,
    onToggleRecordingPause: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePlayback: (File) -> Unit,
    onDeleteRecording: (File) -> Unit,
    onTriggerDemo: (DemoScenario) -> Unit,
    onTriggerComboDemo: () -> Unit,
    onTestGlyphPulse: () -> Unit,
    onClearDemos: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onProfileChange: (AnimationProfile) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onDotMatrixChange: (Boolean) -> Unit,
    onMicroInteractionsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBounceFeedbackChange: (Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    val accent = LocalIslandAccent.current
    var demoStage by remember { mutableStateOf(IslandStage.COMPACT) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onRefreshPermissions()
        if (granted) onStartRecording()
    }

    val springSpec = remember(prefs.animationProfile, prefs.animationSpeed, prefs.animationIntensity) {
        DotIslandMotion.dpSpring(prefs)
    }
    val demoWidth by animateDpAsState(
        targetValue = when (demoStage) {
            IslandStage.COMPACT -> 136.dp
            IslandStage.AUTO_EXPANDED -> 304.dp
            IslandStage.INTERACTIVE_EXPANDED -> 328.dp
            IslandStage.FULL_PANEL -> 340.dp
        },
        animationSpec = springSpec,
        label = "motion_lab_width",
    )
    val demoHeight by animateDpAsState(
        targetValue = when (demoStage) {
            IslandStage.COMPACT -> 36.dp
            IslandStage.AUTO_EXPANDED -> 68.dp
            IslandStage.INTERACTIVE_EXPANDED -> 112.dp
            IslandStage.FULL_PANEL -> 148.dp
        },
        animationSpec = springSpec,
        label = "motion_lab_height",
    )
    val demoRadius by animateDpAsState(
        targetValue = when (demoStage) {
            IslandStage.COMPACT -> 18.dp
            IslandStage.AUTO_EXPANDED -> 24.dp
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
                        text = "LAB & TOOLS",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "Herramientas nativas, banco de eventos DEMO, física spring y guía",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            // 1. Native Tools: Timer / Stopwatch + Audio Recorder
            item { NothingSectionHeader(title = "Herramientas nativas") }

            item {
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent)
                            Text("Temporizador & Cronómetro", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                        }
                        if (timerSnapshot.active) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = InternalTimerEngine.formatDuration(timerSnapshot.currentMs),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DotoFontFamily,
                                        color = accent,
                                    ),
                                )
                                val timerProg = if (timerSnapshot.totalMs > 0L) {
                                    (timerSnapshot.currentMs.toFloat() / timerSnapshot.totalMs).coerceIn(0f, 1f)
                                } else {
                                    0.5f
                                }
                                DotMatrixCircularRing(
                                    progress = timerProg,
                                    accentColor = accent,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                    }

                    if (!timerSnapshot.active) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LabQuickActionChip("1 min", Modifier.weight(1f)) { onStartTimer(60L, "Timer 1m") }
                                LabQuickActionChip("5 min", Modifier.weight(1f)) { onStartTimer(300L, "Timer 5m") }
                                LabQuickActionChip("10 min", Modifier.weight(1f)) { onStartTimer(600L, "Timer 10m") }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LabQuickActionChip("Pomodoro 25/5", Modifier.weight(1f).testTag("btn_start_pomodoro")) {
                                    onStartPomodoro()
                                }
                                LabQuickActionChip("15 min", Modifier.weight(1f)) { onStartTimer(900L, "Timer 15m") }
                                LabQuickActionChip("Crono", Modifier.weight(1f)) { onStartStopwatch() }
                            }
                        }
                    } else {
                        val buttonContentTint = if (accent == NothingWhite) NothingObsidian else NothingWhite
                        val isPomodoro = timerSnapshot.label.startsWith("Focus ") || timerSnapshot.label.startsWith("Descanso ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onToggleTimerPause,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = buttonContentTint,
                                ),
                            ) {
                                Icon(
                                    imageVector = if (timerSnapshot.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (timerSnapshot.isRunning) "Pausar" else "Reanudar")
                            }
                            if (isPomodoro) {
                                OutlinedButton(
                                    onClick = onSkipPomodoroPhase,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text("Saltar", color = NothingWhite)
                                }
                            } else if (!timerSnapshot.isStopwatch) {
                                OutlinedButton(
                                    onClick = onAddTimerMinute,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text("+1m", color = NothingWhite)
                                }
                            }
                            OutlinedButton(
                                onClick = onStopTimer,
                                modifier = Modifier.weight(0.85f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = NothingWhite)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Parar", color = NothingWhite, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = NothingRed)
                            Column {
                                Text("Grabadora de Audio", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                                Text(
                                    text = if (recorderSnapshot.isRecording) "Grabando en vivo hacia la isla" else "Activación explícita con micrófono",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                            }
                        }
                        if (recorderSnapshot.isRecording) {
                            Text(
                                text = InternalTimerEngine.formatDuration(recorderSnapshot.elapsedMs),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingRed,
                                ),
                            )
                        }
                    }

                    if (recorderSnapshot.isRecording) {
                        DotMatrixWaveform(
                            amplitude = recorderSnapshot.amplitude,
                            isActive = !recorderSnapshot.isPaused,
                            accentColor = NothingRed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onToggleRecordingPause,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(if (recorderSnapshot.isPaused) "Reanudar" else "Pausar", color = NothingWhite)
                            }
                            Button(
                                onClick = onStopRecording,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
                            ) {
                                Text("Detener y guardar", color = NothingWhite)
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (permissions.recordAudioGranted) {
                                    onStartRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = NothingSurfaceElevated),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = NothingRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (permissions.recordAudioGranted) "Iniciar grabación de audio" else "Conceder micrófono y grabar",
                                color = NothingWhite,
                            )
                        }
                    }

                    if (!recorderSnapshot.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NothingRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = recorderSnapshot.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingRed,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    if (recorderSnapshot.savedFiles.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recorderSnapshot.savedFiles.take(3).forEach { rec ->
                                val isPlaying = recorderSnapshot.playingFilePath == rec.file.absolutePath
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NothingSurfaceElevated)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.displayName, style = MaterialTheme.typography.bodyMedium, color = NothingWhite)
                                        Text("${rec.sizeKb} KB • M4A", style = MaterialTheme.typography.labelSmall, color = NothingGray)
                                    }
                                    Row {
                                        IconButton(onClick = { onTogglePlayback(rec.file) }) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlaying) "Detener" else "Reproducir",
                                                tint = accent,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteRecording(rec.file) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = NothingGrayLight)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Demo Mode Sandbox
            item {
                NothingSectionHeader(
                    title = "Banco de Demostración Visual",
                    trailing = "SIMULACIÓN LOCAL",
                )
            }

            item {
                NothingCard(borderColor = NothingRed.copy(alpha = 0.45f)) {
                    Text(
                        text = "Prueba escenarios reales, respuesta rápida en Mensajes, Split Pill con 2+ eventos o el pulso Glyph.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DemoScenario.entries.forEach { scenario ->
                            Surface(
                                modifier = Modifier
                                    .testTag("demo_${scenario.name.lowercase()}")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onTriggerDemo(scenario) },
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = scenario.label,
                                        style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onTriggerComboDemo),
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Combo Dual",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = NothingWhite,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onTestGlyphPulse),
                            shape = RoundedCornerShape(50),
                            color = NothingSurfaceElevated,
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Flare, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Pulso Glyph",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = NothingWhite,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (islandState.hasDemoEvents) {
                        OutlinedButton(
                            onClick = onClearDemos,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.5f)),
                        ) {
                            Text("Limpiar eventos DEMO", color = NothingRed)
                        }
                    }
                }
            }

            // 3. Live Motion Physics Testbed
            item { NothingSectionHeader(title = "Física y animaciones") }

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
                        targetValue = if (demoStage != IslandStage.COMPACT && prefs.expandBelowCamera) 28.dp else 0.dp,
                        animationSpec = springSpec,
                        label = "motion_lab_drop",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(NothingObsidian),
                        )
                        Surface(
                            modifier = Modifier
                                .padding(top = dropTop)
                                .width(demoWidth)
                                .height(demoHeight)
                                .clip(RoundedCornerShape(demoRadius))
                                .clickable {
                                    val stages = IslandStage.entries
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
                                if (demoStage != IslandStage.COMPACT) {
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
                        IslandStage.entries.forEachIndexed { idx, st ->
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

            item {
                NothingCard {
                    NothingSliderRow(
                        label = "Velocidad de animación",
                        valueText = String.format(Locale.US, "%.2fx", prefs.animationSpeed),
                        value = prefs.animationSpeed,
                        valueRange = 0.65f..1.55f,
                        onValueChange = onSpeedChange,
                    )
                    NothingSliderRow(
                        label = "Intensidad elástica",
                        valueText = String.format(Locale.US, "%.2fx", prefs.animationIntensity),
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
                        title = "Rebote / shake de feedback",
                        subtitle = "Sacudida orgánica horizontal cuando una acción está bloqueada",
                        checked = prefs.enableBounceFeedback,
                        onCheckedChange = onBounceFeedbackChange,
                    )
                    NothingSwitchRow(
                        title = "Respuesta háptica",
                        subtitle = "Vibración sutil al expandir, deslizar o mantener pulsado",
                        checked = prefs.enableHaptics,
                        onCheckedChange = onHapticsChange,
                    )
                }
            }

            // 4. Quick Usage & Gestures Guide
            item {
                NothingSectionHeader(
                    title = "Guía rápida de uso",
                    trailing = "GESTOS v1.0",
                )
            }

            item {
                NothingCard {
                    LabGuideRow("TOQUE", "Expande controles táctiles del evento activo o abre tus atajos y perfiles de sonido en Standby.")
                    LabGuideRow("MANTENER", "Abre el Panel Completo con selector múltiple, atajos fijados, red en vivo e historial.")
                    LabGuideRow("BORDES ↕", "Desliza verticalmente en el borde izquierdo (Volumen) o derecho (Brillo) de la cápsula.")
                    LabGuideRow("OTP 2FA", "Detecta códigos bancarios/SMS automáticamente para copiarlos en 1 toque.")
                    LabGuideRow("POMODORO", "Lanza ciclos 25/5 desde Lab y activa No Molestar automático durante el foco.")
                    LabGuideRow("RESPUESTA", "Usa los chips de 1 toque, voz o teclado inline cuando el móvil está desbloqueado.")
                    LabGuideRow("HORIZONTAL", "Elige en Reglas si la isla se oculta, se mueve junto a la cámara o permanece arriba.")
                    LabGuideRow("TILE RÁPIDO", "Añade el mosaico Dot Island en Ajustes Rápidos para activar o pausar en 1 toque.")
                }
            }
        }
    }
}

@Composable
private fun LabQuickActionChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = NothingSurfaceElevated,
        border = BorderStroke(1.dp, NothingBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = NothingWhite,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LabGuideRow(gesture: String, detail: String) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = NothingSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        ) {
            Text(
                text = gesture,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            modifier = Modifier.weight(1f),
        )
    }
}
