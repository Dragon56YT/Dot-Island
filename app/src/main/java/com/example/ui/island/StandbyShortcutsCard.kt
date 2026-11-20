package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.NetworkSpeedMonitor
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.domain.model.IslandState
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tarjeta Standby del Panel Completo v0.2 con reloj dot-matrix, batería,
 * telemetría de velocidad de red en vivo y accesos rápidos fijados por el usuario.
 */
@Composable
fun StandbyTelemetryCard(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    onExecuteShortcut: (String) -> Unit,
    onShowHistory: (() -> Unit)? = null,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.isScreenInteractive) {
        if (!state.isScreenInteractive) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("es-ES")) }
    val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
    val dateText = remember(nowMillis) { dateFormatter.format(Date(nowMillis)).uppercase() }

    val shortcuts = remember(prefs.standbyShortcuts) {
        prefs.standbyShortcuts.ifEmpty { StandbyShortcutCatalog.DEFAULT_SHORTCUTS }.take(4)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                        fontSize = 36.sp,
                    ),
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accentColor,
                    ),
                )
                if (prefs.enableNetworkSpeedMonitor) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = if (state.networkSpeed.isConnected) NothingEmerald else NothingGrayLight,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${state.networkSpeed.networkTypeLabel} • ↓ ${NetworkSpeedMonitor.formatSpeed(state.networkSpeed.rxBytesPerSec)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NothingGrayLight,
                            ),
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = if (state.isCharging) "Cargando batería" else "Nothing OS • En espera",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            Box(contentAlignment = Alignment.Center) {
                DotMatrixCircularRing(
                    progress = state.batteryLevel / 100f,
                    accentColor = if (state.isCharging) NothingEmerald else accentColor,
                    modifier = Modifier.size(58.dp),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.isCharging) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Cargando",
                            tint = NothingEmerald,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                    Text(
                        text = "${state.batteryLevel}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                }
            }
        }

        // Pinned Standby Shortcuts Row
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ATAJOS FIJADOS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = NothingGrayLight,
                    ),
                )
                if (onShowHistory != null) {
                    Text(
                        text = "${state.recentNotifications.size} avisos →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            color = accentColor,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onShowHistory)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                shortcuts.forEach { shortcutId ->
                    val isFlashActive = shortcutId == StandbyShortcutCatalog.TOOL_FLASHLIGHT && state.isTorchOn
                    val bgColor = if (isFlashActive) accentColor else NothingSurfaceElevated
                    val contentColor = if (isFlashActive && accentColor == NothingWhite) NothingObsidian else NothingWhite
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onExecuteShortcut(shortcutId) }
                            .testTag("standby_shortcut_$shortcutId"),
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(0.8.dp, if (isFlashActive) accentColor else NothingBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = shortcutIcon(shortcutId),
                                contentDescription = StandbyShortcutCatalog.labelFor(shortcutId),
                                tint = if (isFlashActive) contentColor else accentColor,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = StandbyShortcutCatalog.labelFor(shortcutId),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    color = contentColor,
                                    fontWeight = FontWeight.Medium,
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

private fun shortcutIcon(id: String): ImageVector = when (id) {
    StandbyShortcutCatalog.TOOL_CAMERA -> Icons.Rounded.CameraAlt
    StandbyShortcutCatalog.TOOL_TIMER -> Icons.Rounded.Timer
    StandbyShortcutCatalog.TOOL_RECORDER -> Icons.Rounded.Mic
    StandbyShortcutCatalog.TOOL_FLASHLIGHT -> Icons.Rounded.FlashlightOn
    StandbyShortcutCatalog.TOOL_SETTINGS -> Icons.Rounded.Settings
    else -> Icons.Rounded.Apps
}
