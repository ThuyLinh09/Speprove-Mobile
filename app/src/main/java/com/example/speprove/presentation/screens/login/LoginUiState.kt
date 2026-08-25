package com.example.speprove.presentation.screens.login

import com.example.speprove.domain.exception.AppException

data class LoginUiState(
    val email: String = "",
    val emailError: String? = null,

    val password: String = "",
    val passwordError: String? = null,

    val isLoading: Boolean = false,
    val isLoginSuccess: Boolean = false,
    val error: AppException? = null
){
    val isLoginEnable: Boolean
        get() =
            email.isNotBlank() &&
            password.isNotBlank() &&
            emailError == null &&
            passwordError == null &&
            !isLoading
}
