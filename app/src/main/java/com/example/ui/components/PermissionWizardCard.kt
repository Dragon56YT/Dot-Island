package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.system.PermissionStatusSnapshot
import com.example.ui.i18n.SystemStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
fun PermissionWizardCard(
    permissions: PermissionStatusSnapshot,
    islandEnabled: Boolean,
    strings: SystemStrings,
    onOpenAppInfo: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onActivateIsland: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalIslandAccent.current
    val step1Done = permissions.notificationListenerGranted ||
        permissions.accessibilityGranted ||
        permissions.overlayGranted
    val step2Done = permissions.notificationListenerGranted
    val step3Done = permissions.anyOverlayReady
    val step4Done = islandEnabled && permissions.anyOverlayReady
    val doneCount = listOf(step1Done, step2Done, step3Done, step4Done).count { it }
    val allDone = doneCount == 4

    NothingCard(
        modifier = modifier.testTag("permission_wizard_card"),
        containerColor = NothingSurfaceElevated,
        borderColor = if (allDone) NothingEmerald.copy(alpha = 0.65f) else accent.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.wizardTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DotoFontFamily,
                        color = NothingWhite,
                    ),
                )
                Text(
                    text = strings.wizardSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (allDone) NothingEmerald.copy(alpha = 0.16f) else accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, if (allDone) NothingEmerald else accent),
            ) {
                Text(
                    text = strings.wizardStepFmt(doneCount, 4),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (allDone) NothingEmerald else accent,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        LinearProgressIndicator(
            progress = { doneCount / 4f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = if (allDone) NothingEmerald else accent,
            trackColor = NothingCharcoal,
        )

        WizardStepRow(
            stepNumber = 1,
            icon = Icons.Rounded.LockOpen,
            title = strings.wizardStep1Title,
            description = strings.wizardStep1Desc,
            completed = step1Done,
            actionLabel = strings.wizardStep1Btn,
            buttonTag = "wizard_step1_btn",
            onAction = onOpenAppInfo,
        )

        WizardStepRow(
            stepNumber = 2,
            icon = Icons.Rounded.NotificationsActive,
            title = strings.wizardStep2Title,
            description = strings.wizardStep2Desc,
            completed = step2Done,
            actionLabel = strings.permNotifBtn,
            buttonTag = "wizard_step2_btn",
            onAction = onOpenNotifications,
        )

        WizardStepRow(
            stepNumber = 3,
            icon = Icons.Rounded.AccessibilityNew,
            title = strings.wizardStep3Title,
            description = strings.wizardStep3Desc,
            completed = step3Done,
            actionLabel = if (!permissions.accessibilityGranted) strings.permA11yBtn else strings.permOverlayBtn,
            secondaryActionLabel = if (!permissions.accessibilityGranted && !permissions.overlayGranted) strings.permOverlayBtn else null,
            buttonTag = "wizard_step3_btn",
            onAction = if (!permissions.accessibilityGranted) onOpenAccessibility else onOpenOverlay,
            onSecondaryAction = if (!permissions.accessibilityGranted && !permissions.overlayGranted) onOpenOverlay else null,
        )

        WizardStepRow(
            stepNumber = 4,
            icon = Icons.Rounded.PowerSettingsNew,
            title = strings.wizardStep4Title,
            description = strings.wizardStep4Desc,
            completed = step4Done,
            actionLabel = strings.wizardActivateBtn,
            buttonTag = "wizard_activate_button",
            isPrimaryCta = true,
            ctaEnabled = permissions.anyOverlayReady && !step4Done,
            onAction = onActivateIsland,
        )

        if (allDone) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_done_banner"),
                shape = RoundedCornerShape(14.dp),
                color = NothingEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = NothingEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = strings.wizardDoneBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = NothingEmerald,
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardStepRow(
    stepNumber: Int,
    icon: ImageVector,
    title: String,
    description: String,
    completed: Boolean,
    actionLabel: String,
    buttonTag: String,
    onAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    isPrimaryCta: Boolean = false,
    ctaEnabled: Boolean = true,
) {
    val accent = LocalIslandAccent.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NothingCharcoal,
        border = BorderStroke(1.dp, if (completed) NothingEmerald.copy(alpha = 0.45f) else NothingBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (completed) NothingEmerald.copy(alpha = 0.16f) else accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (completed) NothingEmerald else accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "0$stepNumber · $title",
                        style = MaterialTheme.typography.labelLarge,
                        color = NothingWhite,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                }
                Icon(
                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (completed) NothingEmerald else NothingGrayLight,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (!completed) {
                if (isPrimaryCta) {
                    Button(
                        onClick = onAction,
                        enabled = ctaEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(buttonTag),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                    ) {
                        Text(actionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onAction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(buttonTag),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        ) {
                            Text(actionLabel, color = NothingWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (secondaryActionLabel != null && onSecondaryAction != null) {
                            Spacer(modifier = Modifier.width(2.dp))
                            OutlinedButton(
                                onClick = onSecondaryAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, NothingBorder),
                            ) {
                                Text(secondaryActionLabel, color = NothingGrayLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
