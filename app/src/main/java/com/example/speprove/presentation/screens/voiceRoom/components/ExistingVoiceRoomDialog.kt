package com.example.speprove.presentation.screens.voiceRoom.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.DialogMargin

@Composable
internal fun ExistingVoiceRoomDialog(
    joining: Boolean,
    errorRes: Int?,
    onDismiss: () -> Unit,
    onJoin: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!joining) onDismiss() },
        modifier = Modifier.padding(horizontal = DialogMargin).widthIn(max = 560.dp).fillMaxWidth(),
        properties = DialogProperties(
            dismissOnBackPress = !joining,
            dismissOnClickOutside = !joining,
            usePlatformDefaultWidth = false
        ),
        title = { Text(stringResource(R.string.voice_room_existing_title)) },
        text = {
            if (errorRes != null) {
                Text(
                    text = stringResource(errorRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(stringResource(R.string.voice_room_existing_prompt))
            }
        },
        confirmButton = {
            Button(onClick = onJoin, enabled = !joining) {
                Text(stringResource(if (joining) R.string.voice_room_joining else R.string.voice_room_join))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !joining) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
