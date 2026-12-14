package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun VoiceRoomHostConfirmationDialog(state: VoiceRoomDetailUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val confirmation = state.hostConfirmation ?: return
    val targetPresent = state.audio.participants.any { it.id == confirmation.participantId && !it.isLocal }
    val name = confirmation.participantName.ifBlank { stringResource(R.string.voice_room_participant) }
    AlertDialog(onDismissRequest = { if (!state.hostBusy) onDismiss() },
        modifier = VoiceRoomDialogModifier,
        properties = DialogProperties(
            dismissOnBackPress = !state.hostBusy,
            dismissOnClickOutside = !state.hostBusy,
            usePlatformDefaultWidth = false
        ),
        title = { Text(stringResource(confirmation.action.labelRes)) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(stringResource(confirmation.action.confirmationRes, name))
                if (!targetPresent) Text(stringResource(R.string.voice_room_member_unavailable), color = MaterialTheme.colorScheme.error)
                if (state.hostActionState is UiRequestState.Error) state.hostMessageRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.canManageRoom && targetPresent) {
                Text(stringResource(if (state.hostBusy) R.string.voice_room_host_updating else confirmation.action.labelRes))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !state.hostBusy) { Text(stringResource(R.string.cancel)) } })
}
