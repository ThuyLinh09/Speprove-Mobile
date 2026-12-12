package com.example.speprove.presentation.screens.verify

import com.example.speprove.presentation.common.UiRequestState

internal const val OTP_LENGTH = 6

data class VerifyUiState(
    val email: String = "",
    val otpText: String = "",

    val verifyState: UiRequestState = UiRequestState.Idle,
    val resendState: UiRequestState = UiRequestState.Idle,
    val resendSeconds: Int = 0
) {
    val canVerify: Boolean
        get() = email.isNotBlank() && otpText.length == OTP_LENGTH &&
            otpText.all { it in '0'..'9' } &&
            verifyState != UiRequestState.Loading && shouldAllowResendOrVerify

    val canResend: Boolean
        get() = email.isNotBlank() && resendSeconds == 0 &&
            verifyState != UiRequestState.Loading && shouldAllowResendOrVerify

    private val shouldAllowResendOrVerify: Boolean
        get() = verifyState != UiRequestState.Success && resendState != UiRequestState.Loading
}
