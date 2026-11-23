package com.example.ui.island

import android.media.AudioManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.ui.platform.LocalContext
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
 * Tarjeta Standby del Panel Completo con reloj dot-matrix, batería,
 * telemetría de velocidad de red en vivo y accesos rápidos fijados por el usuario.
 */
@Composable
fun StandbyTelemetryCard(
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    onExecuteShortcut: (String) -> Unit,
    onShowHistory: (() -> Unit)? = null,
    onSelectRingerProfile: (Int) -> Unit = {},
    onToggleDnd: () -> Unit = {},
) {
    val context = LocalContext.current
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
    val resolvedLabels = remember(shortcuts) {
        resolveShortcutAppLabels(context, shortcuts)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minHeight = maxHeight.coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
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
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = if (state.isCharging) "Cargando batería" else "Nothing OS • En espera",
                            style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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

            Spacer(modifier = Modifier.height(6.dp))

            StandbyAudioProfileBar(
                state = state,
                accentColor = accentColor,
                onSelectRingerProfile = onSelectRingerProfile,
                onToggleDnd = onToggleDnd,
            )

            Spacer(modifier = Modifier.height(6.dp))

            StandbyPinnedShortcutsRow(
                shortcuts = shortcuts,
                resolvedLabels = resolvedLabels,
                state = state,
                accentColor = accentColor,
                onExecuteShortcut = onExecuteShortcut,
                historyCount = if (onShowHistory != null) state.recentNotifications.size else null,
                onShowHistory = onShowHistory,
            )
        }
    }
}

@Composable
internal fun StandbyAudioProfileBar(
    state: IslandState,
    accentColor: Color,
    onSelectRingerProfile: (Int) -> Unit,
    onToggleDnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("standby_audio_profile_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AudioProfileChip(
            label = "Sonido",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            selected = !state.isDndActive && state.audioRingerMode == AudioManager.RINGER_MODE_NORMAL,
            accentColor = accentColor,
            modifier = Modifier
                .weight(1f)
                .testTag("standby_profile_normal"),
            onClick = { onSelectRingerProfile(AudioManager.RINGER_MODE_NORMAL) },
        )
        AudioProfileChip(
            label = "Vibr",
            icon = Icons.Rounded.Vibration,
            selected = !state.isDndActive && state.audioRingerMode == AudioManager.RINGER_MODE_VIBRATE,
            accentColor = accentColor,
            modifier = Modifier
                .weight(1f)
                .testTag("standby_profile_vibrate"),
            onClick = { onSelectRingerProfile(AudioManager.RINGER_MODE_VIBRATE) },
        )
        AudioProfileChip(
            label = "Sil",
            icon = Icons.AutoMirrored.Rounded.VolumeOff,
            selected = !state.isDndActive && state.audioRingerMode == AudioManager.RINGER_MODE_SILENT,
            accentColor = accentColor,
            modifier = Modifier
                .weight(1f)
                .testTag("standby_profile_silent"),
            onClick = { onSelectRingerProfile(AudioManager.RINGER_MODE_SILENT) },
        )
        AudioProfileChip(
            label = "DND",
            icon = Icons.Rounded.DoNotDisturbOn,
            selected = state.isDndActive,
            accentColor = accentColor,
            modifier = Modifier
                .weight(1f)
                .testTag("standby_profile_dnd"),
            onClick = onToggleDnd,
        )
    }
}

@Composable
internal fun StandbyPinnedShortcutsRow(
    shortcuts: List<String>,
    resolvedLabels: Map<String, String>,
    state: IslandState,
    accentColor: Color,
    onExecuteShortcut: (String) -> Unit,
    historyCount: Int? = null,
    onShowHistory: (() -> Unit)? = null,
) {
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
            if (onShowHistory != null && historyCount != null) {
                Text(
                    text = "$historyCount avisos →",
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
                val label = StandbyShortcutCatalog.labelFor(shortcutId, resolvedLabels)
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
                            contentDescription = label,
                            tint = if (isFlashActive) contentColor else accentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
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

@Composable
private fun AudioProfileChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) accentColor.copy(alpha = 0.22f) else NothingSurfaceElevated
    val contentColor = if (selected) accentColor else NothingGrayLight
    Surface(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.8.dp, if (selected) accentColor else NothingBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.size(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    color = if (selected) NothingWhite else NothingGrayLight,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun resolveShortcutAppLabels(
    context: android.content.Context,
    shortcuts: List<String>,
): Map<String, String> {
    val pm = context.packageManager
    val map = mutableMapOf<String, String>()
    shortcuts.forEach { id ->
        if (id.startsWith("app:")) {
            val pkg = id.removePrefix("app:")
            if (pkg.isNotBlank()) {
                val resolved = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString().trim()
                }.getOrNull()
                if (!resolved.isNullOrBlank()) {
                    map[pkg] = resolved
                }
            }
        }
    }
    return map
}

internal fun shortcutIcon(id: String): ImageVector = when (id) {
    StandbyShortcutCatalog.TOOL_CAMERA -> Icons.Rounded.CameraAlt
    StandbyShortcutCatalog.TOOL_TIMER -> Icons.Rounded.Timer
    StandbyShortcutCatalog.TOOL_RECORDER -> Icons.Rounded.Mic
    StandbyShortcutCatalog.TOOL_FLASHLIGHT -> Icons.Rounded.FlashlightOn
    StandbyShortcutCatalog.TOOL_SETTINGS -> Icons.Rounded.Settings
    else -> Icons.Rounded.Apps
}
