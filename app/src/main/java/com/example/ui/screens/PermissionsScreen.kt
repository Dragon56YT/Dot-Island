package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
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
import kotlinx.coroutines.delay

@Composable
fun PermissionsScreen(
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
    onRefreshPermissions: () -> Unit,
    onRestartOverlay: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current
    var restartConfirmed by remember { mutableStateOf(false) }
    var showRestrictedSteps by remember(permissions.corePermissionsReady) {
        mutableStateOf(!permissions.corePermissionsReady)
    }

    LaunchedEffect(restartConfirmed) {
        if (restartConfirmed) {
            delay(2500L)
            restartConfirmed = false
        }
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    val btLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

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
                        text = "PERMISOS Y SISTEMA",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "Verificación real en vivo desde el sistema Android",
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            item {
                val readyCount = listOf(
                    permissions.accessibilityGranted,
                    permissions.overlayGranted,
                    permissions.notificationListenerGranted,
                ).count { it }
                val score = if (permissions.corePermissionsReady) {
                    (0.75f + (readyCount * 0.083f)).coerceIn(0f, 1f)
                } else {
                    (readyCount / 3f).coerceIn(0.08f, 1f)
                }
                NothingCard(
                    borderColor = if (permissions.corePermissionsReady) NothingEmerald.copy(alpha = 0.5f) else accent.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            com.example.ui.island.DotMatrixCircularRing(
                                progress = score,
                                accentColor = if (permissions.corePermissionsReady) NothingEmerald else accent,
                                modifier = Modifier.size(58.dp),
                            )
                            Text(
                                text = "$readyCount/3",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                ),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (permissions.corePermissionsReady) "Sistema listo para operar" else "Configuración incompleta",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (permissions.corePermissionsReady) NothingEmerald else NothingWhite,
                            )
                            Text(
                                text = if (permissions.accessibilityGranted) {
                                    "Capa superior (Accesibilidad) activa sobre barra de estado"
                                } else if (permissions.overlayGranted) {
                                    "Superposición estándar lista (activa Accesibilidad para tocar sobre la cámara)"
                                } else {
                                    "Activa Accesibilidad y acceso a notificaciones para usar la isla"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = "Permisos esenciales") }

            item {
                NothingCard(
                    containerColor = NothingSurfaceElevated,
                    borderColor = accent.copy(alpha = if (showRestrictedSteps) 0.65f else 0.35f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showRestrictedSteps = !showRestrictedSteps }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permisos restringidos (Android 13–17)",
                                style = MaterialTheme.typography.titleMedium,
                                color = NothingWhite,
                            )
                            Text(
                                text = if (permissions.corePermissionsReady) {
                                    "Permisos esenciales activos • Toca para ver guía APK"
                                } else {
                                    "Necesario tras instalar mediante APK"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                        Icon(
                            imageVector = if (showRestrictedSteps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showRestrictedSteps) "Contraer guía" else "Expandir guía",
                            tint = NothingGrayLight,
                        )
                    }
                    AnimatedVisibility(visible = showRestrictedSteps) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Si Android muestra «Ajuste restringido» al activar Accesibilidad o Notificaciones, sigue estos pasos:",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "1. Ve al menú de aplicaciones y mantén pulsado el icono de Dot Island.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "2. Pulsa el botón de información (ⓘ Info de la app) o usa el botón inferior.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "3. Toca los tres puntos (⋮) en la esquina superior derecha.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingWhite,
                                )
                                Text(
                                    text = "4. Elige «Permitir ajustes restringidos» y vuelve aquí para activar los permisos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingWhite,
                                )
                            }
                            OutlinedButton(
                                onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Text("Abrir Info de la app (ⓘ)", color = NothingWhite)
                            }
                        }
                    }
                }
            }

            item {
                PermissionAuditCard(
                    title = "Sobre barra de estado (Accesibilidad)",
                    description = "Recomendado para Nothing Phone (3a) y Android 14–17: dibuja encima de los iconos del sistema y recibe toques directamente sobre la cámara. Si aparece bloqueado por 'Ajuste restringido', abre Info de la app → ⋮ → Permitir ajustes restringidos.",
                    granted = permissions.accessibilityGranted,
                    icon = Icons.Rounded.AccessibilityNew,
                    actionLabel = "Abrir Accesibilidad",
                    onAction = { context.startActivity(PermissionsChecker.accessibilitySettingsIntent()) },
                )
            }

            item {
                PermissionAuditCard(
                    title = "Superposición estándar (respaldo)",
                    description = "Alternativa clásica mediante WindowManager para colocar la cápsula debajo de la barra de estado.",
                    granted = permissions.overlayGranted,
                    icon = Icons.Rounded.Layers,
                    actionLabel = "Abrir ajustes de superposición",
                    onAction = { context.startActivity(PermissionsChecker.overlaySettingsIntent(context)) },
                )
            }

            item {
                PermissionAuditCard(
                    title = "Acceso a notificaciones",
                    description = "Conecta NotificationListenerService y MediaSessionManager para mostrar avisos, llamadas, navegación y música.",
                    granted = permissions.notificationListenerGranted,
                    icon = Icons.Rounded.NotificationsActive,
                    actionLabel = "Abrir acceso a notificaciones",
                    onAction = { context.startActivity(PermissionsChecker.notificationListenerSettingsIntent()) },
                )
            }

            item { NothingSectionHeader(title = "Permisos opcionales y hardware") }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PermissionAuditCard(
                        title = "Notificación del servicio",
                        description = "Permite mostrar la notificación discreta de servicio en primer plano en Android 13+.",
                        granted = permissions.postNotificationsGranted,
                        icon = Icons.Rounded.Notifications,
                        actionLabel = "Solicitar permiso",
                        onAction = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    PermissionAuditCard(
                        title = "Dispositivos Bluetooth",
                        description = "Lee el nombre y tipo de auriculares/relojes al conectarse (ej. Nothing Ear).",
                        granted = permissions.bluetoothConnectGranted,
                        icon = Icons.Rounded.Bluetooth,
                        actionLabel = "Solicitar acceso Bluetooth",
                        onAction = { btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                    )
                }
            }

            item {
                PermissionAuditCard(
                    title = "Brillo del sistema (WRITE_SETTINGS)",
                    description = "Permite ajustar el brillo de pantalla deslizando verticalmente sobre el borde derecho de la isla.",
                    granted = permissions.writeSettingsGranted,
                    icon = Icons.Rounded.Brightness6,
                    actionLabel = "Conceder permiso",
                    onAction = { context.startActivity(PermissionsChecker.writeSettingsIntent(context)) },
                )
            }

            item {
                PermissionAuditCard(
                    title = "Micrófono (Grabadora propia)",
                    description = "Solo se utiliza cuando tú inicias manualmente la grabadora de audio de Dot Island.",
                    granted = permissions.recordAudioGranted,
                    icon = Icons.Rounded.Mic,
                    actionLabel = "Solicitar micrófono",
                    onAction = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                )
            }

            item { NothingSectionHeader(title = "Estado del servicio y privacidad") }

            item {
                NothingCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent)
                        Text("Arquitectura local y transparencia", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    }
                    val activeEngineStatus = when {
                        !prefs.islandEnabled || !permissions.anyOverlayReady -> "DETENIDO"
                        permissions.accessibilityGranted &&
                            (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted) ->
                            "ACTIVO (Accesibilidad • Sobre barra de estado)"
                        prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR ->
                            "ACTIVO (Foreground SpecialUse • Bajo barra de estado)"
                        else -> "ACTIVO (Foreground SpecialUse • Estándar)"
                    }
                    Text(
                        text = "• Estado del motor flotante: $activeEngineStatus",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingWhite,
                    )
                    Text(
                        text = "• Procesamiento 100% local: sin servidores, sin telemetría externa y con canRetrieveWindowContent=false (el servicio de Accesibilidad solo eleva la capa visual de la cápsula y nunca lee tu pantalla).",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    Text(
                        text = "• Alcance del sistema: Dot Island utiliza exclusivamente NotificationListenerService, MediaSessionManager, WindowManager/AccessibilityOverlay y BroadcastReceiver oficiales.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onRestartOverlay()
                                restartConfirmed = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                        ) {
                            Text(if (restartConfirmed) "Reiniciado ✓" else "Reiniciar servicio")
                        }
                        OutlinedButton(
                            onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Text("Info de la app", color = NothingWhite)
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = "Créditos y versión", trailing = "v0.2") }

            item {
                NothingCard(borderColor = accent.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = accent)
                        Column {
                            Text(
                                text = "DOT ISLAND",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                ),
                            )
                            Text(
                                text = "Versión v0.2 • Nothing Phone (3a) & Nothing OS 5.0",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = accent,
                                ),
                            )
                        }
                    }
                    CreditRow(label = "Creador / Autor", value = "Alejandro Arbós Gómez")
                    CreditRow(label = "Versión", value = "v0.2")
                    CreditRow(label = "Arquitectura", value = "Kotlin • Jetpack Compose • Local DataStore")
                    CreditRow(label = "Diseño", value = "Nothing OS 5.0 Dot-Matrix Adaptive UI")
                }
            }
        }
    }
}

@Composable
private fun CreditRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NothingGrayLight,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                color = NothingWhite,
            ),
        )
    }
}

@Composable
private fun PermissionAuditCard(
    title: String,
    description: String,
    granted: Boolean,
    icon: ImageVector,
    actionLabel: String,
    onAction: () -> Unit,
) {
    NothingCard(
        containerColor = if (granted) NothingCharcoal else NothingSurfaceElevated,
        borderColor = if (granted) NothingEmerald.copy(alpha = 0.55f) else NothingRed.copy(alpha = 0.45f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (granted) NothingEmerald.copy(alpha = 0.16f) else NothingRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) NothingEmerald else NothingRed,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                Text(description, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
            }
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (granted) "Concedido" else "Pendiente",
                tint = if (granted) NothingEmerald else NothingGray,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (granted) "ESTADO: CONCEDIDO" else "ESTADO: PENDIENTE",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) NothingEmerald else NothingRed,
            )
            if (!granted) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, NothingWhite.copy(alpha = 0.4f)),
                ) {
                    Text(actionLabel, color = NothingWhite)
                }
            }
        }
    }
}
