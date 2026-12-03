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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.SystemStrings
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
import java.util.Locale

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
    onLanguageChange: (AppLanguage) -> Unit = {},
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
    val appStrings = LocalAppStrings.current
    val strings = appStrings.system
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
    val installedCertShort = remember(strings.notAvailableShort) {
        GitHubUpdateChecker.getInstalledSigningCertSha256(context)?.take(12) ?: strings.notAvailableShort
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
            if (ok) strings.jsonExportOk else strings.jsonExportFail,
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
            onSetConfigTransferStatus(strings.jsonReadFail)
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
                        text = strings.title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = strings.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }

            // App Language Switcher Card
            item {
                NothingCard(
                    containerColor = NothingSurfaceElevated,
                    borderColor = accent.copy(alpha = 0.5f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.languageTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = NothingWhite,
                            )
                            Text(
                                text = strings.languageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(
                            Triple(AppLanguage.ENGLISH, strings.englishOption, "system_lang_en"),
                            Triple(AppLanguage.SPANISH, strings.spanishOption, "system_lang_es"),
                        ).forEach { (lang, label, tag) ->
                            val isSelected = prefs.appLanguage == lang
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onLanguageChange(lang) }
                                    .testTag(tag),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) accent else NothingCharcoal,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else NothingBorder,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (isSelected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = strings.languageCurrentNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingGrayLight,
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
                                text = if (permissions.corePermissionsReady) strings.statusReady else strings.statusPending,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (permissions.corePermissionsReady) NothingEmerald else NothingWhite,
                            )
                            Text(
                                text = if (permissions.accessibilityGranted) {
                                    strings.statusDescA11y
                                } else if (permissions.overlayGranted) {
                                    strings.statusDescOverlay
                                } else {
                                    strings.statusDescPending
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
                            Text(strings.activateNowBtn)
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = strings.corePermsTitle) }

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
                                text = strings.restrictedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = NothingWhite,
                            )
                            Text(
                                text = if (permissions.corePermissionsReady) {
                                    strings.restrictedSubReady
                                } else {
                                    strings.restrictedSubNeeded
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                        Icon(
                            imageVector = if (showRestrictedSteps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showRestrictedSteps) strings.restrictedCollapseCd else strings.restrictedExpandCd,
                            tint = NothingGrayLight,
                        )
                    }
                    AnimatedVisibility(visible = showRestrictedSteps) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = strings.restrictedIntro,
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                strings.restrictedSteps.forEach { stepLine ->
                                    Text(stepLine, style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                                }
                            }
                            OutlinedButton(
                                onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Text(strings.openAppInfoBtn, color = NothingWhite)
                            }
                        }
                    }
                }
            }

            item {
                PermissionAuditCard(
                    title = strings.permA11yTitle,
                    description = strings.permA11yDesc,
                    granted = permissions.accessibilityGranted,
                    icon = Icons.Rounded.AccessibilityNew,
                    actionLabel = strings.permA11yBtn,
                    strings = strings,
                    onAction = { context.startActivity(PermissionsChecker.accessibilitySettingsIntent()) },
                )
            }

            item {
                PermissionAuditCard(
                    title = strings.permOverlayTitle,
                    description = strings.permOverlayDesc,
                    granted = permissions.overlayGranted,
                    icon = Icons.Rounded.Layers,
                    actionLabel = strings.permOverlayBtn,
                    strings = strings,
                    onAction = { context.startActivity(PermissionsChecker.overlaySettingsIntent(context)) },
                )
            }

            item {
                PermissionAuditCard(
                    title = strings.permNotifTitle,
                    description = strings.permNotifDesc,
                    granted = permissions.notificationListenerGranted,
                    icon = Icons.Rounded.NotificationsActive,
                    actionLabel = strings.permNotifBtn,
                    strings = strings,
                    onAction = { context.startActivity(PermissionsChecker.notificationListenerSettingsIntent()) },
                )
            }

            item { NothingSectionHeader(title = strings.optionalPermsTitle) }

            item {
                PermissionAuditCard(
                    title = strings.permDndTitle,
                    description = strings.permDndDesc,
                    granted = permissions.dndPolicyGranted,
                    icon = Icons.Rounded.DoNotDisturbOn,
                    actionLabel = strings.permDndBtn,
                    strings = strings,
                    onAction = { context.startActivity(PermissionsChecker.dndPolicySettingsIntent()) },
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PermissionAuditCard(
                        title = strings.permPostNotifTitle,
                        description = strings.permPostNotifDesc,
                        granted = permissions.postNotificationsGranted,
                        icon = Icons.Rounded.Notifications,
                        actionLabel = strings.permPostNotifBtn,
                        strings = strings,
                        onAction = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    PermissionAuditCard(
                        title = strings.permBtTitle,
                        description = strings.permBtDesc,
                        granted = permissions.bluetoothConnectGranted,
                        icon = Icons.Rounded.Bluetooth,
                        actionLabel = strings.permBtBtn,
                        strings = strings,
                        onAction = { btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                    )
                }
            }

            item {
                PermissionAuditCard(
                    title = strings.permWriteTitle,
                    description = strings.permWriteDesc,
                    granted = permissions.writeSettingsGranted,
                    icon = Icons.Rounded.Brightness6,
                    actionLabel = strings.permWriteBtn,
                    strings = strings,
                    onAction = { context.startActivity(PermissionsChecker.writeSettingsIntent(context)) },
                )
            }

            item {
                PermissionAuditCard(
                    title = strings.permAudioTitle,
                    description = strings.permAudioDesc,
                    granted = permissions.recordAudioGranted,
                    icon = Icons.Rounded.Mic,
                    actionLabel = strings.permAudioBtn,
                    strings = strings,
                    onAction = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                )
            }

            item { NothingSectionHeader(title = strings.backupSectionTitle, trailing = "v${BuildConfig.VERSION_NAME}") }

            item {
                NothingCard(borderColor = accent.copy(alpha = 0.4f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = accent)
                        Column {
                            Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                            Text(
                                text = strings.otaBackupDesc(installedCertShort),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                    }

                    NothingSwitchRow(
                        title = strings.autoCheckTitle,
                        subtitle = strings.autoCheckSub,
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
                            Text(strings.exportBtn, color = NothingWhite, maxLines = 1)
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
                            Text(strings.importBtn, color = NothingWhite, maxLines = 1)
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
                        label = { Text(strings.repoSlugLabel, style = MaterialTheme.typography.labelSmall) },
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
                                text = if (prefs.githubUpdateToken.isNotBlank()) strings.tokenConfigured else strings.tokenNotConfigured,
                                style = MaterialTheme.typography.labelMedium,
                                color = NothingGrayLight,
                            )
                        }
                        Icon(
                            imageVector = if (showPrivateTokenField) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = strings.tokenShowCd,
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
                                label = { Text(strings.tokenLabel, style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = {
                                    IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                        Icon(
                                            imageVector = if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (tokenVisible) strings.tokenHideCd else strings.tokenShowCd,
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
                            Text(strings.checkingLabel)
                        } else {
                            Text(strings.checkUpdatesBtn)
                        }
                    }

                    when (updateCheckResult) {
                        is UpdateCheckResult.UpToDate -> {
                            Text(
                                text = strings.otaUpToDate(updateCheckResult.currentVersion),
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
                                        text = strings.otaAvailable(updateCheckResult.latestVersion),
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
                                                    val mbRead = String.format(Locale.US, "%.1f", dl.bytesRead / (1024f * 1024f))
                                                    val mbTotal = if (dl.totalBytes > 0) String.format(Locale.US, " / %.1f MB", dl.totalBytes / (1024f * 1024f)) else ""
                                                    Text(
                                                        text = strings.otaDownloadingFull(dl.progressPercent, mbRead, mbTotal),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NothingWhite,
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        color = NothingEmerald,
                                                        trackColor = NothingSurfaceElevated,
                                                    )
                                                    Text(strings.otaDownloadingUnknown, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                                                }
                                            }
                                        }

                                        OtaDownloadState.Verifying -> {
                                            LinearProgressIndicator(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = NothingEmerald,
                                                trackColor = NothingSurfaceElevated,
                                            )
                                            Text(strings.otaVerifying, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                                        }

                                        is OtaDownloadState.PermissionRequired -> {
                                            Text(
                                                text = strings.otaUnknownSourcesNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NothingWhite,
                                            )
                                            Button(
                                                onClick = { GitHubUpdateChecker.openUnknownSourcesSettings(context) },
                                                modifier = Modifier.fillMaxWidth().testTag("btn_grant_install_unknown"),
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = NothingEmerald, contentColor = NothingObsidian),
                                            ) {
                                                Text(strings.otaAllowUnknownBtn)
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
                                                Text(strings.otaInstallNowVerBtn(dl.versionName))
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
                                                        Text(strings.otaSigMismatchTitle, style = MaterialTheme.typography.titleSmall, color = NothingWhite)
                                                    }
                                                    Text(
                                                        text = dl.detailMessage + strings.otaSigMismatchSuffix,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = NothingGrayLight,
                                                    )
                                                    OutlinedButton(
                                                        onClick = { exportJsonLauncher.launch("dot-island-backup-v${BuildConfig.VERSION_NAME}.json") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(50),
                                                        border = BorderStroke(1.dp, NothingWhite.copy(alpha = 0.5f)),
                                                    ) {
                                                        Text(strings.otaExportBackupBtn, color = NothingWhite)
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
                                                Text(strings.otaRetryFullBtn)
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
                                                Text(strings.otaDownloadAndInstallVerBtn(updateCheckResult.latestVersion))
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
                                        Text(strings.otaOpenGitHubBtn, color = NothingGrayLight)
                                    }
                                }
                            }
                        }
                        is UpdateCheckResult.Error -> {
                            Text(
                                text = strings.otaErrorNotePrefix(updateCheckResult.message),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingGrayLight,
                            )
                        }
                        null -> Unit
                    }
                }
            }

            item { NothingSectionHeader(title = strings.diagnosticsTitle) }

            item {
                NothingCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent)
                        Text(strings.diagnosticsSubtitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                    }
                    val activeEngineStatus = when {
                        !prefs.islandEnabled || !permissions.anyOverlayReady -> strings.diagStatusStopped
                        overlayHostStatus == OverlayHostStatus.ATTACH_ERROR ->
                            strings.diagStatusAttachError(overlayHostError ?: strings.unknownError)
                        overlayHostStatus == OverlayHostStatus.WAITING_ACCESSIBILITY_BIND ->
                            strings.diagStatusWaitingA11y
                        overlayHostStatus == OverlayHostStatus.IDLE_HIDDEN ->
                            strings.diagStatusIdleHidden
                        overlayHostStatus == OverlayHostStatus.ACTIVE_ACCESSIBILITY ||
                            (permissions.accessibilityGranted &&
                                (prefs.overlayRenderMode != OverlayRenderMode.BELOW_STATUS_BAR || !permissions.overlayGranted)) ->
                            strings.diagStatusA11y
                        prefs.overlayRenderMode == OverlayRenderMode.BELOW_STATUS_BAR ->
                            strings.diagStatusBelowBar
                        else -> strings.diagStatusStandard
                    }
                    Text(strings.diagEnginePrefix(activeEngineStatus), style = MaterialTheme.typography.bodySmall, color = NothingWhite)
                    Text(
                        text = strings.diagLocalNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                    Text(
                        text = strings.diagHardwareNote,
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
                            Text(if (restartConfirmed) strings.diagRestartedBtn else strings.diagRestartBtn)
                        }
                        OutlinedButton(
                            onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Text(strings.diagAppInfoBtn, color = NothingWhite)
                        }
                    }
                }
            }

            item { NothingSectionHeader(title = strings.creditsHeader, trailing = "v${BuildConfig.VERSION_NAME}") }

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
                                text = strings.creditSubtitleLine(BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = accent,
                                ),
                            )
                        }
                    }
                    CreditRow(label = strings.creditAuthorLabel, value = strings.creditAuthorValue)
                    CreditRow(label = strings.creditRepoLabel, value = prefs.updateRepoSlug.ifBlank { strings.repoSlugHint })
                    CreditRow(label = strings.creditVersionLabel, value = strings.creditBuildFmt(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
                    CreditRow(label = strings.creditCertLabel, value = "$installedCertShort…")
                    CreditRow(label = strings.creditArchLabel, value = strings.creditArchValue)
                    CreditRow(label = strings.creditDesignLabel, value = strings.creditDesignValue)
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
    strings: SystemStrings,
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
                contentDescription = if (granted) strings.grantedTag else strings.pendingTag,
                tint = if (granted) NothingEmerald else NothingGray,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (granted) strings.permStatusGranted else strings.permStatusPending,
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
