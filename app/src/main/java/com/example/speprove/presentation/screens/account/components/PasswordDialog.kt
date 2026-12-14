package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.account.accountPasswordError
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun PasswordDialog(
    hasPassword: Boolean,
    requestState: UiRequestState = UiRequestState.Idle,
    onDismiss: () -> Unit,
    onConfirm: (
        currentPassword: String?,
        newPassword: String,
        confirmPassword: String
    ) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val saving = requestState == UiRequestState.Loading

    val currentError = if (hasPassword) accountPasswordError(currentPassword) else null
    val newError = accountPasswordError(newPassword)
    val isValid = currentError == null && newError == null && newPassword == confirmPassword

    Dialog(
        onDismissRequest = {
            if (!saving) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !saving,
            dismissOnClickOutside = !saving
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = if (hasPassword) stringResource(R.string.change_password)
                    else stringResource(R.string.set_password),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (hasPassword) {
                        PasswordField(
                            value = currentPassword,
                            onValueChange = { currentPassword = it },
                            label = stringResource(R.string.current_password),
                            enabled = !saving,
                            isError = currentPassword.isNotEmpty() && currentError != null,
                            errorMessage = currentError?.let { stringResource(it) }
                        )
                    }

                    PasswordField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = stringResource(R.string.new_password),
                        enabled = !saving,
                        isError = newPassword.isNotEmpty() && newError != null,
                        errorMessage = newError?.let { stringResource(it) }
                    )

                    PasswordField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = stringResource(R.string.confirm_password),
                        enabled = !saving,
                        isError = confirmPassword.isNotEmpty() &&
                                confirmPassword != newPassword,
                        errorMessage = stringResource(R.string.password_mismatch)
                    )

                    if (requestState is UiRequestState.Error) {
                        Text(
                            text = stringResource(ErrorMessageProvider.get(requestState.exception)),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Button(
                        onClick = {
                            onConfirm(
                                currentPassword.takeIf { hasPassword },
                                newPassword,
                                confirmPassword
                            )
                        },
                        enabled = !saving && isValid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }

                        Text(
                            text = if (saving) stringResource(R.string.saving)
                            else stringResource(R.string.confirm),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        isError = isError,
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password
        ),
        trailingIcon = {
            IconButton(
                onClick = { passwordVisible = !passwordVisible }
            ) {
                Icon(
                    imageVector = if (passwordVisible) {
                        Icons.Default.VisibilityOff
                    } else {
                        Icons.Default.Visibility
                    },
                    contentDescription = if (passwordVisible) {
                        stringResource(R.string.account_hide_password)
                    } else {
                        stringResource(R.string.account_show_password)
                    }
                )
            }
        },
        supportingText = if (isError && errorMessage != null) {
            {
                Text(errorMessage)
            }
        } else null,
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(name = "Change password · Light", showBackground = true, showSystemUi = true)
@Preview(
    name = "Change password · Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES, showSystemUi = true
)
@Composable
private fun ChangePasswordDialogPreview() {
    SpeproveTheme {
        PasswordDialog(
            hasPassword = true,
            onDismiss = {},
            onConfirm = { _, _, _ -> }
        )
    }
}

@Preview(name = "Set password", showBackground = true, showSystemUi = true)
@Composable
private fun SetPasswordDialogPreview() {
    SpeproveTheme {
        PasswordDialog(
            hasPassword = false,
            onDismiss = {},
            onConfirm = { _, _, _ -> }
        )
    }
}

