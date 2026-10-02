package com.example.speprove.presentation.screens.forgotPassword.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AppTextField
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForgotPasswordBody(
    state: ForgotPasswordUiState,
    onEmailChange: (String) -> Unit,
    validateEmail: () -> Unit,
    onSend: () -> Unit
){
    Column(
        modifier = Modifier
            .fillMaxSize()
//            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        var emailTouched by remember { mutableStateOf(false) }
        Text(
            text = stringResource(id = R.string.forgot_password),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.send_otp_to_email),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(24.dp))
        AppTextField(
            label = stringResource(R.string.email),
            placeholder = stringResource(R.string.ex_email),
            onValueChange = {onEmailChange(it)},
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
        Spacer(Modifier.height(24.dp))
        val errorMessage = when (val requestState = state.forgotPasswordState) {
            is UiRequestState.Error -> {
                stringResource(ErrorMessageProvider.get(requestState.exception))
            }

            else -> ""
        }
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        AppButton(
            title = stringResource(R.string.send),
            onClick = onSend,
            onEnabled = state.isSendEnable
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.return_login_page),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            textDecoration = TextDecoration.Underline
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ForgotPasswordBodyPreview(){
    SpeproveTheme() {
        ForgotPasswordBody(
            state = ForgotPasswordUiState(),
            onEmailChange = {},
            validateEmail = {},
            onSend = {}
        )
    }
}