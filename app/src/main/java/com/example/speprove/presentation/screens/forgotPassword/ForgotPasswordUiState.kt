package com.example.speprove.presentation.screens.forgotPassword

import com.example.speprove.domain.exception.AppException

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val isLoading: Boolean = false,
    val error: AppException? = null,
    val isSendSuccess: Boolean = false
){
    val isSendEnable: Boolean
        get() =
            email.isNotBlank() &&
            emailError == null &&
            !isLoading
}
