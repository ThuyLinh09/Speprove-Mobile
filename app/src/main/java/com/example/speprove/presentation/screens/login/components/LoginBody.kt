package com.example.speprove.presentation.screens.login.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AuthField
import com.example.speprove.presentation.common.components.AuthForm
import com.example.speprove.presentation.screens.login.LoginUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun LoginBody(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    validateEmail: () -> Unit,
    validatePassword: () -> Unit,
    onLogin: () -> Unit,
    onGoogleLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onContinueAsGuest: (() -> Unit)? = null
) {
    val error = state.loginState as? UiRequestState.Error
    AuthForm(
        isRegistration = false,
        submitEnabled = state.isLoginEnable,
        errorMessage = when {
            error != null -> stringResource(ErrorMessageProvider.get(error.exception))
            state.retrySeconds > 0 -> stringResource(
                R.string.login_retry_after, state.retrySeconds / 60, state.retrySeconds % 60
            )
            else -> null
        },
        onSubmit = onLogin,
        onGoogleLogin = onGoogleLogin,
        onSwitchForm = onNavigateToRegister,
        onContinueAsGuest = onContinueAsGuest
    ) {
        AuthField(
            label = R.string.email,
            placeholder = R.string.ex_email,
            value = state.email,
            onValueChange = onEmailChange,
            errorMessage = state.emailError?.let { stringResource(it) },
            onFocusLost = validateEmail,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(16.dp))
        AuthField(
            label = R.string.password,
            placeholder = R.string.enter_password,
            value = state.password,
            onValueChange = onPasswordChange,
            errorMessage = state.passwordError?.let { stringResource(it) },
            onFocusLost = validatePassword,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        )
        TextButton(
            onClick = onNavigateToForgotPassword,
            modifier = Modifier.align(Alignment.End),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            Text(stringResource(R.string.forgot_password), style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Preview(name = "Login - Light", widthDp = 393, heightDp = 852)
@Preview(name = "Login - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LoginBodyPreview() {
    SpeproveTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LoginBody(
                state = LoginUiState(email = "linh@example.com", password = "Speprove123"),
                onEmailChange = {},
                onPasswordChange = {},
                validateEmail = {},
                validatePassword = {},
                onLogin = {},
                onGoogleLogin = {},
                onNavigateToRegister = {},
                onNavigateToForgotPassword = {},
                onContinueAsGuest = {}
            )
        }
    }
}
