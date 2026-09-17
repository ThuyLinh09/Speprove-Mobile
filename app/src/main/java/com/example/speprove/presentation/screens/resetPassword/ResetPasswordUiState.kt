package com.example.speprove.presentation.screens.resetPassword

import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState

data class ResetPasswordUiState(
    val newPassword: String = "",
    val confirmPassword: String = "",

    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,

    val resetPasswordState: UiRequestState = UiRequestState.Idle,
    val resetToken: String = ""
) {
    val isResetEnable: Boolean
        get() =
            newPassword.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            newPasswordError == null &&
            confirmPasswordError == null
}