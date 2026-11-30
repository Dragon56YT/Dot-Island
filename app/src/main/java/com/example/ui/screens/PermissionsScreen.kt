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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.OverlayHostStatus
import com.example.core.system.GitHubUpdateChecker
import com.example.core.system.OtaDownloadState
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.core.system.UpdateCheckResult
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.OverlayRenderMode
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingSectionHeader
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
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun PermissionsScreen(
    prefs: IslandPreferences,
    permissions: PermissionStatusSnapshot,
    overlayHostStatus: OverlayHostStatus = OverlayHostStatus.STOPPED,
    overlayHostError: String? = null,
    updateCheckLoading: Boolean = false,
    updateCheckResult: UpdateCheckResult? = null,
    otaDownloadState: OtaDownloadState = OtaDownloadState.Idle,
    configTransferStatus: String? = null,
    onRefreshPermissions: () -> Unit,
    onActivateIsland: () -> Unit = {},
    onRestartOverlay: () -> Unit,
    onUpdateRepoSlug: (String) -> Unit = {},
    onAutoCheckUpdatesChange: (Boolean) -> Unit = {},
    onUpdateGithubToken: (String) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onStartOtaInstall: (UpdateCheckResult.UpdateAvailable) -> Unit = {},
    onRetryInstallApk: (File) -> Unit = {},
    onResetOtaState: () -> Unit = {},
    onExportConfigJson: () -> String = { "{}" },
    onImportConfigJson: (String) -> Boolean = { false },
    onSetConfigTransferStatus: (String?) -> Unit = {},
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val accent = LocalIslandAccent.current
    var restartConfirmed by remember { mutableStateOf(false) }
    var showRestrictedSteps by remember(permissions.corePermissionsReady) {
        mutableStateOf(!permissions.corePermissionsReady)
    }
    var repoSlugDraft by remember { mutableStateOf(prefs.updateRepoSlug) }
    var repoSlugFocused by remember { mutableStateOf(false) }
    var tokenDraft by remember { mutableStateOf(prefs.githubUpdateToken) }
    var tokenFocused by remember { mutableStateOf(false) }
    var showPrivateTokenField by remember(prefs.githubUpdateToken) {
        mutableStateOf(prefs.githubUpdateToken.isNotBlank())
    }
    var tokenVisible by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.updateRepoSlug, repoSlugFocused) {
        if (!repoSlugFocused && prefs.updateRepoSlug != repoSlugDraft.trim()) {
            repoSlugDraft = prefs.updateRepoSlug
        }
    }
    LaunchedEffect(prefs.githubUpdateToken, tokenFocused) {
        if (!tokenFocused && prefs.githubUpdateToken != tokenDraft.trim()) {
            tokenDraft = prefs.githubUpdateToken
        }
    }
    val installedCertShort = remember {
        GitHubUpdateChecker.getInstalledSigningCertSha256(context)?.take(12) ?: "N/D"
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

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            val payload = onExportConfigJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                true
            } ?: false
        }.getOrDefault(false)
        onSetConfigTransferStatus(
            if (ok) "Copia JSON exportada correctamente" else "No se pudo guardar la copia JSON",
        )
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            onSetConfigTransferStatus("No se pudo leer el archivo JSON")
        } else {
            onImportConfigJson(raw)
        }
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
                        text = "PERMISOS Y SISTEMA",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "Verificación real, copias de seguridad JSON y actualizaciones directas",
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

                    if (permissions.anyOverlayReady && !prefs.islandEnabled) {
                        Button(
                            onClick = onActivateIsland,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_activate_from_permissions"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                        ) {
                            Text("Activar Dot Island ahora")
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
                                Text("1. Ve al menú de aplicaciones y mantén pulsado el icono de Dot Island.", style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                                Text("2. Pulsa el botón de información (ⓘ Info de la app) o usa el botón inferior.", style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                                Text("3. Toca los tres puntos (⋮) en la esquina superior derecha.", style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                                Text("4. Elige «Permitir ajustes restringidos» y vuelve aquí para activar los permisos.", style = MaterialTheme.typography.bodySmall, color = NothingWhite)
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
                    description = "Recomendado para Nothing Phone (3a) y Android 14–17: dibuja encima de los iconos del sistema y recibe toques directamente sobre la cámara.",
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

            item {
                PermissionAuditCard(
                    title = "Control de No Molestar (DND)",
                    description = "Necesario para alternar Silencio / DND desde Standby y activar No Molestar automático en Pomodoro.",
                    granted = permissions.dndPolicyGranted,
                    icon = Icons.Rounded.DoNotDisturbOn,
                    actionLabel = "Conceder acceso DND",
                    onAction = { context.startActivity(PermissionsChecker.dndPolicySettingsIntent()) },
                )
            }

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
                        description = "Lee el nombre, tipo y batería de auriculares/relojes al conectarse (ej. Nothing Ear).",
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

            item { NothingSectionHeader(title = "Actualización OTA y Copia JSON", trailing = "v${BuildConfig.VERSION_NAME}") }

            item {
                NothingCard(borderColor = accent.copy(alpha = 0.4f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = accent)
                        Column {
                            Text("Actualizador directo OTA + Backup JSON", style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = "Descarga e instala nuevas versiones desde la app conservando todos tus ajustes y permisos. Firma actual: $installedCertShort…",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }

                    NothingSwitchRow(
                        title = "Aviso automático al abrir",
                        subtitle = "Comprueba GitHub Releases al iniciar y te avisa si hay una nueva versión lista para instalar",
                        checked = prefs.autoCheckUpdates,
                        onCheckedChange = onAutoCheckUpdatesChange,
                        testTag = "switch_auto_check_updates",
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportJsonLauncher.launch("dot-island-backup-v${BuildConfig.VERSION_NAME}.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_export_config_json"),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar JSON", color = NothingWhite, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_import_config_json"),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = NothingWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar JSON", color = NothingWhite, maxLines = 1)
                        }
                    }

                    if (!configTransferStatus.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NothingSurfaceElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = configTransferStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = repoSlugDraft,
                        onValueChange = {
                            repoSlugDraft = it
                            if (it.isNotBlank()) {
                                onUpdateRepoSlug(it)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                if (repoSlugFocused && !state.isFocused) {
                                    onUpdateRepoSlug(repoSlugDraft)
                                }
                                repoSlugFocused = state.isFocused
                            }
                            .testTag("input_github_repo_slug"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                onUpdateRepoSlug(repoSlugDraft)
                                focusManager.clearFocus()
                            },
                        ),
                        label = { Text("Repositorio GitHub (usuario/repo)", style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = NothingBorder,
                            focusedContainerColor = NothingSurfaceElevated,
                            unfocusedContainerColor = NothingSurfaceElevated,
                            focusedTextColor = NothingWhite,
                            unfocusedTextColor = NothingWhite,
                            focusedLabelColor = accent,
                            unfocusedLabelColor = NothingGrayLight,
                        ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPrivateTokenField = !showPrivateTokenField }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = NothingGrayLight, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (prefs.githubUpdateToken.isNotBlank()) "Token GitHub configurado (repo privado)" else "Configurar token GitHub (solo repos privados)",
                                style = MaterialTheme.typography.labelMedium,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(
                            imageVector = if (showPrivateTokenField) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Mostrar token GitHub",
                            tint = NothingGrayLight,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    AnimatedVisibility(visible = showPrivateTokenField) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = tokenDraft,
                                onValueChange = {
                                    tokenDraft = it
                                    onUpdateGithubToken(it)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { state ->
                                        if (tokenFocused && !state.isFocused) {
                                            onUpdateGithubToken(tokenDraft)
                                        }
                                        tokenFocused = state.isFocused
                                    }
                                    .testTag("input_github_token"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        onUpdateGithubToken(tokenDraft)
                                        focusManager.clearFocus()
                                    },
                                ),
                                visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                label = { Text("Personal Access Token (nunca se exporta en JSON)", style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = {
                                    IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                        Icon(
                                            imageVector = if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (tokenVisible) "Ocultar token" else "Mostrar token",
                                            tint = NothingGrayLight,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = NothingBorder,
                                    focusedContainerColor = NothingSurfaceElevated,
                                    unfocusedContainerColor = NothingSurfaceElevated,
                                    focusedTextColor = NothingWhite,
                                    unfocusedTextColor = NothingWhite,
                                    focusedLabelColor = accent,
                                    unfocusedLabelColor = NothingGrayLight,
                                ),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onUpdateRepoSlug(repoSlugDraft)
                            onUpdateGithubToken(tokenDraft)
                            onResetOtaState()
                            onCheckForUpdate()
                        },
                        enabled = !updateCheckLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_check_github_update"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                    ) {
                        if (updateCheckLoading) {
                            CircularProgressIndicator(
                                color = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buscando en GitHub...")
                        } else {
                            Text("Buscar actualización ahora")
                        }
                    }

                    when (updateCheckResult) {
                        is UpdateCheckResult.UpToDate -> {
                            Text(
                                text = "✓ Estás en la última versión (v${updateCheckResult.currentVersion})",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingEmerald,
                            )
                        }
                        is UpdateCheckResult.UpdateAvailable -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = NothingEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.6f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Nueva versión disponible: v${updateCheckResult.latestVersion}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NothingEmerald,
                                    )
                                    if (updateCheckResult.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = updateCheckResult.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NothingGrayLight,
                                        )
                                    }

                                    when (val dl = otaDownloadState) {
                                        is OtaDownloadState.Downloading -> {
                                            val frac = if (dl.progressPercent >= 0) dl.progressPercent / 100f else 0f
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (dl.progressPercent >= 0) {
                                                    LinearProgressIndicator(
                                                        progress = { frac },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        color = NothingEmerald,
                                                        trackColor = NothingSurfaceElevated,
                                                    )
                                                    val mbRead = String.format(java.util.Locale.US, "%.1f", dl.bytesRead / (1024f * 1024f))
                                                    val mbTotal = if (dl.totalBytes > 0) String.format(java.util.Locale.US, " / %.1f MB", dl.totalBytes / (1024f * 1024f)) else ""
                                                    Text(
                                                        text = "Descargando APK: ${dl.progressPercent}% ($mbRead$mbTotal)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NothingWhite,
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        color = NothingEmerald,
                                                        trackColor = NothingSurfaceElevated,
                                                    )
                                                    Text("Descargando paquete APK...", style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                                                }
                                            }
                                        }

                                        OtaDownloadState.Verifying -> {
                                            LinearProgressIndicator(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = NothingEmerald,
                                                trackColor = NothingSurfaceElevated,
                                            )
                                            Text("Verificando integridad y firma SHA-256...", style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                                        }

                                        is OtaDownloadState.PermissionRequired -> {
                                            Text(
                                                text = "Concede permiso para instalar paquetes desde Dot Island; al volver se abrirá el instalador automáticamente.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NothingWhite,
                                            )
                                            Button(
                                                onClick = { GitHubUpdateChecker.openUnknownSourcesSettings(context) },
                                                modifier = Modifier.fillMaxWidth().testTag("btn_grant_install_unknown"),
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                                            ) {
                                                Text("Permitir orígenes desconocidos")
                                            }
                                        }

                                        is OtaDownloadState.ReadyToInstall -> {
                                            Button(
                                                onClick = { onRetryInstallApk(dl.apkFile) },
                                                modifier = Modifier.fillMaxWidth().testTag("btn_launch_apk_installer"),
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                                            ) {
                                                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Instalar APK ahora (v${dl.versionName})")
                                            }
                                        }

                                        is OtaDownloadState.SignatureMismatch -> {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = NothingRed.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.6f)),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = NothingRed, modifier = Modifier.size(18.dp))
                                                        Text("Firma incompatible detectada", style = MaterialTheme.typography.titleSmall, color = NothingWhite)
                                                    }
                                                    Text(
                                                        text = dl.detailMessage + " Exporta tu copia JSON arriba antes de reinstalar.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = NothingGrayLight,
                                                    )
                                                    OutlinedButton(
                                                        onClick = { exportJsonLauncher.launch("dot-island-backup-v${BuildConfig.VERSION_NAME}.json") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(50),
                                                        border = BorderStroke(1.dp, NothingWhite.copy(alpha = 0.5f)),
                                                    ) {
                                                        Text("Exportar copia JSON de seguridad", color = NothingWhite)
                                                    }
                                                }
                                            }
                                        }

                                        is OtaDownloadState.Error -> {
                                            Text(
                                                text = dl.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NothingRed,
                                            )
                                            Button(
                                                onClick = { onStartOtaInstall(updateCheckResult) },
                                                modifier = Modifier.fillMaxWidth().testTag("btn_install_ota_update"),
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                                            ) {
                                                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Reintentar descarga e instalación")
                                            }
                                        }

                                        OtaDownloadState.Idle -> {
                                            Button(
                                                onClick = { onStartOtaInstall(updateCheckResult) },
                                                modifier = Modifier.fillMaxWidth().testTag("btn_install_ota_update"),
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                                            ) {
                                                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Descargar e instalar ahora (v${updateCheckResult.latestVersion})")
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val targetUrl = updateCheckResult.directApkUrl ?: updateCheckResult.releaseUrl
                                            GitHubUpdateChecker.openReleaseInBrowser(context, targetUrl)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, NothingBorder),
                                    ) {
                                        Text("Abrir Release en navegador", color = NothingGrayLight)
                                    }
                                }
                            }
                        }
                        is UpdateCheckResult.Error -> {
                            Text(
                                text = "Nota: ${updateCheckResult.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        null -> Unit
                    }
                }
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
                        overlayHostStatus == OverlayHostStatus.ATTACH_ERROR ->
                            "ERROR DE VENTANA (${overlayHostError ?: "sin detalle"})"
                        overlayHostStatus == OverlayHostStatus.WAITING_ACCESSIBILITY_BIND ->
                            "ESPERANDO ENLACE DE ACCESIBILIDAD ANDROID (desactiva y reactiva en Ajustes si no aparece)"
                        overlayHostStatus == OverlayHostStatus.IDLE_HIDDEN ->
                            "ACTIVO (Reposo oculto hasta próximo evento)"
                        overlayHostStatus == OverlayHostStatus.ACTIVE_ACCESSIBILITY ||
                            (permissions.accessibilityGranted &&
                                (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted)) ->
                            "ACTIVO (Accesibilidad • Sobre barra de estado)"
                        prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR ->
                            "ACTIVO (Foreground SpecialUse • Bajo barra de estado)"
                        else -> "ACTIVO (Foreground SpecialUse • Estándar)"
                    }
                    Text("• Estado del motor flotante: $activeEngineStatus", style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                    Text(
                        text = "• Procesamiento 100% local: sin servidores, sin telemetría y con canRetrieveWindowContent=false.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    Text(
                        text = "• Hardware Phone (3a): SDK Ketchum 24111 integrado de forma nativa con liberación segura en reposo.",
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

            item { NothingSectionHeader(title = "Créditos y versión", trailing = "v${BuildConfig.VERSION_NAME}") }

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
                                text = "Versión v${BuildConfig.VERSION_NAME} • Nothing Phone (3a) & Nothing OS 5.0",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = accent,
                                ),
                            )
                        }
                    }
                    CreditRow(label = "Creador / Autor", value = "Alejandro Arbós Gómez")
                    CreditRow(label = "Versión", value = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
                    CreditRow(label = "Firma APK", value = "$installedCertShort…")
                    CreditRow(label = "Arquitectura", value = "Kotlin • Jetpack Compose • Local DataStore")
                    CreditRow(label = "Diseño", value = "Nothing OS 5.0 Dot-Matrix & Glyph 24111")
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
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodySmall,
            color = NothingGrayLight,
        )
        Text(
            text = value,
            modifier = Modifier.weight(0.58f),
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
