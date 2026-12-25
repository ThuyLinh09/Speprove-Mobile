package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomAudioClip
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState

@Composable
internal fun RoomStudyAudioButton(
    clip: RoomAudioClip,
    state: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    label: String = stringResource(R.string.voice_room_listen_question)
) {
    val status = state.playback.takeIf { state.clip == clip }
    val stop = stringResource(R.string.voice_room_stop_sample)
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = { onAudio(clip) }, enabled = clip.questionId.isNotBlank()) {
        when (status) {
            UiRequestState.Loading -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp).semantics { contentDescription = stop },
                strokeWidth = 2.dp
            )
            UiRequestState.Success -> Icon(Icons.Rounded.Stop, stop, tint = colors.primary)
            is UiRequestState.Error -> Icon(Icons.Rounded.Refresh, stringResource(R.string.retry), tint = colors.error)
            else -> Icon(Icons.AutoMirrored.Rounded.VolumeUp, label, tint = colors.primary)
        }
    }
}

@Composable
internal fun RoomStudyAudioError(clip: RoomAudioClip, state: RoomStudyState) {
    if (state.clip == clip && state.playback is UiRequestState.Error) {
        val message = when (val error = state.playback.exception) {
            AppException.InvalidServerResponse, AppException.Unknow -> R.string.practice_audio_playback_error
            else -> ErrorMessageProvider.get(error)
        }
        Text(
            stringResource(message),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
