package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IslandLongPressAction
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.IslandTapAction
import com.example.data.prefs.MultiEventMode
import com.example.data.prefs.NotificationSuppressionMode
import com.example.data.prefs.OverlayRenderMode
import com.example.domain.model.IslandEventCategory
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingOptionChips
import com.example.ui.components.NothingSectionHeader
import com.example.ui.components.NothingSliderRow
import com.example.ui.components.NothingSwitchRow
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlin.math.roundToInt

@Composable
fun BehaviorScreen(
    prefs: IslandPreferences,
    blockedCount: Int,
    onAutoExpandChange: (Boolean) -> Unit,
    onNotificationDurationChange: (Int) -> Unit,
    onAutoCollapseChange: (Int) -> Unit,
    onTapActionChange: (IslandTapAction) -> Unit,
    onLongPressActionChange: (IslandLongPressAction) -> Unit,
    onMultiEventModeChange: (MultiEventMode) -> Unit,
    onNotificationSuppressionModeChange: (NotificationSuppressionMode) -> Unit,
    onOverlayRenderModeChange: (OverlayRenderMode) -> Unit,
    onHideLandscapeChange: (Boolean) -> Unit,
    onHideWhenIdleChange: (Boolean) -> Unit,
    onPrivacyMaskChange: (Boolean) -> Unit,
    onSystemModeAlertsChange: (Boolean) -> Unit,
    onMovePriorityUp: (IslandEventCategory) -> Unit,
    onMovePriorityDown: (IslandEventCategory) -> Unit,
    onOpenAppsFilter: () -> Unit,
    contentPadding: PaddingValues,
) {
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
                        text = "Interacción, privacidad, prioridades y filtro por aplicación",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            // Apps Filter Entry Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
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
                            Text("Aplicaciones permitidas", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = if (blockedCount == 0) {
                                    "Todas las aplicaciones activas en la isla"
                                } else {
                                    "$blockedCount aplicaciones silenciadas en la isla"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = NothingGrayLight)
                    }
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
                        title = "Ocultar isla en reposo",
                        subtitle = "Oculta la píldora cuando no hay eventos activos y reaparece automáticamente al recibir actividad",
                        checked = prefs.hideWhenIdle,
                        onCheckedChange = onHideWhenIdleChange,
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
                            color = if (selected) NothingSurfaceElevated else com.example.ui.theme.NothingCharcoal,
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
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(if (selected) accent else NothingBorder),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Con pantalla bloqueada o apagada los avisos se mantienen en el sistema; cuando estás usando el móvil, los avisos interceptados quedan accesibles dentro de la pestaña AVISOS del panel completo.",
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
                            color = if (selected) NothingSurfaceElevated else com.example.ui.theme.NothingCharcoal,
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
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(if (selected) accent else NothingBorder),
                                )
                            }
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = "Orden de respaldo y llamadas", trailing = "ARRIBA = MAYOR") }

            item {
                NothingCard {
                    Text(
                        text = "Las llamadas activas mantienen la prioridad superior. El resto de eventos nuevos (mensajes, carga, temporizador o música) aparecen al llegar según lo más reciente, y este orden define a cuál vuelve la isla cuando termina un aviso temporal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prefs.priorityOrder.forEachIndexed { index, category ->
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
                                            color = if (index < 3) accent else NothingGray,
                                        ),
                                    )
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite),
                                    )
                                    if (category == IslandEventCategory.CALL) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = com.example.ui.theme.NothingEmerald.copy(alpha = 0.16f),
                                            border = BorderStroke(0.8.dp, com.example.ui.theme.NothingEmerald.copy(alpha = 0.6f)),
                                        ) {
                                            Text(
                                                text = "PROTEGIDA",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = com.example.ui.theme.NothingEmerald,
                                                ),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = { onMovePriorityUp(category) },
                                        enabled = index > 0,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Subir prioridad",
                                            tint = if (index > 0) NothingWhite else NothingGray.copy(alpha = 0.3f),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMovePriorityDown(category) },
                                        enabled = index < prefs.priorityOrder.lastIndex,
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "Bajar prioridad",
                                            tint = if (index < prefs.priorityOrder.lastIndex) NothingWhite else NothingGray.copy(alpha = 0.3f),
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
}
