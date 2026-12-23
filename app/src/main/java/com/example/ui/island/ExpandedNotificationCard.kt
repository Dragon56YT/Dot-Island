package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.DismissSwipeBehavior
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
internal fun ExpandedNotificationCard(
    event: IslandEvent.NotificationEvent,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    val redactLockscreen = state.isDeviceLocked && prefs.privacyMaskOnLockscreen
    val showGroupBadge = !redactLockscreen && prefs.enableSmartNotifGrouping && event.groupedCount > 1
    val otpCode = if (!redactLockscreen && prefs.enableOtpDetector) event.detectedOtpCode else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (redactLockscreen) {
                    Modifier
                } else {
                    Modifier.clickable { callbacks.onOpenEventApp(event) }
                },
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val iconBmp = event.appIcon?.takeIf { !it.isRecycled }
        if (iconBmp != null) {
            Image(
                bitmap = iconBmp.asImageBitmap(),
                contentDescription = event.appName,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (redactLockscreen) event.appName else event.sender,
                    style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (event.isEssential) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NothingRed.copy(alpha = 0.24f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("notif_vip_badge"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = strings.essentialNotifCd,
                                tint = NothingRed,
                                modifier = Modifier.size(9.dp),
                            )
                            Text(
                                text = "VIP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = NothingRed,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
                if (event.isBurstSuppressed && event.burstCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NothingSurfaceElevated)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("notif_burst_badge"),
                    ) {
                        Text(
                            text = strings.burstSilencedExpanded(event.burstCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                color = NothingGrayLight,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                } else if (showGroupBadge) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.22f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("notif_grouped_badge"),
                    ) {
                        Text(
                            text = strings.notifGroupLabel(event.groupedCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
                if (redactLockscreen || prefs.privacyMaskNotifications) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.notifProtectedHint,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (event.isDemo) DemoChip()
            }
            Text(
                text = when {
                    redactLockscreen -> strings.lockscreenPrivateTag
                    event.isLocallySuppressed -> "${event.appName.uppercase()} • ${strings.islandOnlyTag}"
                    else -> event.appName.uppercase()
                },
                style = MaterialTheme.typography.labelSmall.copy(color = accentColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!event.isDemo && !redactLockscreen) {
            IslandRoundControlButton(
                icon = Icons.Rounded.NotificationsOff,
                contentDescription = "${strings.muteAppCd}: ${event.appName}",
                size = 34.dp,
                onClick = { callbacks.onMuteNotificationApp(event.packageName) },
            )
        }
    }

    val displayBody = when {
        redactLockscreen -> strings.notifProtectedSub
        showGroupBadge && event.groupedMessages.isNotEmpty() ->
            event.groupedMessages.takeLast(2).joinToString(" • ")
        else -> event.message.ifBlank { strings.newNotifFallback }
    }
    Text(
        text = displayBody,
        style = MaterialTheme.typography.bodyMedium.copy(color = NothingWhite.copy(alpha = 0.9f)),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )

    if (otpCode != null) {
        IslandPillActionButton(
            label = strings.notifCopyOtp(otpCode),
            icon = Icons.Rounded.ContentCopy,
            backgroundColor = accentColor,
            contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("otp_copy_button"),
            onClick = { callbacks.onCopyOtpCode(event) },
        )
    }

    QuickReplySection(
        event = event,
        prefs = prefs,
        accentColor = accentColor,
        redactLockscreen = redactLockscreen,
        onSendQuickReply = { replyText -> callbacks.onSendQuickReply(event, replyText) },
        onInlineFocusChanged = callbacks::onInlineReplyFocusChanged,
        onStartVoiceReply = { callbacks.onStartVoiceQuickReply(event) },
    )

    if (redactLockscreen) {
        IslandPillActionButton(
            label = strings.collapseLabel,
            icon = Icons.Rounded.Lock,
            backgroundColor = NothingCharcoal,
            contentColor = NothingWhite,
            modifier = Modifier.fillMaxWidth(),
            onClick = callbacks::onCollapse,
        )
    } else {
        val dismissLabel = if (prefs.dismissSwipeBehavior == DismissSwipeBehavior.SNOOZE_10M) {
            strings.snoozeCd
        } else {
            strings.closeCd
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (event.actions.size >= 2) {
                event.actions.take(2).forEach { act ->
                    IslandPillActionButton(
                        label = act.label,
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        backgroundColor = NothingSurfaceElevated,
                        contentColor = NothingWhite,
                        modifier = Modifier.weight(1f),
                        onClick = { callbacks.onTriggerNotificationAction(event.id, act) },
                    )
                }
            } else if (event.actions.size == 1) {
                val act = event.actions.first()
                IslandPillActionButton(
                    label = act.label,
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    backgroundColor = NothingSurfaceElevated,
                    contentColor = NothingWhite,
                    modifier = Modifier.weight(1f),
                    onClick = { callbacks.onTriggerNotificationAction(event.id, act) },
                )
                IslandPillActionButton(
                    label = strings.liveOpenBtn,
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    backgroundColor = accentColor,
                    contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                    modifier = Modifier.weight(0.85f),
                    onClick = { callbacks.onOpenEventApp(event) },
                )
            } else {
                IslandPillActionButton(
                    label = strings.liveOpenBtn,
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    backgroundColor = accentColor,
                    contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                    modifier = Modifier.weight(1f),
                    onClick = { callbacks.onOpenEventApp(event) },
                )
            }
            IslandPillActionButton(
                label = dismissLabel,
                icon = Icons.Rounded.Close,
                backgroundColor = NothingCharcoal,
                contentColor = NothingWhite,
                modifier = Modifier.weight(0.9f),
                onClick = { callbacks.onDismissEvent(event.id) },
            )
        }
    }
}
