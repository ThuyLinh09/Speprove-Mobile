package com.example.speprove.presentation.screens.verify.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AuthPage
import com.example.speprove.presentation.screens.verify.OTP_LENGTH
import com.example.speprove.presentation.screens.verify.VerifyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun VerifyBody(
    state: VerifyUiState,
    focusRequester: FocusRequester,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val error = state.error
    val message = when {
        state.registrationExpired -> stringResource(R.string.register_session_expired)
        state.alreadyVerified -> stringResource(R.string.register_already_verified)
        state.verificationLocked -> stringResource(
            R.string.otp_verify_countdown, state.verifySeconds / 60, state.verifySeconds % 60
        )
        error != null -> stringResource(ErrorMessageProvider.get(error))
        state.otpResent -> stringResource(R.string.otp_resent)
        else -> null
    }

    AuthPage(logoSize = 32.dp, brandWeight = FontWeight.Medium, horizontalPadding = 20.dp) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.verify_otp),
                style = typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.otp_instruction, OTP_LENGTH),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = state.email,
                style = typography.labelMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(24.dp))
            OtpInputField(
                value = state.otpText,
                onValueChange = onOtpChange,
                enabled = !state.registrationClosed,
                modifier = Modifier.focusRequester(focusRequester)
            )
            if (message != null) {
                Text(
                    text = message,
                    style = typography.bodySmall,
                    color = if (state.verificationLocked || (error != null && !state.alreadyVerified)) {
                        colors.error
                    } else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            AppButton(
                title = when {
                    state.registrationExpired -> stringResource(R.string.register_again)
                    state.alreadyVerified -> stringResource(R.string.login)
                    else -> stringResource(R.string.verify)
                },
                onClick = onVerify,
                onEnabled = state.canVerify || state.registrationClosed
            )
            if (!state.registrationClosed) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.didnt_receive_code),
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    TextButton(onClick = onResend, enabled = state.canResend) {
                        val seconds = state.resendSeconds
                        Text(
                            text = if (seconds > 0 && !state.verificationLocked) {
                                stringResource(R.string.otp_resend_countdown, seconds / 60, seconds % 60)
                            } else stringResource(R.string.resend),
                            style = typography.labelMedium,
                            color = if (state.canResend) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "OTP - Light", widthDp = 393, heightDp = 852)
@Preview(name = "OTP - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VerifyBodyPreview() {
    var otp by remember { mutableStateOf("123456") }
    SpeproveTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            VerifyBody(
                state = VerifyUiState(email = "linh@example.com", otpText = otp, resendSeconds = 45),
                focusRequester = remember { FocusRequester() },
                onOtpChange = { otp = it },
                onVerify = {},
                onResend = {}
            )
        }
    }
}
