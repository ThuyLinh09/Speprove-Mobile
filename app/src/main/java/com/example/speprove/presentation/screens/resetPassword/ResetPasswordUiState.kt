package com.example.speprove.presentation.screens.resetPassword

import androidx.annotation.StringRes
import com.example.speprove.presentation.common.UiRequestState

data class ResetPasswordUiState(
    val newPassword: String = "",
    val confirmPassword: String = "",

    @get:StringRes val newPasswordError: Int? = null,
    val confirmPasswordError: String? = null,

    val resetPasswordState: UiRequestState = UiRequestState.Idle
) {
    val isResetEnable: Boolean
        get() =
            newPassword.isNotBlank() &&
            confirmPassword.isNotBlank() &&
            newPasswordError == null &&
            confirmPasswordError == null
}
