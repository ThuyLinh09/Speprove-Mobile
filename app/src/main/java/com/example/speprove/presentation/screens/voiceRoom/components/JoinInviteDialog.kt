package com.example.speprove.presentation.screens.voiceRoom.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.DialogMargin
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.launch

@Composable
internal fun JoinInviteDialog(
    joining: Boolean,
    errorRes: Int?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var link by rememberSaveable { mutableStateOf("") }
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!joining) onDismiss() },
        modifier = Modifier.padding(horizontal = DialogMargin).widthIn(max = 560.dp).fillMaxWidth(),
        properties = DialogProperties(
            dismissOnBackPress = !joining,
            dismissOnClickOutside = !joining,
            usePlatformDefaultWidth = false
        ),
        title = { Text(stringResource(R.string.voice_room_join_by_link)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.voice_room_invite_prompt))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !joining,
                    singleLine = true,
                    isError = errorRes != null,
                    label = { Text(stringResource(R.string.voice_room_invite_link)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val clip = clipboard.getClipEntry()?.clipData
                                    if (clip != null && clip.itemCount > 0) {
                                        link = clip.getItemAt(0).coerceToText(context).toString().trim()
                                    }
                                }
                            },
                            enabled = !joining
                        ) {
                            Icon(Icons.Rounded.ContentPaste, stringResource(R.string.voice_room_invite_paste))
                        }
                    }
                )
                if (errorRes != null) {
                    Text(
                        stringResource(errorRes),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(link) }, enabled = !joining && link.isNotBlank()) {
                Text(stringResource(if (joining) R.string.voice_room_joining else R.string.voice_room_join))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !joining) { Text(stringResource(R.string.cancel)) } }
    )
}

@Preview(name = "Join by link · Light", showSystemUi = true)
@Preview(name = "Join by link · Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JoinInviteDialogPreview() {
    SpeproveTheme { JoinInviteDialog(joining = false, errorRes = null, onDismiss = {}, onConfirm = {}) }
}
