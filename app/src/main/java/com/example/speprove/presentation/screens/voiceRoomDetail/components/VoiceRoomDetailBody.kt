package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.data.audio.VoiceRoomDisconnectReason
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.voiceRoom.VoiceRoomCard
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomHostAction

@Composable
internal fun VoiceRoomDetailBody(
    state: VoiceRoomDetailUiState,
    onRetry: () -> Unit,
    onRetryRoomSync: () -> Unit,
    onLeave: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onRoomSettings: () -> Unit,
    onHostAction: (VoiceRoomHostAction, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val room = state.room
        val audio = state.audio
        if (room == null) {
            Text(stringResource(R.string.voice_room_session_missing))
            Button(onClick = onLeave) { Text(stringResource(R.string.back)) }
            return@Column
        }
        VoiceRoomCard(room)
        if (state.isHost) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRoomSettings, enabled = state.canManageRoom, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.voice_room_settings))
                }
                TextButton(onClick = { onHostAction(VoiceRoomHostAction.CLOSE, null) },
                    enabled = state.canManageRoom, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.voice_room_close), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (state.hostBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.hostMessageRes?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodySmall,
                color = if (state.hostActionState is UiRequestState.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary)
        }
        room.welcomeMessage?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
        if (state.realtimeState is UiRequestState.Error || state.roomUpdateState is UiRequestState.Error) {
            ListStateMessage(
                message = stringResource(if (state.realtimeState is UiRequestState.Error)
                    R.string.voice_room_sync_offline else R.string.voice_room_update_failed),
                actionLabel = stringResource(R.string.retry), onAction = onRetryRoomSync
            )
        }
        Text(stringResource(when (audio.status) {
            VoiceRoomAudioStatus.IDLE, VoiceRoomAudioStatus.CONNECTING -> R.string.voice_room_connecting
            VoiceRoomAudioStatus.CONNECTED -> R.string.voice_room_connected
            VoiceRoomAudioStatus.RECONNECTING -> R.string.voice_room_reconnecting
            VoiceRoomAudioStatus.DISCONNECTED -> R.string.voice_room_disconnected
        }), style = MaterialTheme.typography.titleMedium)
        if (audio.status in listOf(VoiceRoomAudioStatus.IDLE, VoiceRoomAudioStatus.CONNECTING, VoiceRoomAudioStatus.RECONNECTING) &&
            state.leaveState != UiRequestState.Loading
        ) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (audio.status == VoiceRoomAudioStatus.DISCONNECTED) {
            val retryAllowed = audio.disconnectReason == VoiceRoomDisconnectReason.CONNECTION_FAILED ||
                audio.disconnectReason == VoiceRoomDisconnectReason.CONNECTION_LOST
            ListStateMessage(
                message = stringResource(when (audio.disconnectReason) {
                    VoiceRoomDisconnectReason.ROOM_CLOSED -> R.string.voice_room_closed
                    VoiceRoomDisconnectReason.REMOVED -> R.string.voice_room_removed
                    VoiceRoomDisconnectReason.DUPLICATE_IDENTITY -> R.string.voice_room_duplicate_connection
                    else -> R.string.voice_room_connection_failed
                }),
                isError = true,
                actionLabel = if (retryAllowed) stringResource(R.string.retry) else null,
                onAction = onRetry
            )
        }
        if (audio.status == VoiceRoomAudioStatus.CONNECTED) {
            Text(stringResource(R.string.voice_room_microphone_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!state.canUseMicrophone) Text(stringResource(R.string.voice_room_microphone_restricted),
                color = MaterialTheme.colorScheme.error)
            if (audio.playbackFailed) Text(stringResource(R.string.voice_room_playback_failed),
                color = MaterialTheme.colorScheme.error)
        }
        state.microphoneErrorRes?.let { message ->
            Text(stringResource(message), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
            if (onOpenSettings != null) {
                TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.voice_room_open_settings)) }
            }
        }
        if (audio.participants.isNotEmpty()) {
            Text(stringResource(R.string.voice_room_connected_count, audio.participants.size),
                style = MaterialTheme.typography.titleSmall)
            audio.participants.forEach { participant ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(if (participant.isSpeaking) Icons.Default.GraphicEq else if (participant.microphoneEnabled)
                        Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = stringResource(if (participant.isSpeaking) R.string.voice_room_speaking
                            else if (participant.microphoneEnabled) R.string.voice_room_mic_enabled else R.string.voice_room_mic_disabled),
                        tint = if (participant.isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp))
                    val name = participant.name.ifBlank { stringResource(R.string.voice_room_participant) }
                    Text(if (participant.isLocal) stringResource(R.string.voice_room_you, name) else name,
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    if (participant.id == room.host.id) Text(stringResource(R.string.voice_room_host),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (state.isHost && !participant.isLocal && participant.id != room.host.id && participant.id.isNotBlank()) {
                        VoiceRoomParticipantMenu(enabled = state.canManageRoom) { action -> onHostAction(action, participant.id) }
                    }
                }
            }
        }
    }
}
