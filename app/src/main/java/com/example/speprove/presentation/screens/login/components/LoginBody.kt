package com.example.speprove.presentation.screens.login.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AuthPage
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
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    AuthPage(logoSize = 32.dp, brandWeight = FontWeight.Medium, horizontalPadding = 20.dp) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.login),
                style = typography.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(24.dp))
            LoginField(
                value = state.email,
                onValueChange = onEmailChange,
                errorMessage = state.emailError?.let { stringResource(it) },
                onFocusLost = validateEmail
            )
            Spacer(Modifier.height(16.dp))
            LoginField(
                value = state.password,
                onValueChange = onPasswordChange,
                errorMessage = state.passwordError?.let { stringResource(it) },
                onFocusLost = validatePassword,
                isPassword = true
            )
            TextButton(
                onClick = onNavigateToForgotPassword,
                modifier = Modifier.align(Alignment.End),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(stringResource(R.string.forgot_password), style = typography.labelMedium)
            }
            Spacer(Modifier.height(8.dp))
            val requestState = state.loginState
            if (requestState is UiRequestState.Error) {
                Text(
                    text = if (state.retrySeconds > 0) {
                        stringResource(R.string.login_retry_after, state.retrySeconds / 60, state.retrySeconds % 60)
                    } else {
                        stringResource(ErrorMessageProvider.get(requestState.exception))
                    },
                    style = typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            AppButton(
                title = stringResource(R.string.login),
                onClick = onLogin,
                onEnabled = state.isLoginEnable
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(Modifier.weight(1f))
                Text(stringResource(R.string.or), style = typography.bodySmall, color = colors.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f))
            }
            OutlinedButton(
                onClick = onGoogleLogin,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = ButtonDefaults.ContentPadding
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.google),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = Color.Unspecified
                    )
                    Text(
                        text = stringResource(R.string.login_with_google),
                        style = typography.labelLarge,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Row(
                modifier = Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dont_have_account),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false)
                )
                TextButton(onClick = onNavigateToRegister) {
                    Text(stringResource(R.string.register), style = typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    errorMessage: String?,
    onFocusLost: () -> Unit,
    isPassword: Boolean = false
) {
    val focus = LocalFocusManager.current
    var wasFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (wasFocused && !it.isFocused) onFocusLost()
            wasFocused = it.isFocused
        },
        label = { Text(stringResource(if (isPassword) R.string.password else R.string.email)) },
        placeholder = { Text(stringResource(if (isPassword) R.string.enter_password else R.string.ex_email)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email,
            imeAction = if (isPassword) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.account_hide_password else R.string.account_show_password
                        )
                    )
                }
            }
        } else null,
        isError = errorMessage != null,
        supportingText = if (errorMessage != null) {
            { Text(errorMessage, style = MaterialTheme.typography.bodySmall) }
        } else null
    )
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
                onNavigateToForgotPassword = {}
            )
        }
    }
}
