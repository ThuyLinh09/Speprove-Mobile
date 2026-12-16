package com.example.speprove.presentation.screens.resetPassword

import androidx.annotation.StringRes
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState

internal fun AppException.isResetResultUncertain(): Boolean =
    this == AppException.NetworkUnavailable || this == AppException.ServiceTimeout ||
        this == AppException.InvalidServerResponse

data class ResetPasswordUiState(
    val newPassword: String = "",
    val confirmPassword: String = "",
    @get:StringRes val newPasswordError: Int? = null,
    @get:StringRes val confirmPasswordError: Int? = null,
    val resetPasswordState: UiRequestState = UiRequestState.Idle,
    val retrySeconds: Int = 0,
    val requiresNewCode: Boolean = false,
    val resetUnconfirmed: Boolean = false
) {
    val canEdit: Boolean
        get() = !requiresNewCode && resetPasswordState != UiRequestState.Loading &&
            resetPasswordState != UiRequestState.Success

    val canSubmit: Boolean
        get() = canEdit && retrySeconds == 0 && newPassword.isNotBlank() &&
            newPassword == confirmPassword && newPasswordError == null && confirmPasswordError == null
}
