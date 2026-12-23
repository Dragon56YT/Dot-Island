package com.example.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.IslandState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

@Composable
internal fun ExpandedCallCard(
    event: IslandEvent.CallEvent,
    state: IslandState,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandActionCallbacks,
) {
    val strings = LocalAppStrings.current.island
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(NothingSurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Call, contentDescription = null, tint = NothingEmerald)
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = event.callerName,
                    style = MaterialTheme.typography.titleLarge.copy(color = NothingWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (event.isDemo) DemoChip()
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = event.appName,
                    style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                )
                LiveCallTimerText(
                    startedAtElapsedMs = event.startedAtElapsedMs,
                    isCallActive = event.callState == CallState.ACTIVE,
                    isScreenInteractive = state.isScreenInteractive,
                    color = NothingEmerald,
                )
            }
        }
        DotMatrixWaveform(
            amplitude = 0.85f,
            isActive = true,
            accentColor = NothingEmerald,
            enableAnimation = prefs.enableMicroInteractions && state.isScreenInteractive,
            modifier = Modifier.size(width = 48.dp, height = 26.dp),
        )
    }

    if (event.callState == CallState.ACTIVE) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IslandPillActionButton(
                label = if (event.isMicMuted) strings.callUnmuteBtn else strings.callMuteBtn,
                icon = if (event.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                backgroundColor = if (event.isMicMuted) accentColor else NothingSurfaceElevated,
                contentColor = if (event.isMicMuted && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier
                    .weight(1f)
                    .testTag("call_mute_button"),
                onClick = callbacks::onToggleCallMute,
            )
            IslandPillActionButton(
                label = strings.callSpeakerBtn,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                backgroundColor = if (event.isSpeakerOn) accentColor else NothingSurfaceElevated,
                contentColor = if (event.isSpeakerOn && accentColor == NothingWhite) NothingObsidian else NothingWhite,
                modifier = Modifier
                    .weight(1f)
                    .testTag("call_speaker_button"),
                onClick = callbacks::onToggleCallSpeaker,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (event.callState == CallState.RINGING) {
            IslandPillActionButton(
                label = strings.callAnswerLabel,
                icon = Icons.Rounded.Call,
                backgroundColor = NothingEmerald,
                contentColor = NothingObsidian,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onCallAnswer(event) },
            )
        } else {
            IslandPillActionButton(
                label = strings.callOpenLabel,
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                backgroundColor = NothingSurfaceElevated,
                contentColor = NothingWhite,
                modifier = Modifier.weight(1f),
                onClick = { callbacks.onOpenEventApp(event) },
            )
        }
        IslandPillActionButton(
            label = if (event.callState == CallState.RINGING) strings.callDeclineLabel else strings.callEndLabel,
            icon = Icons.Rounded.CallEnd,
            backgroundColor = NothingRed,
            contentColor = NothingWhite,
            modifier = Modifier.weight(1f),
            onClick = { callbacks.onCallEnd(event) },
        )
    }
}
