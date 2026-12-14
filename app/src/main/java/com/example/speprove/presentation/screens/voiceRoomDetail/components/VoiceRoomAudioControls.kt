package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
    onLeave: () -> Unit
) {
    val leaving = state.leaveState == UiRequestState.Loading || state.closingRoom
    val connected = state.audio.status == VoiceRoomAudioStatus.CONNECTED && !leaving
    val microphoneBusy = state.microphoneState == UiRequestState.Loading || permissionPending
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
    ) {
        FilledTonalIconButton(
            onClick = onMicrophoneClick,
            enabled = connected && !microphoneBusy && (state.canUseMicrophone || state.audio.microphoneEnabled),
            modifier = Modifier.size(48.dp)
        ) {
            if (microphoneBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Icon(
                if (state.audio.microphoneEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                contentDescription = stringResource(if (state.audio.microphoneEnabled)
                    R.string.voice_room_mic_off else R.string.voice_room_mic_on)
            )
        }
        FilledTonalIconButton(onClick = onAudioClick, enabled = connected, modifier = Modifier.size(48.dp)) {
            Icon(
                if (state.audio.roomAudioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringResource(if (state.audio.roomAudioMuted)
                    R.string.voice_room_audio_on else R.string.voice_room_audio_off)
            )
        }
        FilledTonalIconButton(
            onClick = onLeave, enabled = !leaving,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = colors.error, contentColor = colors.onError
            )
        ) {
            Icon(Icons.Default.CallEnd, contentDescription = stringResource(
                if (leaving) R.string.voice_room_leaving else R.string.voice_room_exit_title))
        }
    }
}
