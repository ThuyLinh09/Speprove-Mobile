package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.VoiceRoomAudioParticipant
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.IntroductionText
import com.example.speprove.presentation.common.components.ProfileAvatar
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomMemberVM
import com.example.speprove.presentation.screens.voiceRoomDetail.avatarOf

@Composable
internal fun VoiceRoomMemberDialog(
    room: VoiceRoom,
    member: VoiceRoomAudioParticipant,
    onDismiss: () -> Unit,
    viewModel: VoiceRoomMemberVM = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(room.id, member.id) { viewModel.load(room.id, member.id) }
    val name = member.name.ifBlank { stringResource(R.string.voice_room_participant) }
    val requestState = if (state.memberId == member.id) state.requestState else UiRequestState.Loading
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = VoiceRoomDialogModifier,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatar(name, room.avatarOf(member.id), Modifier.size(56.dp), MaterialTheme.typography.titleLarge)
                Column(Modifier.weight(1f)) {
                    Text(
                        if (member.isLocal) stringResource(R.string.voice_room_you, name) else name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (member.id == room.host.id) {
                        Text(
                            stringResource(R.string.voice_room_host),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        text = {
            when (requestState) {
                UiRequestState.Success -> IntroductionText(
                    state.introduction,
                    stringResource(
                        if (member.isLocal) R.string.introduction_empty else R.string.voice_room_no_introduction, name
                    )
                )
                is UiRequestState.Error -> Text(
                    stringResource(R.string.voice_room_introduction_failed, name),
                    style = MaterialTheme.typography.bodyMedium
                )
                else -> LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = {
            if (requestState is UiRequestState.Error) {
                TextButton(onClick = { viewModel.load(room.id, member.id) }) { Text(stringResource(R.string.retry)) }
            }
        }
    )
}
