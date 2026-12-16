package com.example.speprove.presentation.screens.register

import androidx.annotation.StringRes
import com.example.speprove.domain.validation.EmailValidator
import com.example.speprove.presentation.common.UiRequestState

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",

    @get:StringRes val fullNameError: Int? = null,
    @get:StringRes val emailError: Int? = null,
    @get:StringRes val passwordError: Int? = null,
    @get:StringRes val confirmPasswordError: Int? = null,

    val registerState: UiRequestState = UiRequestState.Idle,
    val retrySeconds: Int = 0,
    val signedInWithGoogle: Boolean = false,
    val otpResendAvailableAt: Long = 0L
) {
    val normalizedEmail: String
        get() = EmailValidator.normalize(email)

    val isRegisterEnable: Boolean
        get() =
            fullName.isNotBlank() &&
            normalizedEmail.isNotEmpty() &&
            password.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            fullNameError == null &&
            emailError == null &&
            passwordError == null &&
            confirmPasswordError == null &&
            retrySeconds == 0 &&
            registerState != UiRequestState.Loading &&
            registerState != UiRequestState.Success
}
