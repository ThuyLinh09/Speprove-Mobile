package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomHostAction

@Composable
internal fun VoiceRoomHostConfirmationDialog(state: VoiceRoomDetailUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val confirmation = state.hostConfirmation ?: return
    val targetPresent = confirmation.action == VoiceRoomHostAction.CLOSE ||
        state.audio.participants.any { it.id == confirmation.participantId && !it.isLocal }
    val name = confirmation.participantName.ifBlank { stringResource(R.string.voice_room_participant) }
    AlertDialog(onDismissRequest = { if (!state.hostBusy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !state.hostBusy, dismissOnClickOutside = !state.hostBusy),
        title = { Text(stringResource(confirmation.action.labelRes())) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(stringResource(when (confirmation.action) {
                    VoiceRoomHostAction.CLOSE -> R.string.voice_room_close_confirm
                    VoiceRoomHostAction.TRANSFER -> R.string.voice_room_transfer_confirm
                    VoiceRoomHostAction.MUTE -> R.string.voice_room_mute_confirm
                    VoiceRoomHostAction.UNMUTE -> R.string.voice_room_unmute_confirm
                    VoiceRoomHostAction.KICK -> R.string.voice_room_kick_confirm
                    VoiceRoomHostAction.UPDATE -> R.string.voice_room_settings
                }, name))
                if (!targetPresent) Text(stringResource(R.string.voice_room_member_unavailable), color = MaterialTheme.colorScheme.error)
                if (state.hostActionState is UiRequestState.Error) state.hostMessageRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.canManageRoom && targetPresent) {
                Text(stringResource(if (state.hostBusy) R.string.voice_room_host_updating else confirmation.action.labelRes()))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !state.hostBusy) { Text(stringResource(R.string.cancel)) } })
}

internal fun VoiceRoomHostAction.labelRes(): Int = when (this) {
    VoiceRoomHostAction.UPDATE -> R.string.voice_room_settings
    VoiceRoomHostAction.CLOSE -> R.string.voice_room_close
    VoiceRoomHostAction.TRANSFER -> R.string.voice_room_transfer_host
    VoiceRoomHostAction.MUTE -> R.string.voice_room_mute_member
    VoiceRoomHostAction.UNMUTE -> R.string.voice_room_unmute_member
    VoiceRoomHostAction.KICK -> R.string.voice_room_kick_member
}
