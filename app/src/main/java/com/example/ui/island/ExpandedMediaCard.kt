package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.core.system.LyricsParser
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun ExpandedMediaCard(
    event: IslandEvent.MediaEvent,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
    forceFullVisualizer: Boolean,
    visualizerBandsFlow: StateFlow<List<Float>>?,
    mediaExpandMode: Int,
    onChangeMediaExpandMode: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current.island
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlbumArtThumb(event.albumArt, accentColor, size = 54.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleLarge.copy(color = NothingWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
                )
                if (event.isDemo) DemoChip()
            }
            Text(
                text = event.artist,
                style = MaterialTheme.typography.bodyMedium.copy(color = NothingGrayLight),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive),
            )
            if (event.lyricsLines.isNotEmpty()) {
                val win = remember(event.lyricsLines, event.positionMs, event.hasSyncedLyrics) {
                    LyricsParser.windowAroundPosition(
                        lines = event.lyricsLines,
                        positionMs = event.positionMs,
                        hasSyncedTimestamps = event.hasSyncedLyrics,
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.testTag("media_lyrics_window"),
                ) {
                    win.previousLine?.let { prev ->
                        Text(
                            text = prev,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NothingGrayLight.copy(alpha = 0.55f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    win.currentLine?.let { cur ->
                        Text(
                            text = "♪ $cur",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accentColor,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive)
                                .testTag("media_lyrics_line"),
                        )
                    }
                    win.nextLine?.let { nxt ->
                        Text(
                            text = nxt,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NothingGrayLight.copy(alpha = 0.65f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else if (!event.lyricsLine.isNullOrBlank()) {
                Text(
                    text = "♪ ${event.lyricsLine}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accentColor,
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .conditionalMarquee(prefs.enableMarqueeText && state.isScreenInteractive)
                        .testTag("media_lyrics_line"),
                )
            }
        }
        CapsuleAudioVisualizer(
            isPlaying = event.isPlaying,
            accentColor = accentColor,
            style = prefs.visualizerStyle,
            enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
            useRealAudio = prefs.enableRealAudioVisualizer || forceFullVisualizer,
            fallbackBands = state.audioVisualizerBands,
            visualizerBandsFlow = visualizerBandsFlow,
            modifier = Modifier.size(
                width = if (forceFullVisualizer) 36.dp else 28.dp,
                height = if (forceFullVisualizer) 28.dp else 22.dp,
            ),
        )
    }

    val showOutputChip = prefs.showBluetoothAudioBattery && event.outputDeviceName != null
    val showQueueChip = event.queueCount > 0 || !event.queueTitle.isNullOrBlank()
    val hasFullLyrics = !event.fullLyricsText.isNullOrBlank() || event.lyricsLines.isNotEmpty()
    val hasHistory = state.mediaHistory.isNotEmpty()
    if (showOutputChip || showQueueChip || hasFullLyrics || hasHistory || event.title.isNotBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showOutputChip) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { callbacks.onOpenMediaOutputSwitcher() }
                        .testTag("media_output_switcher_chip"),
                    shape = RoundedCornerShape(50),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(0.8.dp, NothingBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = strings.audioOutputCd,
                            tint = accentColor,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = buildString {
                                append(event.outputDeviceName)
                                event.outputBatteryPercent?.let { append(" · $it%") }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NothingWhite,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (showQueueChip) {
                val queueLabel = when {
                    !event.queueTitle.isNullOrBlank() && event.queueCount > 0 ->
                        "${event.queueTitle} (${event.queueCount})"
                    event.queueCount > 0 -> strings.mediaQueueBadge(event.queueCount)
                    else -> event.queueTitle.orEmpty()
                }
                Surface(
                    modifier = Modifier.testTag("media_queue_badge"),
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = queueLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = accentColor,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            if (hasFullLyrics) {
                val selected = mediaExpandMode == 1
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onChangeMediaExpandMode(if (selected) 0 else 1) }
                        .testTag("media_lyrics_toggle_chip"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accentColor else NothingSurfaceElevated,
                    border = BorderStroke(0.8.dp, if (selected) accentColor else NothingBorder),
                ) {
                    Text(
                        text = if (selected) strings.lyricsCollapseBtn else strings.lyricsExpandBtn,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            if (event.title.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { callbacks.onSearchLyrics(event.title, event.artist) }
                        .testTag("media_search_lyrics_chip"),
                    shape = RoundedCornerShape(50),
                    color = NothingSurfaceElevated,
                    border = BorderStroke(0.8.dp, NothingBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = strings.lyricsSearchBtn,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = NothingWhite,
                            ),
                        )
                    }
                }
            }
            if (hasHistory) {
                val selected = mediaExpandMode == 2
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onChangeMediaExpandMode(if (selected) 0 else 2) }
                        .testTag("media_history_toggle_chip"),
                    shape = RoundedCornerShape(50),
                    color = if (selected) accentColor else NothingSurfaceElevated,
                    border = BorderStroke(0.8.dp, if (selected) accentColor else NothingBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = if (selected && accentColor == NothingWhite) NothingObsidian else accentColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${strings.mediaHistoryBtn} (${state.mediaHistory.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = if (selected && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                            ),
                        )
                    }
                }
            }
        }
    }

    if (mediaExpandMode == 1 && hasFullLyrics) {
        val lyricsText = event.fullLyricsText ?: event.lyricsLines.joinToString("\n") { it.text }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .testTag("media_full_lyrics_panel"),
            shape = RoundedCornerShape(12.dp),
            color = NothingSurfaceElevated.copy(alpha = 0.85f),
            border = BorderStroke(0.8.dp, NothingBorder),
        ) {
            Text(
                text = lyricsText,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NothingWhite,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    } else if (mediaExpandMode == 2 && hasHistory) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .testTag("media_history_panel"),
            shape = RoundedCornerShape(12.dp),
            color = NothingSurfaceElevated.copy(alpha = 0.85f),
            border = BorderStroke(0.8.dp, NothingBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = strings.mediaHistoryHeader,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = accentColor,
                    ),
                )
                state.mediaHistory.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                callbacks.onOpenEventApp(event)
                                onChangeMediaExpandMode(0)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (entry.artist.isNotBlank()) "${entry.title} • ${entry.artist}" else entry.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NothingWhite,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    val progress = if (event.durationMs > 0L) {
        (event.positionMs.toFloat() / event.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DotMatrixProgressBar(
            progress = progress,
            accentColor = accentColor,
            onSeek = callbacks::onMediaSeekFraction,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = InternalTimerEngine.formatDuration(event.positionMs),
                style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
            )
            Text(
                text = InternalTimerEngine.formatDuration(event.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(color = NothingGrayLight),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IslandRoundControlButton(
            icon = if (event.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (event.isFavorite) strings.mediaUnfavoriteCd else strings.mediaFavoriteCd,
            containerColor = if (event.isFavorite) accentColor.copy(alpha = 0.2f) else NothingSurfaceElevated,
            iconTint = if (event.isFavorite) accentColor else NothingWhite,
            modifier = Modifier.testTag("media_favorite_button"),
            onClick = callbacks::onMediaToggleFavorite,
        )
        IslandRoundControlButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = strings.prevCd,
            onClick = callbacks::onMediaPrevious,
        )
        IslandRoundControlButton(
            icon = if (event.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (event.isPlaying) strings.pauseCd else strings.playCd,
            containerColor = accentColor,
            iconTint = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
            onClick = callbacks::onMediaPlayPause,
        )
        IslandRoundControlButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = strings.nextCd,
            onClick = callbacks::onMediaNext,
        )
        IslandRoundControlButton(
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = strings.openAppCd,
            onClick = { callbacks.onOpenEventApp(event) },
        )
    }
}
