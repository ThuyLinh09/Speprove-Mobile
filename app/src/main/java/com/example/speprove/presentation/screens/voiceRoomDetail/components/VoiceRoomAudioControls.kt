package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioStatus
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun VoiceRoomAudioControls(
    state: VoiceRoomDetailUiState,
    permissionPending: Boolean,
    onMicrophoneClick: () -> Unit,
    onAudioClick: () -> Unit,
    onLeave: () -> Unit,
    compact: Boolean = false
) {
    val leaving = state.leaveState == UiRequestState.Loading || state.closingRoom
    val connected = state.audio.status == VoiceRoomAudioStatus.CONNECTED && !leaving
    val microphoneBusy = state.microphoneState == UiRequestState.Loading || permissionPending
    Surface(tonalElevation = 3.dp) {
        if (compact) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                FilledTonalIconButton(onClick = onMicrophoneClick,
                    enabled = connected && !microphoneBusy && (state.canUseMicrophone || state.audio.microphoneEnabled)) {
                    if (microphoneBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(if (state.audio.microphoneEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = stringResource(if (state.audio.microphoneEnabled)
                            R.string.voice_room_mic_off else R.string.voice_room_mic_on))
                }
                FilledTonalIconButton(onClick = onAudioClick, enabled = connected) {
                    Icon(if (state.audio.roomAudioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(if (state.audio.roomAudioMuted)
                            R.string.voice_room_audio_on else R.string.voice_room_audio_off))
                }
                FilledTonalIconButton(onClick = onLeave, enabled = !leaving,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer)) {
                    Icon(Icons.Default.CallEnd, contentDescription = stringResource(R.string.voice_room_leave))
                }
            }
        } else Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onMicrophoneClick,
                    enabled = connected && !microphoneBusy && (state.canUseMicrophone || state.audio.microphoneEnabled),
                    modifier = Modifier.weight(1f)) {
                    if (microphoneBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(if (state.audio.microphoneEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(if (state.audio.microphoneEnabled) R.string.voice_room_mic_off else R.string.voice_room_mic_on),
                        modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = onAudioClick, enabled = connected, modifier = Modifier.weight(1f)) {
                    Icon(if (state.audio.roomAudioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(if (state.audio.roomAudioMuted) R.string.voice_room_audio_on else R.string.voice_room_audio_off),
                        modifier = Modifier.padding(start = 6.dp))
                }
            }
            Button(onClick = onLeave, enabled = !leaving, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError)) {
                Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(if (leaving) R.string.voice_room_leaving else R.string.voice_room_leave),
                    modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
