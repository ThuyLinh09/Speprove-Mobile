package com.example.speprove.presentation.common.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.speprove.R

@Composable
fun InsufficientBalanceDialog(
    onDismiss: () -> Unit,
    onPayment: () -> Unit,
    message: String = stringResource(R.string.insufficient_balance_message)
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.insufficient_balance_title)) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onPayment) {
                Text(stringResource(R.string.payment_top_up))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.insufficient_balance_later))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}
