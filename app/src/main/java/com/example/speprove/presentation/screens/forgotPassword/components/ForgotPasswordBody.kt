package com.example.speprove.presentation.screens.forgotPassword.components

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
import androidx.compose.material3.TextButton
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
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AuthField
import com.example.speprove.presentation.common.components.AuthPage
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForgotPasswordBody(
    state: ForgotPasswordUiState,
    onEmailChange: (String) -> Unit,
    validateEmail: () -> Unit,
    onSend: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val error = (state.forgotPasswordState as? UiRequestState.Error)?.exception
    val message = when {
        state.retrySeconds > 0 -> stringResource(
            R.string.forgot_password_retry_after, state.retrySeconds / 60, state.retrySeconds % 60
        )
        error == AppException.NotFound -> stringResource(R.string.forgot_password_email_not_found)
        error != null -> stringResource(ErrorMessageProvider.get(error))
        else -> null
    }

    AuthPage(logoSize = 32.dp, brandWeight = FontWeight.Medium, horizontalPadding = 20.dp) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.forgot_password),
                style = typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.send_otp_to_email),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            AuthField(
                label = R.string.email,
                placeholder = R.string.ex_email,
                value = state.email,
                onValueChange = onEmailChange,
                errorMessage = state.emailError?.let { stringResource(it) },
                onFocusLost = validateEmail,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            )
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
            AppButton(
                title = stringResource(R.string.send_otp),
                onClick = onSend,
                onEnabled = state.canSend
            )
            TextButton(
                onClick = onNavigateToLogin,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(stringResource(R.string.return_login_page), style = typography.labelMedium)
            }
        }
    }
}

@Preview(name = "Forgot Password - Light", widthDp = 393, heightDp = 852)
@Preview(name = "Forgot Password - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ForgotPasswordBodyPreview() {
    SpeproveTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ForgotPasswordBody(
                state = ForgotPasswordUiState(email = "linh@example.com"),
                onEmailChange = {},
                validateEmail = {},
                onSend = {},
                onNavigateToLogin = {}
            )
        }
    }
}
