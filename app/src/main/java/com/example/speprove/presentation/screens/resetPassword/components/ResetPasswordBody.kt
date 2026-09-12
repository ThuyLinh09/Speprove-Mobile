package com.example.speprove.presentation.screens.resetPassword.components

import androidx.compose.foundation.background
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
import com.example.speprove.presentation.components.AppButton
import com.example.speprove.presentation.components.AppTextField
import com.example.speprove.presentation.screens.register.RegisterUiState
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ResetPasswordBody(
    state: ResetPasswordUiState,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    validateNewPassword: () -> Unit,
    validateConfirmPassword: () -> Unit,
    onResetPassword: () -> Unit
){
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisibility by remember { mutableStateOf(false) }
    var newPasswordTouched by remember { mutableStateOf(false) }
    var confirmPasswordTouched by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
//            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.reset_password),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.enter_new_password),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.height(24.dp))


        AppTextField(
            label = stringResource(R.string.password),
            placeholder = stringResource(R.string.enter_password),
            onValueChange = onNewPasswordChange,
            onFocusChanged = {
                if(it && !newPasswordTouched){
                    newPasswordTouched = true
                }
                if(!it && newPasswordTouched) {
                    validateNewPassword()
                }
            },
            value = state.newPassword,
            visualTransformation = if (newPasswordVisible)
                VisualTransformation.None
            else
                PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    onClick = { newPasswordVisible = !newPasswordVisible }
                ) {
                    Icon(
                        imageVector = if (newPasswordVisible)
                            Icons.Default.Visibility
                        else
                            Icons.Default.VisibilityOff,
                        contentDescription = null
                    )
                }
            },
            isError = newPasswordTouched && state.newPasswordError != null,
            errorMessage = state.newPasswordError
        )
        AppTextField(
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
        val errorMessage = when (val requestState = state.resetPasswordState) {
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
            title = stringResource(R.string.confirm),
            onResetPassword,
            onEnabled = state.isResetEnable
        )
        Spacer(modifier = Modifier.height(24.dp))

    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun ResetPasswordBodyReview(){
    SpeproveTheme(
        darkTheme = true
    ) {
        ResetPasswordBody(
            state = ResetPasswordUiState(),
            onNewPasswordChange = {},
            onConfirmPasswordChange = {},
            validateNewPassword = {},
            validateConfirmPassword = {},
            onResetPassword = {}
        )
    }
}