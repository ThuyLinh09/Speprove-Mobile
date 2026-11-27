package com.example.speprove.presentation.screens.login.components

import androidx.compose.foundation.clickable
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
    onNavigateToForgotPassword: () -> Unit
){
    var passwordVisible by remember { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(id = R.string.login),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(24.dp))

        AppTextField(
            label = stringResource(R.string.email),
            placeholder = stringResource(R.string.ex_email),
            onValueChange = {
                onEmailChange(it)
            },
            onFocusChanged = {
                if (it && !emailTouched) {
                    emailTouched = true
                }

                if (!it && emailTouched) {
                    validateEmail()
                }
            },
            value = state.email,
            isError = emailTouched && state.emailError != null,
            errorMessage = state.emailError
        )
        AppTextField(
            label = stringResource(R.string.password),
            placeholder = stringResource(R.string.enter_password),
            onValueChange = {
                onPasswordChange(it)
            },
            onFocusChanged = {
                if (it && !passwordTouched) {
                    passwordTouched = true
                }
                if(!it && passwordTouched){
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
            errorMessage = state.passwordError
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(id = R.string.forgot_password),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.End).clickable{
                onNavigateToForgotPassword()
            },
            textDecoration = TextDecoration.Underline
        )
        Spacer(modifier = Modifier.height(24.dp))
        val errorMessage = when (val requestState = state.loginState) {
            is UiRequestState.Error -> {
                stringResource(ErrorMessageProvider.get(requestState.exception))
            }

            else -> ""
        }
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        AppButton(
            title = stringResource(id = R.string.login),
            onLogin,
            onEnabled = state.isLoginEnable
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
                style = MaterialTheme.typography.labelSmall,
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
                contentDescription = "Google",
                tint = Color.Unspecified
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
        ){
            Text(
                text = stringResource(R.string.dont_have_account) + " ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = stringResource(R.string.register),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable{
                    onNavigateToRegister()
                }
            )
        }

    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginBodyPreview(){
    SpeproveTheme(

    ) {
        LoginBody(
            state = LoginUiState(
                email = "linh@example.com",
                password = "123456",
                emailError = null,
                passwordError = null,
            ),
            onEmailChange = {},
            onPasswordChange = {},
            validateEmail = {},
            validatePassword = {},
            onLogin = {},
            onGoogleLogin = {},
            onNavigateToRegister = {},
            onNavigateToForgotPassword = {}
        )
    }
}
