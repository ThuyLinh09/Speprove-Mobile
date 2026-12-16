package com.example.speprove.presentation.screens.forgotPassword

import com.example.speprove.presentation.common.UiRequestState

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val otpResendAvailableAt: Long = 0L,
    val forgotPasswordState: UiRequestState = UiRequestState.Idle
){
    val isSendEnable: Boolean
        get() =
            email.isNotBlank() &&
            emailError == null
}
