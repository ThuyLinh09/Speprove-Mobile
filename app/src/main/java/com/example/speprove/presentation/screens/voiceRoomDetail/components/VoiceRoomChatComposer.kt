package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.VoiceRoomChatMessage
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun VoiceRoomChatComposer(
    state: VoiceRoomDetailUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val sending = state.chatSendState == UiRequestState.Loading
    val leaving = state.leaveState == UiRequestState.Loading || state.leaveState == UiRequestState.Success
    Surface(tonalElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(
                    value = state.messageDraft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.weight(1f),
                    enabled = !leaving,
                    placeholder = { Text(stringResource(R.string.voice_room_chat_placeholder)) },
                    minLines = 1, maxLines = 3,
                    isError = state.chatErrorRes != null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (state.canSendMessage) onSend() })
                )
                FilledIconButton(onClick = onSend, enabled = state.canSendMessage,
                    modifier = Modifier.padding(bottom = 4.dp).size(48.dp)) {
                    if (sending) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.voice_room_chat_send))
                }
            }
            state.chatErrorRes?.let {
                Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            if (state.messageDraft.length >= 450) {
                Text(stringResource(R.string.voice_room_chat_character_count, state.messageDraft.length,
                    VoiceRoomChatMessage.MAX_TEXT_LENGTH), modifier = Modifier.align(Alignment.End),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
