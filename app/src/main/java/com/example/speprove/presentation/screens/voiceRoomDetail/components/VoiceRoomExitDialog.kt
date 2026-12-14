package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomHostAction

@Composable
internal fun VoiceRoomExitDialog(
    state: VoiceRoomDetailUiState,
    onLeave: () -> Unit,
    onCloseRoom: () -> Unit,
    onDismiss: () -> Unit
) {
    val closing = state.closingRoom
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (!closing) onDismiss() },
        modifier = VoiceRoomDialogModifier,
        properties = DialogProperties(
            dismissOnBackPress = !closing,
            dismissOnClickOutside = !closing,
            usePlatformDefaultWidth = false
        ),
        title = { Text(stringResource(R.string.voice_room_exit_title)) },
        text = {
            Column {
                Text(stringResource(if (state.isHost) R.string.voice_room_exit_host_description
                    else R.string.voice_room_exit_confirm))
                if (state.hostAction == VoiceRoomHostAction.Close && state.hostActionState is UiRequestState.Error) {
                    state.hostMessageRes?.let { Text(stringResource(it), color = colors.error) }
                }
            }
        },
        confirmButton = {
            Column {
                Button(onClick = onLeave, enabled = !closing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.voice_room_leave))
                }
                if (state.isHost) {
                    TextButton(
                        onClick = onCloseRoom,
                        enabled = state.canManageRoom,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.error)
                    ) {
                        Text(stringResource(if (closing) R.string.voice_room_host_updating
                            else R.string.voice_room_end_call_for_all))
                    }
                }
                TextButton(onClick = onDismiss, enabled = !closing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
