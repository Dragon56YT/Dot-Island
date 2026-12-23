package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.core.system.PermissionStatusSnapshot
import com.example.core.system.PermissionsChecker
import com.example.data.prefs.OnboardingSetupPreset
import com.example.ui.components.NothingCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixGridBackdrop
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    permissions: PermissionStatusSnapshot,
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onRefreshPermissions: () -> Unit,
    onComplete: (enableImmediately: Boolean) -> Unit,
    onImportConfigJson: (String) -> Boolean = { false },
    configTransferStatus: String? = null,
    onSetConfigTransferStatus: (String?) -> Unit = {},
    onCompleteWithPreset: ((enableImmediately: Boolean, preset: OnboardingSetupPreset) -> Unit)? = null,
) {
    val context = LocalContext.current
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val strings = appStrings.onboarding
    val backLabel = appStrings.island.backCd
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    var step by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(OnboardingSetupPreset.MEDIA_AND_CALLS) }

    BackHandler(enabled = step == 1) {
        step = 0
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            onSetConfigTransferStatus(appStrings.system.jsonReadFail)
        } else {
            onImportConfigJson(raw)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingObsidian),
        contentAlignment = Alignment.TopCenter,
    ) {
        DotMatrixGridBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.headerTag,
                        style = MaterialTheme.typography.labelLarge.copy(color = accent),
                    )
                    Text(
                        text = strings.stepCounter(step + 1, 2),
                        style = MaterialTheme.typography.labelLarge.copy(color = NothingGrayLight),
                    )
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
                        }
                    },
                    label = "onboarding_step",
                ) { currentStep ->
                    if (currentStep == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                border = BorderStroke(1.dp, NothingBorder),
                                color = NothingCharcoal,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_onboarding_hero),
                                    contentDescription = strings.heroContentDesc,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp),
                                    contentScale = ContentScale.Crop,
                                )
                            }

                            Text(
                                text = strings.heroHeadline,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                    fontSize = 38.sp,
                                ),
                            )
                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.bodyLarge.copy(color = NothingGrayLight),
                            )

                            NothingCard(
                                containerColor = NothingSurfaceElevated,
                                borderColor = accent.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Language, contentDescription = null, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.languageCardTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                        )
                                        Text(
                                            text = strings.languageCardSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NothingGrayLight,
                                        )
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 2,
                                ) {
                                    AppLanguage.entries.forEach { lang ->
                                        val isSelected = selectedLanguage == lang
                                        val tag = "onboarding_lang_${lang.code.lowercase().replace("-", "_")}"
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
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = lang.nativeLabel,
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
                            }

                            NothingCard {
                                FeatureBullet("01", strings.card1Title, strings.card1Body)
                                FeatureBullet("02", strings.card2Title, strings.card2Body)
                                FeatureBullet("03", strings.card3Title, strings.card3Body)
                            }

                            NothingCard(
                                containerColor = NothingSurfaceElevated,
                                borderColor = NothingBorder,
                            ) {
                                Text(
                                    text = strings.restoreJsonDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                                OutlinedButton(
                                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_onboarding_restore_json"),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                ) {
                                    Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.restoreJsonBtn, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (!configTransferStatus.isNullOrBlank()) {
                                    val isErrorStatus = configTransferStatus == appStrings.system.jsonReadFail ||
                                        configTransferStatus == appStrings.system.statusImportInvalid
                                    Text(
                                        text = configTransferStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isErrorStatus) NothingRed else NothingEmerald,
                                        modifier = Modifier.testTag("onboarding_restore_status"),
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = strings.step2Title,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingWhite,
                                ),
                            )
                            Text(
                                text = strings.step2Subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                            )

                            NothingCard(
                                containerColor = NothingSurfaceElevated,
                                borderColor = accent.copy(alpha = 0.45f),
                                modifier = Modifier.testTag("onboarding_preset_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.setupPresetCardTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                        )
                                        Text(
                                            text = strings.setupPresetCardSub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NothingGrayLight,
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OnboardingSetupPreset.entries.forEach { preset ->
                                        val isSelected = selectedPreset == preset
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { selectedPreset = preset }
                                                .testTag("onboarding_preset_${preset.id}"),
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) accent.copy(alpha = 0.16f) else NothingCharcoal,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) accent else NothingBorder,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Text(
                                                            text = preset.title(appStrings.language),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = NothingWhite,
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = accent.copy(alpha = 0.16f),
                                                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f)),
                                                        ) {
                                                            Text(
                                                                text = preset.badge(appStrings.language),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    color = accent,
                                                                    fontSize = 9.sp,
                                                                ),
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = preset.description(appStrings.language),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = NothingGrayLight,
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (isSelected) accent else NothingGrayLight.copy(alpha = 0.72f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            NothingCard(
                                containerColor = NothingSurfaceElevated,
                                borderColor = accent.copy(alpha = 0.6f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = accent)
                                    Text(
                                        text = strings.restrictedCardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NothingWhite,
                                    )
                                }
                                Text(
                                    text = strings.restrictedCardBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingGrayLight,
                                )
                                OutlinedButton(
                                    onClick = { context.startActivity(PermissionsChecker.appDetailsSettingsIntent(context)) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                ) {
                                    Text(strings.openAppInfoBtn, color = NothingWhite)
                                }
                            }

                            OnboardingPermissionTile(
                                title = strings.permA11yTitle,
                                description = strings.permA11ySub,
                                granted = permissions.accessibilityGranted,
                                grantedCd = strings.grantedStatusCd,
                                pendingCd = strings.pendingStatusCd,
                                grantLabel = strings.grantAccessBtn,
                                icon = Icons.Rounded.AccessibilityNew,
                                onClick = { context.startActivity(PermissionsChecker.accessibilitySettingsIntent()) },
                            )

                            OnboardingPermissionTile(
                                title = strings.permOverlayTitle,
                                description = strings.permOverlaySub,
                                granted = permissions.overlayGranted,
                                grantedCd = strings.grantedStatusCd,
                                pendingCd = strings.pendingStatusCd,
                                grantLabel = strings.grantAccessBtn,
                                icon = Icons.Rounded.Layers,
                                onClick = { context.startActivity(PermissionsChecker.overlaySettingsIntent(context)) },
                            )

                            OnboardingPermissionTile(
                                title = strings.permNotifTitle,
                                description = strings.permNotifSub,
                                granted = permissions.notificationListenerGranted,
                                grantedCd = strings.grantedStatusCd,
                                pendingCd = strings.pendingStatusCd,
                                grantLabel = strings.grantAccessBtn,
                                icon = Icons.Rounded.NotificationsActive,
                                onClick = { context.startActivity(PermissionsChecker.notificationListenerSettingsIntent()) },
                            )

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OnboardingPermissionTile(
                                    title = strings.permPostNotifTitle,
                                    description = strings.permPostNotifSub,
                                    granted = permissions.postNotificationsGranted,
                                    grantedCd = strings.grantedStatusCd,
                                    pendingCd = strings.pendingStatusCd,
                                    grantLabel = strings.grantAccessBtn,
                                    icon = Icons.Rounded.NotificationsActive,
                                    onClick = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (step == 0) {
                    Button(
                        onClick = { step = 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_next_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                    ) {
                        Text(strings.nextSetupButton, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = {
                            onCompleteWithPreset?.invoke(permissions.anyOverlayReady, selectedPreset)
                                ?: onComplete(permissions.anyOverlayReady)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_finish_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (permissions.corePermissionsReady) accent else NothingWhite,
                            contentColor = if (permissions.corePermissionsReady && accent != NothingWhite) NothingWhite else NothingObsidian,
                        ),
                    ) {
                        Text(
                            text = if (permissions.anyOverlayReady) strings.step3FinishReady else strings.step3FinishPartial,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { step = 0 },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = backLabel,
                                tint = NothingWhite,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(backLabel, color = NothingWhite)
                        }
                        TextButton(
                            onClick = {
                                onCompleteWithPreset?.invoke(false, selectedPreset)
                                    ?: onComplete(false)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = strings.skipPermissionsLater,
                                color = NothingGrayLight,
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

@Composable
private fun FeatureBullet(index: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = DotoFontFamily,
                color = LocalIslandAccent.current,
            ),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
            Text(body, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
        }
    }
}

@Composable
private fun OnboardingPermissionTile(
    title: String,
    description: String,
    granted: Boolean,
    grantedCd: String,
    pendingCd: String,
    grantLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    NothingCard(
        containerColor = if (granted) NothingCharcoal else NothingSurfaceElevated,
        borderColor = if (granted) NothingEmerald.copy(alpha = 0.6f) else NothingBorder,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (granted) NothingEmerald.copy(alpha = 0.16f) else NothingCharcoal),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) NothingEmerald else NothingWhite,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                Text(description, style = MaterialTheme.typography.bodySmall, color = NothingGrayLight)
            }
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (granted) grantedCd else pendingCd,
                tint = if (granted) NothingEmerald else NothingGrayLight.copy(alpha = 0.72f),
            )
        }
        if (!granted) {
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NothingWhite.copy(alpha = 0.35f)),
            ) {
                Text(grantLabel, color = NothingWhite)
            }
        }
    }
}
