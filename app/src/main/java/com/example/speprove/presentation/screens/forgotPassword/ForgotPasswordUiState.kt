package com.example.speprove.presentation.screens.forgotPassword

import androidx.annotation.StringRes
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.UiRequestState

data class ForgotPasswordUiState(
    val email: String = "",
    @get:StringRes val emailError: Int? = null,
    val retrySeconds: Int = 0,
    val otpResendAvailableAt: Long = 0L,
    val forgotPasswordState: UiRequestState = UiRequestState.Idle
) {
    val normalizedEmail: String
        get() = EmailValidator.normalize(email)

    val canEdit: Boolean
        get() = forgotPasswordState != UiRequestState.Loading && forgotPasswordState != UiRequestState.Success

    val canSend: Boolean
        get() = canEdit && normalizedEmail.isNotEmpty() && emailError == null && retrySeconds == 0
}
