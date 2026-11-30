package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.OverlayHostStatus
import com.example.core.system.InternalTimerEngine
import com.example.core.system.NetworkSpeedMonitor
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
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current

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
                            text = "NOTHING OS 5.0 • MOTOR ADAPTATIVO v1.0",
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
                    if (prefs.enableNetworkSpeedMonitor && prefs.islandEnabled) {
                        TelemetryBentoPill(
                            label = "RED ↓",
                            value = NetworkSpeedMonitor.formatSpeed(islandState.networkSpeed.rxBytesPerSec),
                            highlight = islandState.networkSpeed.rxBytesPerSec > 0L,
                            accentColor = accent,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        TelemetryBentoPill(
                            label = "EN COLA",
                            value = "${islandState.activeEvents.size}",
                            highlight = islandState.activeEvents.isNotEmpty(),
                            accentColor = accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Master Power Card
            item {
                val engineLabel = when {
                    !permissions.anyOverlayReady -> "Requiere superposición o Accesibilidad para mostrarse sobre otras apps"
                    !prefs.islandEnabled -> "Cápsula desactivada temporalmente"
                    overlayHostStatus == OverlayHostStatus.ATTACH_ERROR ->
                        "Error al adjuntar ventana flotante: ${overlayHostError ?: "desconocido"}"
                    overlayHostStatus == OverlayHostStatus.WAITING_ACCESSIBILITY_BIND ->
                        "Accesibilidad activada pero Android aún no enlaza el servicio (toca en Ajustes o concede Superposición estándar)"
                    prefs.hideWhenIdle && islandState.activeEvents.isEmpty() ->
                        "Activo • Dormir en reposo total (sin consumo hasta el próximo evento)"
                    overlayHostStatus == OverlayHostStatus.ACTIVE_ACCESSIBILITY ||
                        (permissions.accessibilityGranted &&
                            (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted)) ->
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

            // Conditional Permissions Alert Banner (hidden automatically once configured)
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
                                    text = "Toca para configurar. Si Android bloquea alguno: Info de la app → ⋮ → Permitir ajustes restringidos.",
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
                                    text = "Mejora la respuesta táctil sobre la cámara",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "Activa Dot Island en Accesibilidad para tocar directamente sobre la barra de estado.",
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
            }

            // Live Interactive Preview
            item {
                LiveIslandPhoneBezelPreview(
                    state = islandState,
                    prefs = prefs,
                    callbacks = callbacks,
                    onSelectStage = onSelectStage,
                    previewStage = previewStage,
                )
            }

            // Quick Cockpit Navigation Shortcuts (Calibrator & Lab)
            item {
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
                                Text("Calibrador", style = MaterialTheme.typography.titleSmall, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Alinear cámara", style = MaterialTheme.typography.labelSmall, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                Text("Lab & Tools", style = MaterialTheme.typography.titleSmall, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Demos, Timer, Rec", style = MaterialTheme.typography.labelSmall, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Active Events Queue
            item {
                NothingSectionHeader(
                    title = "Eventos activos",
                    trailing = "${islandState.activeEvents.size} en cola",
                )
            }

            item {
                NothingCard {
                    if (islandState.activeEvents.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sin eventos en curso. Cuando reproduzcas música, recibas avisos o inicies una descarga aparecerán aquí.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            )
                            Text(
                                text = "Abrir banco de pruebas Demo y herramientas →",
                                style = MaterialTheme.typography.labelMedium.copy(color = accent, fontWeight = FontWeight.SemiBold),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onNavigateLab)
                                    .padding(vertical = 2.dp),
                            )
                        }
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

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "DOT ISLAND v1.0 • ALEJANDRO ARBÓS GÓMEZ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = NothingGrayLight,
                        ),
                    )
                }
            }
        }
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
                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "ACTIVO",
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
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall.copy(color = NothingRed, fontWeight = FontWeight.Bold),
                        )
                    }
                }
                val descriptionText = describeEvent(event)
                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Descartar ${describeEvent(event)}", tint = NothingGrayLight)
            }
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
