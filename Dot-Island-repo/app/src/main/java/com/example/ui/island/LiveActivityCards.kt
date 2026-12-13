package com.example.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.domain.model.LiveActivityKind
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

fun liveActivityIcon(kind: LiveActivityKind): ImageVector = when (kind) {
    LiveActivityKind.SPORTS -> Icons.Rounded.SportsSoccer
    LiveActivityKind.DELIVERY -> Icons.Rounded.LocalShipping
    LiveActivityKind.FLIGHT -> Icons.Rounded.FlightTakeoff
}

@Composable
fun RowScope.LiveActivityAutoExpandedRow(
    event: IslandEvent.LiveActivityEvent,
    state: IslandState,
    accentColor: Color,
) {
    val lang = LocalAppStrings.current.language
    val badgeColor = when (event.kind) {
        LiveActivityKind.SPORTS -> NothingEmerald
        LiveActivityKind.DELIVERY -> accentColor
        LiveActivityKind.FLIGHT -> accentColor
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(NothingSurfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = liveActivityIcon(event.kind),
            contentDescription = event.kind.label(lang),
            tint = badgeColor,
            modifier = Modifier.size(21.dp),
        )
    }

    Column(
        modifier = Modifier
            .weight(1f)
            .testTag("live_activity_auto_card"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.20f),
            ) {
                Text(
                    text = event.secondaryTag.ifBlank { event.statusBadge },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (event.isDemo) DemoChip()
        }
        Text(
            text = event.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val hasProgress = event.progress != null ||
            event.progressSegments.isNotEmpty() ||
            event.progressPoints.isNotEmpty() ||
            event.isIndeterminateProgress
        if (hasProgress) {
            if (event.progressSegments.isNotEmpty() || event.progressPoints.isNotEmpty() || event.isIndeterminateProgress) {
                DotMatrixSegmentedProgressBar(
                    progress = event.progress,
                    segments = event.progressSegments,
                    points = event.progressPoints,
                    isIndeterminate = event.isIndeterminateProgress,
                    accentColor = badgeColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                )
            } else {
                event.progress?.let { prog ->
                    DotMatrixProgressBar(
                        progress = prog,
                        accentColor = badgeColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                }
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = event.primaryMetric,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = DotoFontFamily,
                color = badgeColor,
                fontSize = 18.sp,
            ),
            maxLines = 1,
        )
        if (event.kind == LiveActivityKind.SPORTS) {
            DotMatrixLedPulse(
                color = NothingEmerald,
                isPulsing = state.isScreenInteractive,
                showHalo = false,
                modifier = Modifier.size(10.dp),
            )
        }
    }
}

@Composable
fun LiveActivityInteractiveCard(
    event: IslandEvent.LiveActivityEvent,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.island
    val badgeColor = when (event.kind) {
        LiveActivityKind.SPORTS -> NothingEmerald
        LiveActivityKind.DELIVERY -> accentColor
        LiveActivityKind.FLIGHT -> accentColor
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_activity_interactive_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = NothingSurfaceElevated,
                    border = BorderStroke(1.dp, NothingBorder),
                ) {
                    Icon(
                        imageVector = liveActivityIcon(event.kind),
                        contentDescription = event.kind.label(lang),
                        tint = badgeColor,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = event.appName.ifBlank { event.kind.label(lang) }.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = badgeColor,
                            ),
                            maxLines = 1,
                        )
                        if (event.isDemo) DemoChip()
                    }
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = event.statusBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (event.kind == LiveActivityKind.SPORTS &&
            event.teamAName.isNotBlank() &&
            event.teamBName.isNotBlank()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NothingSurfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, NothingBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = event.teamAName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = NothingWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${event.teamAScore} - ${event.teamBScore}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingEmerald,
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Text(
                        text = event.teamBName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = NothingWhite,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Text(
            text = event.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        val hasProgress = event.progress != null ||
            event.progressSegments.isNotEmpty() ||
            event.progressPoints.isNotEmpty() ||
            event.isIndeterminateProgress
        if (hasProgress) {
            if (event.progressSegments.isNotEmpty() || event.progressPoints.isNotEmpty() || event.isIndeterminateProgress) {
                DotMatrixSegmentedProgressBar(
                    progress = event.progress,
                    segments = event.progressSegments,
                    points = event.progressPoints,
                    isIndeterminate = event.isIndeterminateProgress,
                    accentColor = badgeColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .testTag("live_activity_segmented_progress"),
                )
            } else {
                event.progress?.let { prog ->
                    DotMatrixProgressBar(
                        progress = prog,
                        accentColor = badgeColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IslandPillActionButton(
                label = strings.liveOpenBtn,
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                backgroundColor = accentColor,
                contentColor = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onOpenEventApp(event) },
            )
            IslandPillActionButton(
                label = strings.liveHideBtn,
                icon = Icons.Rounded.Close,
                backgroundColor = NothingCharcoal,
                contentColor = NothingWhite,
                modifier = Modifier.weight(0.9f),
                onClick = { callbacks.onDismissEvent(event.id) },
            )
        }
    }
}
