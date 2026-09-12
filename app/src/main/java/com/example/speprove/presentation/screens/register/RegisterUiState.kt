package com.example.speprove.presentation.screens.register

import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState

data class RegisterUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",

    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,

    val registerState: UiRequestState = UiRequestState.Idle
) {
    val isRegisterEnable: Boolean
        get() =
            email.isNotBlank() &&
            password.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            emailError == null &&
            passwordError == null &&
            confirmPasswordError == null
}