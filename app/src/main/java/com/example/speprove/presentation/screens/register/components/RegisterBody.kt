package com.example.speprove.presentation.screens.register.components

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AppTextField
import com.example.speprove.presentation.common.components.AuthPage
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
){
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisibility by remember { mutableStateOf(false) }
    var fullNameTouched by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    var confirmPasswordTouched by remember { mutableStateOf(false) }

    AuthPage {
        Text(
            text = stringResource(R.string.create_account),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(24.dp))

        val fullNameError = state.fullNameError?.let { stringResource(it) }
        AppTextField(
            compact = true,
            label = stringResource(R.string.register_full_name),
            placeholder = stringResource(R.string.register_full_name_placeholder),
            value = state.fullName,
            onValueChange = onFullNameChange,
            onFocusChanged = { focused ->
                if (focused) {
                    fullNameTouched = true
                } else if (fullNameTouched) {
                    validateFullName()
                }
            },
            isError = fullNameError != null,
            errorMessage = fullNameError
        )
        AppTextField(
            compact = true,
            label = stringResource(R.string.email),
            placeholder = stringResource(R.string.ex_email),
            onValueChange = onEmailChange,
            onFocusChanged = {
                if(it && !emailTouched){
                    emailTouched = true
                }

                if(!it && emailTouched){
                    validateEmail()
                }
            },
            value = state.email,
            isError = emailTouched && state.emailError != null,
            errorMessage = state.emailError
        )
        AppTextField(
            compact = true,
            label = stringResource(R.string.password),
            placeholder = stringResource(R.string.enter_password),
            onValueChange = onPasswordChange,
            onFocusChanged = {
                if(it && !passwordTouched){
                    passwordTouched = true
                }
                if(!it && passwordTouched) {
                    validatePassword()
                }
            },
            value = state.password,
            visualTransformation = if (passwordVisible)
                VisualTransformation.None
            else
                PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible }
                ) {
                    Icon(
                        imageVector = if (passwordVisible)
                            Icons.Default.Visibility
                        else
                            Icons.Default.VisibilityOff,
                        contentDescription = null
                    )
                }
            },
            isError = passwordTouched && state.passwordError != null,
            errorMessage = state.passwordError?.let { stringResource(it) }
        )
        AppTextField(
            compact = true,
            label = stringResource(R.string.confirm_password),
            placeholder = stringResource(R.string.enter_password),
            onValueChange = onConfirmPasswordChange,
            onFocusChanged = {
                if(it && !confirmPasswordTouched){
                    confirmPasswordTouched = true
                }
                if(!it && confirmPasswordTouched){
                    validateConfirmPassword()
                }
            },
            value = state.confirmPassword,
            visualTransformation = if (confirmPasswordVisibility)
                VisualTransformation.None
            else
                PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    onClick = { confirmPasswordVisibility = !confirmPasswordVisibility }
                ) {
                    Icon(
                        imageVector = if (confirmPasswordVisibility)
                            Icons.Default.Visibility
                        else
                            Icons.Default.VisibilityOff,
                        contentDescription = null
                    )
                }
            },
            isError = confirmPasswordTouched && state.confirmPasswordError != null,
            errorMessage = state.confirmPasswordError
        )
        Spacer(modifier = Modifier.height(24.dp))
        val errorMessage = when (val requestState = state.registerState) {
            is UiRequestState.Error -> {
                stringResource(ErrorMessageProvider.get(requestState.exception))
            }

            else -> ""
        }
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        AppButton(
            title = stringResource(R.string.register),
            onRegister,
            onEnabled = state.isRegisterEnable,
            compactShadow = !isSystemInDarkTheme()
        )
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f)
            )

            Text(
                text = stringResource(R.string.or),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            HorizontalDivider(
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        IconButton(
            onClick = onGoogleLogin,
            modifier = Modifier.size(50.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.google),
                contentDescription = stringResource(R.string.login_with_google),
                tint = Color.Unspecified
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
        ){
            Text(
                text = stringResource(R.string.already_have_account) + " " ,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = stringResource(R.string.login),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable{
                    onNavigateToLogin()
                }
            )
        }

    }
}

@Preview(name = "Register - Light", widthDp = 393, heightDp = 900)
@Preview(
    name = "Register - Dark",
    widthDp = 393,
    heightDp = 900,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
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
