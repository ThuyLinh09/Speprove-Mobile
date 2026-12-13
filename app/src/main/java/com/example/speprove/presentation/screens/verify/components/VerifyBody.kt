package com.example.speprove.presentation.screens.verify.components

import androidx.compose.foundation.clickable
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.screens.verify.VerifyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.common.components.AuthPage

@Composable
fun VerifyRegisterBody(
    state: VerifyUiState,
    focusRequester: FocusRequester,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: (() -> Unit)? = null,
    onRestartRegistration: (() -> Unit)? = null
){
    AuthPage {

        Text(
            text = stringResource(id = R.string.verify_otp),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.enter_otp_to_complete_registration),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(72.dp))

        OtpInputField(
            state = state,
            modifier = Modifier
                .focusRequester(focusRequester),
            shouldCursorBlink = false,
            onOtpModified = onOtpChange
        )

        Spacer(Modifier.height(72.dp))
        val error = state.verifyState as? UiRequestState.Error
            ?: state.resendState as? UiRequestState.Error
        val registrationExpired = onRestartRegistration != null && error?.exception == AppException.NotFound
        val message = when {
            registrationExpired -> stringResource(R.string.register_session_expired)
            error != null -> stringResource(ErrorMessageProvider.get(error.exception))
            state.resendState == UiRequestState.Success -> stringResource(R.string.register_otp_resent)
            else -> ""
        }
        Text(
            text = message,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
        if (registrationExpired && onRestartRegistration != null) {
            AppButton(
                title = stringResource(R.string.register_again),
                onClick = onRestartRegistration,
                onEnabled = true
            )
        } else {
            AppButton(
                title = stringResource(id = R.string.verify),
                onClick = onVerify,
                onEnabled = state.canVerify
            )
        }
        Spacer(Modifier.height(24.dp))
        if (onResend != null && !registrationExpired) Row {
            Text(
                text = stringResource(R.string.didnt_receive_code) + " ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = if (state.resendSeconds > 0) {
                    stringResource(R.string.register_otp_resend_countdown, state.resendSeconds)
                } else stringResource(R.string.resend),
                style = MaterialTheme.typography.labelMedium,
                color = if (state.canResend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(enabled = state.canResend, onClick = onResend)
            )
        }
    }
}

@Preview (showBackground = true, showSystemUi = true)
@Composable
fun OtpBodyReview(){
    val focusRequester = remember { FocusRequester() }
    SpeproveTheme {
        VerifyRegisterBody(
            state = VerifyUiState(email = "linh@example.com", otpText = "123456"),
            focusRequester = focusRequester,
            onOtpChange = {},
            onVerify = {},
            onResend = {}
        )
    }
}
