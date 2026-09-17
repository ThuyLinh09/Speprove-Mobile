package com.example.speprove.presentation.screens.verify.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.example.speprove.R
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.speprove.presentation.components.AppButton
import com.example.speprove.presentation.screens.verify.VerifyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun VerifyRegisterBody(
    state: VerifyUiState,
    focusRequester: FocusRequester,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit
){
    Column(
        modifier = Modifier
            .fillMaxSize()
//            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        var otpValue by remember { mutableStateOf("") }
        var isOtpFilled by remember { mutableStateOf(false) }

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
            onOtpModified = { value, otpFilled ->
                otpValue = value
                isOtpFilled = otpFilled
                onOtpChange(value)
            }
        )

        Spacer(Modifier.height(72.dp))
        val errorMessage = when (val requestState = state.verifyState) {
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
            title = stringResource(id = R.string.verify),
            onClick = onVerify,
            onEnabled = true
        )
        Spacer(Modifier.height(24.dp))
        Row(
        ){
            Text(
                text = stringResource(R.string.didnt_receive_code) + " ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = stringResource(R.string.resend),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable{

                }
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
            state = VerifyUiState(otpText = ""),
            focusRequester = focusRequester,
            onOtpChange = {},
            onVerify = {}
        )
    }
}