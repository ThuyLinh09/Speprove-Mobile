package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun PasswordDialog(
    hasPassword: Boolean,
    requestState: UiRequestState,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onConfirm: (
        currentPassword: String?,
        newPassword: String,
        confirmPassword: String
    ) -> Unit
) {
    AccountFormDialog(saving = requestState == UiRequestState.Loading, onDismiss = onDismiss) {
        PasswordDialogBody(hasPassword, requestState, onDismiss, onClearError, onConfirm)
    }
}

@Composable
private fun PasswordDialogBody(
    hasPassword: Boolean,
    requestState: UiRequestState,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onConfirm: (String?, String, String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val saving = requestState == UiRequestState.Loading
    val error = (requestState as? UiRequestState.Error)?.exception
    fun clearError(currentField: Boolean = false) {
        if (error != null && (currentField || error != AppException.InvalidCurrentPassword)) onClearError()
    }

    val currentError = if (hasPassword) ErrorMessageProvider.passwordError(currentPassword) else null
    val newError = ErrorMessageProvider.passwordError(newPassword)
    val isValid = currentError == null && newError == null && newPassword == confirmPassword

    AccountFormBody(
        title = stringResource(if (hasPassword) R.string.change_password else R.string.set_password),
        saving = saving,
        canSave = isValid,
        error = error,
        onDismiss = onDismiss,
        onSave = { onConfirm(currentPassword.takeIf { hasPassword }, newPassword, confirmPassword) }
    ) {
        if (hasPassword) {
            PasswordField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    clearError(currentField = true)
                },
                label = stringResource(R.string.current_password),
                enabled = !saving,
                errorMessage = currentError?.takeIf { currentPassword.isNotEmpty() }?.let { stringResource(it) }
            )
        }
        PasswordField(
            value = newPassword,
            onValueChange = {
                newPassword = it
                clearError()
            },
            label = stringResource(R.string.new_password),
            enabled = !saving,
            errorMessage = newError?.takeIf { newPassword.isNotEmpty() }?.let { stringResource(it) }
        )
        PasswordField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                clearError()
            },
            label = stringResource(R.string.account_confirm_password),
            enabled = !saving,
            imeAction = ImeAction.Done,
            errorMessage = if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) {
                stringResource(R.string.password_mismatch)
            } else null
        )
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    errorMessage: String?,
    imeAction: ImeAction = ImeAction.Next
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        isError = errorMessage != null,
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        trailingIcon = {
            IconButton(enabled = enabled, onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = stringResource(
                        if (passwordVisible) R.string.account_hide_password else R.string.account_show_password
                    )
                )
            }
        },
        supportingText = if (errorMessage != null) {
            { Text(errorMessage, style = MaterialTheme.typography.bodySmall) }
        } else null,
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(name = "Change password · Light", widthDp = 392, showBackground = true)
@Preview(
    name = "Change password · Dark", widthDp = 392, showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ChangePasswordDialogPreview() {
    PasswordDialogPreview(hasPassword = true)
}

@Preview(name = "Set password · Light", widthDp = 392, showBackground = true)
@Preview(
    name = "Set password · Dark", widthDp = 392, showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SetPasswordDialogPreview() {
    PasswordDialogPreview(hasPassword = false)
}

@Composable
private fun PasswordDialogPreview(hasPassword: Boolean) {
    SpeproveTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            PasswordDialogBody(
                hasPassword = hasPassword,
                requestState = UiRequestState.Idle,
                onDismiss = {},
                onClearError = {},
                onConfirm = { _, _, _ -> }
            )
        }
    }
}

