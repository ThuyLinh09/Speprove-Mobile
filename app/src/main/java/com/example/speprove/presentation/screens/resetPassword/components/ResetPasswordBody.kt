package com.example.speprove.presentation.screens.resetPassword.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AuthField
import com.example.speprove.presentation.common.components.AuthPage
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordUiState
import com.example.speprove.presentation.screens.resetPassword.isResetResultUncertain
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ResetPasswordBody(
    state: ResetPasswordUiState,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    validateNewPassword: () -> Unit,
    validateConfirmPassword: () -> Unit,
    onResetPassword: () -> Unit,
    onRestartRecovery: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val error = (state.resetPasswordState as? UiRequestState.Error)?.exception
    val seconds = state.retrySeconds
    val message = when {
        seconds > 0 -> stringResource(
            if (state.requiresNewCode) R.string.reset_password_retry_expired else R.string.reset_password_retry_after,
            seconds / 60, seconds % 60
        )
        state.requiresNewCode && state.resetUnconfirmed -> stringResource(R.string.reset_password_unconfirmed_expired)
        state.requiresNewCode -> stringResource(R.string.reset_password_expired)
        error?.isResetResultUncertain() == true -> stringResource(R.string.reset_password_unconfirmed)
        error != null -> stringResource(ErrorMessageProvider.get(error))
        else -> null
    }

    AuthPage(logoSize = 32.dp, brandWeight = FontWeight.Medium, horizontalPadding = 20.dp) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.reset_password),
                style = typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            if (!state.requiresNewCode) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.enter_new_password),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                AuthField(
                    label = R.string.reset_password_new_password,
                    placeholder = R.string.enter_password,
                    value = state.newPassword,
                    onValueChange = onNewPasswordChange,
                    errorMessage = state.newPasswordError?.let { stringResource(it) },
                    onFocusLost = validateNewPassword,
                    keyboardType = KeyboardType.Password
                )
                Spacer(Modifier.height(16.dp))
                AuthField(
                    label = R.string.confirm_password,
                    placeholder = R.string.enter_password,
                    value = state.confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    errorMessage = state.confirmPasswordError?.let { stringResource(it) },
                    onFocusLost = validateConfirmPassword,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                )
            }
            if (message != null) {
                Text(
                    text = message,
                    style = typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            if (state.requiresNewCode) {
                AppButton(
                    title = stringResource(R.string.reset_password_restart),
                    onClick = onRestartRecovery,
                    onEnabled = seconds == 0
                )
            } else {
                AppButton(
                    title = stringResource(R.string.confirm),
                    onClick = onResetPassword,
                    onEnabled = state.canSubmit
                )
            }
        }
    }
}

@Preview(name = "Reset Password - Light", widthDp = 393, heightDp = 852)
@Preview(name = "Reset Password - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ResetPasswordBodyPreview() {
    SpeproveTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ResetPasswordBody(
                state = ResetPasswordUiState(newPassword = "Speprove123", confirmPassword = "Speprove123"),
                onNewPasswordChange = {},
                onConfirmPasswordChange = {},
                validateNewPassword = {},
                validateConfirmPassword = {},
                onResetPassword = {},
                onRestartRecovery = {}
            )
        }
    }
}
