package com.example.speprove.presentation.screens.resetPassword

import com.example.speprove.domain.exception.AppException

data class ResetPasswordUiState(
    val newPassword: String = "",
    val newPasswordError: String? = null,
    val confirmPassword: String = "",
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val isResetSuccess: Boolean = false,
    val error: AppException? = null,
    val resetToken: String = ""
) {
    val isResetEnable: Boolean
        get() =
            newPassword.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            newPasswordError == null &&
            confirmPasswordError == null &&
            !isLoading
}