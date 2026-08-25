package com.example.speprove.presentation.screens.register

import com.example.speprove.domain.exception.AppException

data class RegisterUiState(
    val email: String = "",
    val emailError: String? = null,

    val password: String = "",
    val passwordError: String? = null,

    val confirmPassword: String = "",
    val confirmPasswordError: String? = null,

    val isLoading: Boolean = false,
    val isRegisterSuccess: Boolean = false,
    val error: AppException? = null
) {
    val isRegisterEnable: Boolean
        get() =
            email.isNotBlank() &&
            password.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            emailError == null &&
            passwordError == null &&
            confirmPasswordError == null &&
            !isLoading
}