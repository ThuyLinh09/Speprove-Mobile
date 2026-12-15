package com.example.speprove.presentation.screens.register.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AuthField
import com.example.speprove.presentation.common.components.AuthForm
import com.example.speprove.presentation.screens.register.RegisterUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun RegisterBody(
    state: RegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    validateFullName: () -> Unit,
    validateEmail: () -> Unit,
    validatePassword: () -> Unit,
    validateConfirmPassword: () -> Unit,
    onRegister: () -> Unit,
    onGoogleLogin: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val error = state.registerState as? UiRequestState.Error
    AuthForm(
        isRegistration = true,
        submitEnabled = state.isRegisterEnable,
        errorMessage = when {
            error?.exception == AppException.DuplicateEntry -> stringResource(R.string.register_email_exists)
            error != null -> stringResource(ErrorMessageProvider.get(error.exception))
            state.retrySeconds > 0 -> stringResource(
                R.string.login_retry_after, state.retrySeconds / 60, state.retrySeconds % 60
            )
            else -> null
        },
        onSubmit = onRegister,
        onGoogleLogin = onGoogleLogin,
        onSwitchForm = onNavigateToLogin
    ) {
        AuthField(
            label = R.string.register_full_name,
            placeholder = R.string.register_full_name_placeholder,
            value = state.fullName,
            onValueChange = onFullNameChange,
            errorMessage = state.fullNameError?.let { stringResource(it) },
            onFocusLost = validateFullName,
            keyboardType = KeyboardType.Text
        )
        Spacer(Modifier.height(16.dp))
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
        Spacer(Modifier.height(24.dp))
    }
}

@Preview(name = "Register - Light", widthDp = 393, heightDp = 852)
@Preview(name = "Register - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RegisterBodyPreview() {
    SpeproveTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            RegisterBody(
                state = RegisterUiState(
                    fullName = "Nguyễn Thùy Linh",
                    email = "linh@example.com",
                    password = "Speprove123",
                    confirmPassword = "Speprove123"
                ),
                onFullNameChange = {},
                onEmailChange = {},
                onPasswordChange = {},
                onConfirmPasswordChange = {},
                validateFullName = {},
                validateEmail = {},
                validatePassword = {},
                validateConfirmPassword = {},
                onRegister = {},
                onGoogleLogin = {},
                onNavigateToLogin = {}
            )
        }
    }
}
