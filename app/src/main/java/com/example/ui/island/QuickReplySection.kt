package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

/**
 * Respuestas rápidas (1 toque + entrada de texto inline con IME en la isla) para mensajería.
 * Se oculta estrictamente si el dispositivo está bloqueado con privacidad activa.
 */
@Composable
fun QuickReplySection(
    event: IslandEvent.NotificationEvent,
    prefs: IslandPreferences,
    accentColor: Color,
    redactLockscreen: Boolean,
    onSendQuickReply: (String) -> Boolean,
    onInlineFocusChanged: (Boolean) -> Unit,
    onStartVoiceReply: (() -> Unit)? = null,
) {
    if (redactLockscreen || !prefs.enableQuickReplies) return
    val supportsReply = event.replyAction != null || event.isMessaging || event.isDemo
    if (!supportsReply) return

    var showTextField by remember(event.id) { mutableStateOf(false) }
    var draftText by remember(event.id) { mutableStateOf("") }
    val strings = LocalAppStrings.current.island

    DisposableEffect(event.id, showTextField) {
        onInlineFocusChanged(showTextField)
        onDispose {
            onInlineFocusChanged(false)
        }
    }

    if (event.replySentPreview != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_reply_sent_banner"),
            shape = RoundedCornerShape(14.dp),
            color = NothingEmerald.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, NothingEmerald.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = NothingEmerald,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = strings.notifReplySent(event.replySentPreview),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = NothingEmerald,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val chipSuggestions = remember(event.id, event.replyAction, prefs.quickReplyPresets) {
        val remoteChoices = event.replyAction?.choices.orEmpty()
        (remoteChoices + prefs.quickReplyPresets)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showTextField) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(NothingObsidian)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    singleLine = true,
                    cursorBrush = SolidColor(accentColor),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = NothingWhite),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (onSendQuickReply(draftText)) {
                                draftText = ""
                                showTextField = false
                            }
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_reply_input"),
                    decorationBox = { inner ->
                        if (draftText.isEmpty()) {
                            Text(
                                text = strings.notifReplyPlaceholder,
                                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                                maxLines = 1,
                            )
                        }
                        inner()
                    },
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable {
                            if (onSendQuickReply(draftText)) {
                                draftText = ""
                                showTextField = false
                            }
                        }
                        .testTag("quick_reply_send_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.notifSendCd,
                        tint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(NothingCharcoal)
                        .clickable { showTextField = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.cancelReplyCd,
                        tint = NothingGrayLight,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { showTextField = true }
                        .testTag("quick_reply_open_input"),
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = strings.notifReplyChip,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = NothingWhite,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
                if (prefs.enableVoiceQuickReply && onStartVoiceReply != null) {
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onStartVoiceReply)
                            .testTag("quick_reply_voice_button"),
                        shape = CircleShape,
                        color = NothingSurfaceElevated,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = strings.notifVoiceCd,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                chipSuggestions.forEachIndexed { idx, chip ->
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSendQuickReply(chip) }
                            .testTag("quick_reply_chip_$idx"),
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    color = NothingWhite,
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
