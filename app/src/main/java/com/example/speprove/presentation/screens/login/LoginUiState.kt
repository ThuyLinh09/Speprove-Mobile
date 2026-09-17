package com.example.speprove.presentation.screens.login

import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState

data class LoginUiState(
    val email: String = "",
    val password: String = "",

    val emailError: String? = null,
    val passwordError: String? = null,

    val loginState: UiRequestState = UiRequestState.Idle
){
    val isLoginEnable: Boolean
        get() =
            email.isNotBlank() &&
            password.isNotBlank() &&
            emailError == null &&
            passwordError == null
}
