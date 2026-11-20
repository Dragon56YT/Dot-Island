package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.EdgeSwipeControlMode
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.OverlayRenderMode
import com.example.data.prefs.QueueBehaviorMode
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandEventCategory
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingOptionChips
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BehaviorScreen(
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
    isGlyphHardwareAvailable: Boolean,
    customRulesCount: Int,
    onAutoExpandChange: (Boolean) -> Unit,
    onNotificationDurationChange: (Int) -> Unit,
    onAutoCollapseChange: (Int) -> Unit,
    onTapActionChange: (IslandTapAction) -> Unit,
    onLongPressActionChange: (IslandLongPressAction) -> Unit,
    onMultiEventModeChange: (MultiEventMode) -> Unit,
    onQueueBehaviorModeChange: (QueueBehaviorMode) -> Unit,
    onNotificationSuppressionModeChange: (NotificationSuppressionMode) -> Unit,
    onOverlayRenderModeChange: (OverlayRenderMode) -> Unit,
    onHideLandscapeChange: (Boolean) -> Unit,
    onHideWhenIdleChange: (Boolean) -> Unit,
    onPrivacyMaskChange: (Boolean) -> Unit,
    onPrivacyMaskLockscreenChange: (Boolean) -> Unit,
    onHideOnLockscreenChange: (Boolean) -> Unit,
    onSystemModeAlertsChange: (Boolean) -> Unit,
    onEnableQuickRepliesChange: (Boolean) -> Unit,
    onUpdateQuickReplyPresets: (List<String>) -> Unit,
    onEdgeSwipeControlChange: (EdgeSwipeControlMode) -> Unit,
    onToggleStandbyShortcut: (String) -> Unit,
    onEnableGlyphSyncChange: (Boolean) -> Unit,
    onTestGlyphPulse: () -> Unit,
    onEnableNetworkSpeedMonitorChange: (Boolean) -> Unit,
    onMovePriorityUp: (IslandEventCategory) -> Unit,
    onMovePriorityDown: (IslandEventCategory) -> Unit,
    onOpenAppsFilter: () -> Unit,
    contentPadding: PaddingValues,
) {
    val accent = LocalIslandAccent.current
    val context = LocalContext.current
    var showPresetsEditor by remember { mutableStateOf(false) }

    if (showPresetsEditor) {
        QuickReplyPresetsEditorDialog(
            initialPresets = prefs.quickReplyPresets,
            onDismiss = { showPresetsEditor = false },
            onSave = { updated ->
                onUpdateQuickReplyPresets(updated)
                showPresetsEditor = false
            },
        )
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
            item {
                Column {
                    Text(
                        text = "COMPORTAMIENTO",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "Cola inteligente, respuestas rápidas, bordes, Standby y reglas por app",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            // Reglas por aplicación (4 estados)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_apps_filter_card")
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenAppsFilter),
                    shape = RoundedCornerShape(24.dp),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(1.dp, NothingBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reglas por aplicación", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = if (customRulesCount == 0) {
                                    "Todas las reglas en modo global"
                                } else {
                                    "$customRulesCount apps con regla personalizada"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight)
                    }
                }
            }

            // Cola y prioridades
            item { NothingSectionHeader(title = "Cola y prioridades", trailing = "LLAMADAS PROTEGIDAS") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QueueBehaviorMode.entries.forEach { mode ->
                        val selected = prefs.queueBehaviorMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("queue_mode_${mode.name.lowercase()}")
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onQueueBehaviorModeChange(mode) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                        )
                                        if (mode == QueueBehaviorMode.LATEST_FIRST) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = accent.copy(alpha = 0.16f),
                                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
                                            ) {
                                                Text(
                                                    text = "RECOMENDADO",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = accent),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )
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

                    NothingCard {
                        val displayOrder = remember(prefs.priorityOrder) {
                            listOf(IslandEventCategory.CALL) +
                                prefs.priorityOrder.filter { it != IslandEventCategory.CALL }
                        }
                        Text(
                            text = if (prefs.queueBehaviorMode == QueueBehaviorMode.CUSTOM_FALLBACK) {
                                "Orden estricto activo: las llamadas permanecen ancladas arriba y el resto sigue este orden."
                            } else {
                                "Las llamadas siempre quedan protegidas arriba. Cuando termina un evento temporal, la isla vuelve siguiendo este orden de respaldo."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = NothingGrayLight,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            displayOrder.forEachIndexed { index, category ->
                                val isCall = category == IslandEventCategory.CALL
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NothingSurfaceElevated)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "0${index + 1}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = DotoFontFamily,
                                                color = if (isCall) NothingEmerald else if (index < 3) accent else NothingGray,
                                            ),
                                        )
                                        Text(
                                            text = category.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                                        )
                                        if (isCall) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = NothingEmerald.copy(alpha = 0.16f),
                                                border = BorderStroke(0.8.dp, NothingEmerald.copy(alpha = 0.6f)),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = null,
                                                        tint = NothingEmerald,
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                    Text(
                                                        text = "SIEMPRE PROTEGIDA",
                                                        style = MaterialTheme.typography.labelSmall.copy(color = NothingEmerald),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { onMovePriorityUp(category) },
                                            enabled = !isCall && index > 1,
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                contentDescription = "Subir prioridad",
                                                tint = if (!isCall && index > 1) NothingWhite else NothingGray.copy(alpha = 0.28f),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMovePriorityDown(category) },
                                            enabled = !isCall && index < displayOrder.lastIndex,
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowDownward,
                                                contentDescription = "Bajar prioridad",
                                                tint = if (!isCall && index < displayOrder.lastIndex) NothingWhite else NothingGray.copy(alpha = 0.28f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Respuestas rápidas
            item { NothingSectionHeader(title = "Respuestas rápidas", trailing = "1 TOQUE + TECLADO") }

            item {
                NothingCard {
                    NothingSwitchRow(
                        title = "Respuestas rápidas en mensajes",
                        subtitle = "Muestra chips de 1 toque y campo de texto inline en WhatsApp/Telegram cuando el móvil está desbloqueado",
                        checked = prefs.enableQuickReplies,
                        onCheckedChange = onEnableQuickRepliesChange,
                        testTag = "switch_quick_replies",
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        prefs.quickReplyPresets.forEach { chip ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showPresetsEditor = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_edit_quick_replies"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = " Personalizar chips de respuesta",
                            color = NothingWhite,
                        )
                    }
                }
            }

            // Bordes: Volumen y Brillo
            item { NothingSectionHeader(title = "Bordes: Volumen y Brillo", trailing = "GESTO LATERAL") }

            item {
                NothingCard {
                    Text(
                        text = "Deslizar en bordes exteriores de la cápsula",
                        style = MaterialTheme.typography.titleMedium,
                        color = NothingWhite,
                    )
                    NothingOptionChips(
                        options = EdgeSwipeControlMode.entries,
                        selected = prefs.edgeSwipeControl,
                        labelOf = { it.label },
                        onSelect = onEdgeSwipeControlChange,
                    )
                    Text(
                        text = prefs.edgeSwipeControl.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    if (prefs.edgeSwipeControl == EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT && !permissions.writeSettingsGranted) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Falta permiso de brillo del sistema (WRITE_SETTINGS)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NothingWhite,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { context.startActivity(PermissionsChecker.writeSettingsIntent(context)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                                ) {
                                    Text("Conceder permiso de brillo", color = NothingWhite)
                                }
                            }
                        }
                    }
                }
            }

            // Atajos fijados en Standby
            item { NothingSectionHeader(title = "Atajos fijados en Standby", trailing = "${prefs.standbyShortcuts.size}/4") }

            item {
                NothingCard {
                    Text(
                        text = "Selecciona hasta 4 accesos directos que aparecerán al expandir la isla sin eventos activos:",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    val availableTools = listOf(
                        StandbyShortcutCatalog.TOOL_CAMERA,
                        StandbyShortcutCatalog.TOOL_TIMER,
                        StandbyShortcutCatalog.TOOL_RECORDER,
                        StandbyShortcutCatalog.TOOL_FLASHLIGHT,
                        StandbyShortcutCatalog.TOOL_SETTINGS,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableTools.forEach { shortcutId ->
                            val selected = shortcutId in prefs.standbyShortcuts
                            Surface(
                                modifier = Modifier
                                    .testTag("shortcut_chip_${shortcutId.removePrefix("tool:")}")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleStandbyShortcut(shortcutId) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) accent else NothingSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                            ) {
                                Text(
                                    text = StandbyShortcutCatalog.labelFor(shortcutId),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Glyph Interface & Red en vivo
            item { NothingSectionHeader(title = "Glyph Interface & Red en vivo", trailing = "NOTHING (3a)") }

            item {
                NothingCard {
                    NothingSwitchRow(
                        title = "Sincronización con Glyph Interface",
                        subtitle = if (isGlyphHardwareAvailable) {
                            "Hardware Nothing Ketchum detectado: sincroniza pulsos LED traseros, háptica y halo visual"
                        } else {
                            "Sincroniza patrón háptico y halo luminoso en cápsula (listo para Ketchum SDK en Phone 3a)"
                        },
                        checked = prefs.enableGlyphSync,
                        onCheckedChange = onEnableGlyphSyncChange,
                        testTag = "switch_glyph_sync",
                    )
                    OutlinedButton(
                        onClick = onTestGlyphPulse,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_test_glyph_pulse"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flare,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(" Probar pulso Glyph", color = NothingWhite)
                    }
                    NothingSwitchRow(
                        title = "Monitor de descarga y red en vivo",
                        subtitle = "Muestra velocidad en Standby y activa cápsula automática ante descargas sostenidas (>= 350 KB/s)",
                        checked = prefs.enableNetworkSpeedMonitor,
                        onCheckedChange = onEnableNetworkSpeedMonitorChange,
                        testTag = "switch_network_monitor",
                    )
                }
            }

            item { NothingSectionHeader(title = "Expansión, privacidad y tiempos") }

            item {
                NothingCard {
                    NothingSwitchRow(
                        title = "Expansión automática",
                        subtitle = "Muestra una vista rápida cuando entra un evento relevante",
                        checked = prefs.autoExpandOnEvent,
                        onCheckedChange = onAutoExpandChange,
                    )
                    NothingSwitchRow(
                        title = "Modo privacidad en avisos",
                        subtitle = "Oculta el cuerpo de los mensajes y muestra solo aplicación y remitente",
                        checked = prefs.privacyMaskNotifications,
                        onCheckedChange = onPrivacyMaskChange,
                    )
                    NothingSwitchRow(
                        title = "Privacidad estricta en pantalla de bloqueo",
                        subtitle = "Bloquea expansión, remitente, contenido, respuestas e historial AVISOS mientras el móvil está bloqueado",
                        checked = prefs.privacyMaskOnLockscreen,
                        onCheckedChange = onPrivacyMaskLockscreenChange,
                        testTag = "switch_privacy_lockscreen",
                    )
                    NothingSwitchRow(
                        title = "Ocultar isla en pantalla de bloqueo",
                        subtitle = "Retira por completo la cápsula flotante hasta que desbloquees el teléfono",
                        checked = prefs.hideOnLockscreen,
                        onCheckedChange = onHideOnLockscreenChange,
                        testTag = "switch_hide_lockscreen",
                    )
                    NothingSwitchRow(
                        title = "Alertas de timbre y No Molestar",
                        subtitle = "Muestra cambios entre Silencio, Vibración, Timbre y DND en la isla",
                        checked = prefs.showSystemModeAlerts,
                        onCheckedChange = onSystemModeAlertsChange,
                    )
                    NothingSliderRow(
                        label = "Duración de notificaciones",
                        valueText = "${prefs.notificationDurationSec} s",
                        value = prefs.notificationDurationSec.toFloat(),
                        valueRange = 3f..15f,
                        steps = 11,
                        onValueChange = { onNotificationDurationChange(it.roundToInt()) },
                    )
                    NothingSliderRow(
                        label = "Tiempo de contracción",
                        valueText = "${prefs.autoCollapseSec} s",
                        value = prefs.autoCollapseSec.toFloat(),
                        valueRange = 3f..20f,
                        steps = 16,
                        onValueChange = { onAutoCollapseChange(it.roundToInt()) },
                    )
                    NothingSwitchRow(
                        title = "Ocultar en horizontal / juego",
                        subtitle = "Retira la cápsula automáticamente al girar a modo apaisado",
                        checked = prefs.hideInLandscapeFullscreen,
                        onCheckedChange = onHideLandscapeChange,
                    )
                    NothingSwitchRow(
                        title = "Dormir en reposo total",
                        subtitle = "Libera por completo la ventana superpuesta cuando no hay eventos y despierta al instante ante nueva actividad",
                        checked = prefs.hideWhenIdle,
                        onCheckedChange = onHideWhenIdleChange,
                        testTag = "switch_hide_when_idle",
                    )
                }
            }

            item { NothingSectionHeader(title = "Gestos e interacciones") }

            item {
                NothingCard {
                    Text("Al tocar la isla compacta", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    NothingOptionChips(
                        options = IslandTapAction.entries,
                        selected = prefs.tapAction,
                        labelOf = { it.label },
                        onSelect = onTapActionChange,
                    )

                    Text("Al mantener pulsado", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    NothingOptionChips(
                        options = IslandLongPressAction.entries,
                        selected = prefs.longPressAction,
                        labelOf = { it.label },
                        onSelect = onLongPressActionChange,
                    )

                    Text("Eventos simultáneos", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    NothingOptionChips(
                        options = MultiEventMode.entries,
                        selected = prefs.multiEventMode,
                        labelOf = { it.label },
                        onSelect = onMultiEventModeChange,
                    )
                    Text(
                        text = prefs.multiEventMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                }
            }

            item { NothingSectionHeader(title = "Notificaciones: Solo Isla", trailing = "SIN DOBLE BANNER") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NotificationSuppressionMode.entries.forEach { mode ->
                        val selected = prefs.notificationSuppressionMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("suppression_mode_${mode.name.lowercase()}")
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onNotificationSuppressionModeChange(mode) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                        )
                                        if (mode == NotificationSuppressionMode.HEADS_UP_ONLY) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = accent.copy(alpha = 0.16f),
                                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
                                            ) {
                                                Text(
                                                    text = "RECOMENDADO",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = accent),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )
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
                    Text(
                        text = "Las reglas personalizadas por aplicación permiten anular este modo global de forma individual para cualquier app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            item { NothingSectionHeader(title = "Capa sobre barra de estado", trailing = "ANDROID 14–17") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OverlayRenderMode.entries.forEach { mode ->
                        val selected = prefs.overlayRenderMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOverlayRenderModeChange(mode) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) NothingSurfaceElevated else NothingCharcoal,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                        )
                                        if (mode == OverlayRenderMode.AUTO_HYBRID) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = accent.copy(alpha = 0.16f),
                                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
                                            ) {
                                                Text(
                                                    text = "RECOMENDADO",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = accent),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NothingGrayLight,
                                    )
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
        }
    }
}

@Composable
private fun QuickReplyPresetsEditorDialog(
    initialPresets: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val accent = LocalIslandAccent.current
    var chip1 by remember { mutableStateOf(initialPresets.getOrElse(0) { StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES[0] }) }
    var chip2 by remember { mutableStateOf(initialPresets.getOrElse(1) { StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES[1] }) }
    var chip3 by remember { mutableStateOf(initialPresets.getOrElse(2) { StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES[2] }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NothingCharcoal,
        titleContentColor = NothingWhite,
        textContentColor = NothingGrayLight,
        title = {
            Text(
                text = "RESPUESTAS RÁPIDAS",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DotoFontFamily,
                    color = NothingWhite,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Edita hasta 3 respuestas instantáneas de un toque:",
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
                listOf(
                    "Chip 1" to Pair(chip1, { v: String -> chip1 = v }),
                    "Chip 2" to Pair(chip2, { v: String -> chip2 = v }),
                    "Chip 3" to Pair(chip3, { v: String -> chip3 = v }),
                ).forEach { (label, pair) ->
                    OutlinedTextField(
                        value = pair.first,
                        onValueChange = { if (it.length <= 28) pair.second(it) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NothingWhite,
                            unfocusedTextColor = NothingWhite,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = NothingBorder,
                            focusedLabelColor = accent,
                            unfocusedLabelColor = NothingGrayLight,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(listOf(chip1, chip2, chip3)) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                ),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = NothingGrayLight)
            }
        },
    )
}
