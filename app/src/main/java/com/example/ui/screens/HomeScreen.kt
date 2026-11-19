package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.engine.DemoScenario
import com.example.core.system.InternalTimerEngine
import com.example.core.system.InternalTimerSnapshot
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.core.system.RecorderSnapshot
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.components.LiveIslandPhoneBezelPreview
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSwitchRow
import com.example.ui.island.DotMatrixLedPulse
import com.example.ui.island.DotMatrixWaveform
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    prefs: IslandPreferences,
    islandState: IslandState,
    permissions: PermissionStatusSnapshot,
    timerSnapshot: InternalTimerSnapshot,
    recorderSnapshot: RecorderSnapshot,
    callbacks: IslandActionCallbacks,
    onToggleMaster: (Boolean) -> Unit,
    onSelectStage: (IslandStage) -> Unit,
    onNavigatePermissions: () -> Unit,
    onStartTimer: (Long, String) -> Unit,
    onStartStopwatch: () -> Unit,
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
    onClearDemos: () -> Unit,
    onRefreshPermissions: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onRefreshPermissions()
        if (granted) onStartRecording()
    }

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
            // Top Nothing Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DOT ISLAND",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = DotoFontFamily,
                                color = NothingWhite,
                                fontSize = 30.sp,
                            ),
                        )
                        Text(
                            text = "NOTHING OS 5.0 • MOTOR ADAPTATIVO",
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingGray),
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
                                text = if (activeReady) "ONLINE" else "STANDBY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (activeReady) NothingEmerald else NothingGrayLight,
                                ),
                            )
                        }
                    }
                }
            }

            // Live System Telemetry Bento Strip
            item {
                val activeEngineShort = when {
                    !prefs.islandEnabled || !permissions.anyOverlayReady -> "Inactivo"
                    permissions.accessibilityGranted &&
                        (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted) ->
                        "Accesib."
                    prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR -> "Bajo barra"
                    else -> "Estándar"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryBentoPill(
                        label = "MOTOR",
                        value = activeEngineShort,
                        highlight = prefs.islandEnabled && permissions.anyOverlayReady,
                        accentColor = NothingEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryBentoPill(
                        label = "BATERÍA",
                        value = "${islandState.batteryLevel}%${if (islandState.isCharging) " ⚡" else ""}",
                        highlight = islandState.isCharging,
                        accentColor = NothingEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryBentoPill(
                        label = "EN COLA",
                        value = "${islandState.activeEvents.size}",
                        highlight = islandState.activeEvents.isNotEmpty(),
                        accentColor = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Master Power Card
            item {
                val engineLabel = when {
                    !permissions.anyOverlayReady -> "Requiere superposición o Accesibilidad para mostrarse sobre otras apps"
                    !prefs.islandEnabled -> "Cápsula desactivada temporalmente"
                    permissions.accessibilityGranted &&
                        (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted) ->
                        "Motor Accesibilidad activo • Sobre barra de estado y cámara"
                    prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR ->
                        "Motor estándar activo • Anclado debajo de la barra de estado"
                    else ->
                        "Superposición estándar activa (activa Accesibilidad para tocar sobre la cámara)"
                }
                NothingCard {
                    NothingSwitchRow(
                        title = "Activar Dot Island",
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
                }
            }

            // Permissions Alert Banner if incomplete
            if (!permissions.corePermissionsReady) {
                item {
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
                                    text = "Permisos esenciales pendientes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "Toca para activar Accesibilidad (sobre barra) y acceso a notificaciones.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                            }
                        }
                    }
                }
            } else if (!permissions.accessibilityGranted && prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                context.startActivity(PermissionsChecker.accessibilitySettingsIntent())
                            },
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
                                    text = "Mejora el tacto sobre la barra de estado",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "Toca para activar Dot Island en Accesibilidad y evitar que la barra superior bloquee gestos o iconos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                            }
                        }
                    }
                }
            }

            // Live Interactive Preview
            item {
                LiveIslandPhoneBezelPreview(
                    state = islandState,
                    prefs = prefs,
                    callbacks = callbacks,
                    onSelectStage = onSelectStage,
                )
            }

            // Active Events List
            item {
                NothingSectionHeader(
                    title = "Eventos activos",
                    trailing = "${islandState.activeEvents.size} en cola",
                )
            }

            item {
                NothingCard {
                    if (islandState.activeEvents.isEmpty()) {
                        Text(
                            text = "Sin eventos en curso. Reproduce música, conecta auriculares, inicia un temporizador o prueba el Laboratorio Demo.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            islandState.activeEvents.forEach { ev ->
                                ActiveEventRow(
                                    event = ev,
                                    isSelected = ev.id == islandState.primaryEvent?.id,
                                    onSelect = { callbacks.onSelectEvent(ev.id) },
                                    onDismiss = { callbacks.onDismissEvent(ev.id) },
                                )
                            }
                        }
                    }
                }
            }

            // Native Tools: Timer / Stopwatch + Audio Recorder
            item {
                NothingSectionHeader(title = "Herramientas nativas")
            }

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
                                com.example.ui.island.DotMatrixCircularRing(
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
                                QuickActionChip("1 min", Modifier.weight(1f)) { onStartTimer(60L, "Timer 1m") }
                                QuickActionChip("5 min", Modifier.weight(1f)) { onStartTimer(300L, "Timer 5m") }
                                QuickActionChip("10 min", Modifier.weight(1f)) { onStartTimer(600L, "Timer 10m") }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QuickActionChip("15 min", Modifier.weight(1f)) { onStartTimer(900L, "Timer 15m") }
                                QuickActionChip("Focus 25m", Modifier.weight(1f)) { onStartTimer(1500L, "Pomodoro 25m") }
                                QuickActionChip("Crono", Modifier.weight(1f)) { onStartStopwatch() }
                            }
                        }
                    } else {
                        val buttonContentTint = if (accent == NothingWhite) NothingObsidian else NothingWhite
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
                            if (!timerSnapshot.isStopwatch) {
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

            // Visual Demo Mode Sandbox (Explicitly Separated from Real System Events)
            item {
                NothingSectionHeader(
                    title = "Modo Demostración Visual",
                    trailing = "SIMULACIÓN LOCAL",
                )
            }

            item {
                NothingCard(borderColor = NothingRed.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Banco de pruebas de eventos",
                                style = MaterialTheme.typography.titleMedium,
                                color = NothingWhite,
                            )
                            Text(
                                text = "Los eventos etiquetados como DEMO son simulaciones visuales para probar animaciones y estados sin llamadas ni alertas reales.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }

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

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onTriggerComboDemo),
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Probar combo: Música + Notificación reciente",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = NothingWhite,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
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

            // Built-in Interactive Usage & Gestures Guide
            item {
                NothingSectionHeader(
                    title = "Guía rápida de uso",
                    trailing = "GESTOS Y ATAJOS",
                )
            }

            item {
                NothingCard {
                    GuideRow("TOQUE", "Expande controles táctiles del evento activo o abre el panel si está en reposo.")
                    GuideRow("MANTENER", "Abre el Panel Completo con selector múltiple, Timer 5m, Focus 25m, Linterna y Grabadora.")
                    GuideRow("DESLIZAR ↔", "Alterna adelante o atrás entre varios eventos simultáneos (ej. Música + Temporizador).")
                    GuideRow("DESLIZAR ↓ / ↑", "Desliza hacia abajo para avanzar de nivel o hacia arriba para contraer la cápsula.")
                    GuideRow("TOQUE FUERA", "Toca fuera de la isla expandida para contraerla automáticamente sin bloquear la pantalla.")
                    GuideRow("BARRA MEDIA", "Toca o arrastra sobre la barra de puntos dot-matrix en Música para saltar de minuto.")
                    GuideRow("SILENCIAR APP", "Pulsa el icono de campana tachada en cualquier aviso expandido para silenciar esa app.")
                    GuideRow("TILE RÁPIDO", "Añade el mosaico Dot Island en Ajustes Rápidos de Android para activar/pausar en 1 toque.")
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "DOT ISLAND v0.1 • ALEJANDRO ARBÓS GÓMEZ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingGray,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideRow(gesture: String, detail: String) {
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

@Composable
private fun ActiveEventRow(
    event: IslandEvent,
    isSelected: Boolean,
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
                    if (event.isDemo) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingRed, fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Text(
                    text = describeEvent(event),
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Descartar", tint = NothingGrayLight)
            }
        }
    }
}

@Composable
private fun QuickActionChip(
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

private fun describeEvent(event: IslandEvent): String = when (event) {
    is IslandEvent.CallEvent -> "${event.callerName} • ${event.subtitle}"
    is IslandEvent.NavigationEvent -> "${event.distanceText} • ${event.instruction}"
    is IslandEvent.MediaEvent -> "${event.title} — ${event.artist}"
    is IslandEvent.NotificationEvent -> "${event.sender}: ${event.message}"
    is IslandEvent.TimerEvent -> "${event.label} (${InternalTimerEngine.formatDuration(event.currentMs)})"
    is IslandEvent.RecordingEvent -> "${event.label} (${InternalTimerEngine.formatDuration(event.elapsedMs)})"
    is IslandEvent.BluetoothEvent -> "${event.deviceName} (${if (event.isConnected) "Conectado" else "Desconectado"})"
    is IslandEvent.BatteryEvent -> "Batería ${event.levelPercent}%"
    is IslandEvent.SystemExtraEvent -> event.title
}

@Composable
private fun TelemetryBentoPill(
    label: String,
    value: String,
    highlight: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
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
                    color = NothingGray,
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
