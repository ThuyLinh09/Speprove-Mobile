package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practiceHistory.ShareDialogState

@Composable
internal fun ShareAttemptDialog(state: ShareDialogState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val loading = state.request == UiRequestState.Loading
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (state.makePublic) R.string.attempt_publish_title else R.string.attempt_hide_title))
        },
        text = {
            Column {
                Text(stringResource(if (state.makePublic) R.string.attempt_publish_info else R.string.attempt_hide_info))
                if (state.request is UiRequestState.Error) {
                    Text(
                        stringResource(ErrorMessageProvider.get(state.request.exception)),
                        Modifier.padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !loading) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(if (state.makePublic) R.string.attempt_public else R.string.attempt_private))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) { Text(stringResource(R.string.cancel)) }
        }
    )
}
