package com.example.speprove.presentation.screens.voiceRoom.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState

@Composable
internal fun JoinVoiceRoomDialog(
    roomId: String,
    roomTitle: String,
    requestState: UiRequestState,
    errorRes: Int?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pinCode by remember(roomId) { mutableStateOf("") }
    val busy = requestState == UiRequestState.Loading
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        title = { Text(stringResource(R.string.voice_room_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.voice_room_pin_prompt, roomTitle))
                VoiceRoomPinField(value = pinCode, onValueChange = { pinCode = it }, enabled = !busy,
                    isError = requestState is UiRequestState.Error)
                if (requestState is UiRequestState.Error) {
                    Text(stringResource(errorRes ?: ErrorMessageProvider.get(requestState.exception)),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(pinCode) }, enabled = !busy && pinCode.length == 6) {
                Text(stringResource(if (busy) R.string.voice_room_joining else R.string.voice_room_join))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
internal fun VoiceRoomPinField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { digit -> digit in '0'..'9' }.take(6)) },
        label = { Text(stringResource(R.string.voice_room_pin_label)) },
        supportingText = { Text(stringResource(R.string.voice_room_pin_hint)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation(),
        enabled = enabled,
        isError = isError,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}
