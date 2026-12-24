package com.example.speprove.presentation.screens.voiceRoomDetail.components

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomHostAction
import kotlinx.coroutines.launch

@Composable
internal fun VoiceRoomInviteDialog(
    state: VoiceRoomDetailUiState,
    link: String,
    onRenew: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val message = stringResource(R.string.voice_room_invite_message, state.room?.title.orEmpty(), link)
    var copied by remember(link) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = VoiceRoomDialogModifier,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text(stringResource(R.string.voice_room_invite_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.voice_room_invite_description))
                Surface(shape = MaterialTheme.shapes.medium, color = colors.secondaryContainer, contentColor = colors.onSurface) {
                    SelectionContainer {
                        Text(link, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (state.isHost && state.room?.isPrivate == true) {
                    TextButton(onClick = onRenew, enabled = state.canManageRoom) {
                        Text(stringResource(R.string.voice_room_invite_renew))
                    }
                    if (state.hostAction == VoiceRoomHostAction.RenewInvite) state.hostMessageRes?.let {
                        Text(
                            stringResource(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.hostActionState is UiRequestState.Error) colors.error else colors.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
                context.startActivity(Intent.createChooser(send, null))
            }) { Text(stringResource(R.string.voice_room_invite_share)) }
        },
        dismissButton = {
            TextButton(onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(link, link)))
                    copied = true
                }
            }) { Text(stringResource(if (copied) R.string.voice_room_invite_copied else R.string.voice_room_invite_copy)) }
        }
    )
}
