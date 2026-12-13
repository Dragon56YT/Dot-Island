package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InternalTimerEngine
import com.example.core.system.RecorderSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import java.io.File

/**
 * Reusable dot-matrix voice recordings manager shared between the Floating Island Full Panel
 * and LabToolsScreen.
 */
@Composable
fun RecordingsHistoryCard(
    snapshot: RecorderSnapshot,
    accentColor: Color,
    onToggleRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onTogglePlayback: (File) -> Unit,
    onShare: (File) -> Unit,
    onDelete: (File) -> Unit,
    modifier: Modifier = Modifier,
    maxVisibleItems: Int = 4,
    compactHeader: Boolean = false,
    showRecordAction: Boolean = true,
) {
    val appStrings = LocalAppStrings.current
    val islandStrings = appStrings.island
    val labStrings = appStrings.lab

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recordings_history_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (snapshot.isRecording) NothingRed else accentColor,
                    modifier = Modifier.size(if (compactHeader) 14.dp else 18.dp),
                )
                Text(
                    text = islandStrings.recsHeader,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compactHeader) 9.sp else 11.sp,
                        color = NothingGrayLight,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            if (showRecordAction) {
                if (snapshot.isRecording) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NothingRed,
                        onClick = onStopRecord,
                        modifier = Modifier.testTag("recs_stop_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = islandStrings.recsStopBtn,
                                tint = NothingWhite,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${islandStrings.recsStopBtn} ${InternalTimerEngine.formatDuration(snapshot.elapsedMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NothingWhite,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.6f)),
                        onClick = onToggleRecord,
                        modifier = Modifier.testTag("recs_record_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = islandStrings.recsRecordBtn,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = islandStrings.recsRecordBtn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
        }

        if (snapshot.isRecording && compactHeader) {
            DotMatrixWaveform(
                amplitude = snapshot.amplitude,
                isActive = !snapshot.isPaused,
                accentColor = NothingRed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
            )
        }

        if (snapshot.savedFiles.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NothingSurfaceElevated.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recordings_history_empty"),
            ) {
                Text(
                    text = islandStrings.recsEmpty,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compactHeader) 10.sp else 12.sp,
                        color = NothingGrayLight,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                snapshot.savedFiles.take(maxVisibleItems).forEach { entry ->
                    val isPlaying = snapshot.playingFilePath == entry.file.absolutePath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NothingSurfaceElevated)
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("rec_item_${entry.displayName}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (compactHeader) JetBrainsMonoFontFamily else DotoFontFamily,
                                    fontSize = if (compactHeader) 10.sp else 12.sp,
                                    color = if (isPlaying) accentColor else NothingWhite,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = labStrings.recSizeFmt(entry.sizeKb),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compactHeader) 8.sp else 10.sp,
                                    color = NothingGrayLight,
                                ),
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = { onTogglePlayback(entry.file) },
                            modifier = Modifier
                                .size(if (compactHeader) 36.dp else 48.dp)
                                .testTag("rec_play_${entry.displayName}"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = "${if (isPlaying) labStrings.stopCd else labStrings.playCd} ${entry.displayName}",
                                tint = if (isPlaying) NothingRed else accentColor,
                                modifier = Modifier.size(if (compactHeader) 16.dp else 20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onShare(entry.file) },
                            modifier = Modifier
                                .size(if (compactHeader) 36.dp else 48.dp)
                                .testTag("rec_share_${entry.displayName}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "${islandStrings.recsShareCd} ${entry.displayName}",
                                tint = NothingWhite,
                                modifier = Modifier.size(if (compactHeader) 15.dp else 18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onDelete(entry.file) },
                            modifier = Modifier
                                .size(if (compactHeader) 36.dp else 48.dp)
                                .testTag("rec_delete_${entry.displayName}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "${labStrings.deleteCd} ${entry.displayName}",
                                tint = NothingGrayLight,
                                modifier = Modifier.size(if (compactHeader) 15.dp else 18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
