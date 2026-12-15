package com.example.speprove.presentation.screens.register

import androidx.annotation.StringRes
import com.example.speprove.presentation.common.UiRequestState

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",

    @get:StringRes val fullNameError: Int? = null,
    val emailError: String? = null,
    @get:StringRes val passwordError: Int? = null,
    val confirmPasswordError: String? = null,

    val registerState: UiRequestState = UiRequestState.Idle,
    val signedInWithGoogle: Boolean = false,
    val otpResendAvailableAt: Long = 0L
) {
    val isRegisterEnable: Boolean
        get() =
            fullName.isNotBlank() &&
            email.isNotBlank() &&
            password.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            fullNameError == null &&
            emailError == null &&
            passwordError == null &&
            confirmPasswordError == null &&
            registerState != UiRequestState.Loading &&
            registerState != UiRequestState.Success
}
