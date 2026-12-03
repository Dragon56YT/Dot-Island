package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.domain.model.ClipVaultItem
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
fun ClipVaultPanelCard(
    items: List<ClipVaultItem>,
    accentColor: Color,
    redactLockscreen: Boolean,
    callbacks: IslandActionCallbacks,
    onDone: () -> Unit,
) {
    var noteDraft by remember { mutableStateOf("") }
    val strings = LocalAppStrings.current.island

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("clip_vault_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${strings.clipVaultHeader} (${items.size}/5)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = accentColor,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isNotEmpty() && !redactLockscreen) {
                    IslandRoundControlButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = strings.clipVaultClearCd,
                        size = 28.dp,
                        onClick = callbacks::onClearClipVault,
                    )
                }
                IslandRoundControlButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = strings.backCd,
                    size = 28.dp,
                    onClick = onDone,
                )
            }
        }

        if (redactLockscreen) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NothingSurfaceElevated,
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clip_vault_locked_notice"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.clipVaultLocked,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.clipVaultLocked,
                        style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    )
                }
            }
            return@Column
        }

        // Inline Quick Note composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = NothingSurfaceElevated,
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                BasicTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(120) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val trimmed = noteDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                callbacks.onAddQuickClipNote(trimmed)
                                noteDraft = ""
                            }
                        },
                    ),
                    cursorBrush = SolidColor(accentColor),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = NothingWhite),
                    decorationBox = { innerTextField ->
                        if (noteDraft.isEmpty()) {
                            Text(
                                text = strings.clipVaultNoteHint,
                                style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                            )
                        }
                        innerTextField()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("clip_vault_note_input"),
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val trimmed = noteDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            callbacks.onAddQuickClipNote(trimmed)
                            noteDraft = ""
                        }
                    }
                    .testTag("clip_vault_add_note_button"),
                shape = RoundedCornerShape(12.dp),
                color = accentColor,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.clipVaultAddCd,
                    tint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (items.isEmpty()) {
                Text(
                    text = strings.clipVaultEmpty,
                    style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                items.forEach { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { callbacks.onCopyClipItem(item) }
                            .testTag("clip_vault_item_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (item.isOtp) NothingEmerald.copy(alpha = 0.55f) else NothingBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = item.sourceLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 8.sp,
                                            color = if (item.isOtp) NothingEmerald else accentColor,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        maxLines = 1,
                                    )
                                    if (item.isOtp) {
                                        Text(
                                            text = strings.clipVaultOtpTag,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 8.sp,
                                                color = NothingEmerald,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                    }
                                }
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (item.isOtp) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                        color = NothingWhite,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.clipVaultCopyCd,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                            IconButton(
                                onClick = { callbacks.onDeleteClipItem(item.id) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clipVaultDeleteCd,
                                    tint = NothingGrayLight,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
