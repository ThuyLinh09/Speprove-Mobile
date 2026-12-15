package com.example.speprove.presentation.screens.login

import androidx.annotation.StringRes
import com.example.speprove.presentation.common.UiRequestState

data class LoginUiState(
    val email: String = "",
    val password: String = "",

    @get:StringRes val emailError: Int? = null,
    @get:StringRes val passwordError: Int? = null,
    val retrySeconds: Int = 0,

    val loginState: UiRequestState = UiRequestState.Idle
) {
    val normalizedEmail: String
        get() = email.trim().lowercase()

    val isLoginEnable: Boolean
        get() =
            normalizedEmail.isNotEmpty() &&
            password.isNotBlank() &&
            emailError == null &&
            passwordError == null &&
            retrySeconds == 0
}
