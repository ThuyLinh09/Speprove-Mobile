package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun LogoutConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AccountFormDialog(saving = false, onDismiss = onDismiss) {
        LogoutConfirmationBody(onDismiss, onConfirm)
    }
}

@Composable
private fun LogoutConfirmationBody(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AccountFormBody(
        title = stringResource(R.string.logout_title),
        saving = false,
        canSave = true,
        error = null,
        onDismiss = onDismiss,
        onSave = onConfirm,
        confirmLabel = stringResource(R.string.logout),
        confirmColors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
    ) {
        Text(
            stringResource(R.string.logout_message),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Preview(name = "Log out - Light", showBackground = true, widthDp = 360)
@Preview(name = "Log out - Dark", showBackground = true, widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LogoutPreview() {
    SpeproveTheme { LogoutConfirmationBody(onDismiss = {}, onConfirm = {}) }
}
