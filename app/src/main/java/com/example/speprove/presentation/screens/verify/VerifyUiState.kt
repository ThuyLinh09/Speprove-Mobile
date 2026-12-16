package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.presentation.common.UiRequestState

internal const val OTP_LENGTH = 6

data class VerifyUiState(
    val email: String = "",
    val type: OtpType = OtpType.REGISTER,
    val otpText: String = "",
    val requestState: UiRequestState = UiRequestState.Idle,
    val otpResent: Boolean = false,
    val resendSeconds: Int = 0,
    val verifySeconds: Int = 0
) {
    val error: AppException?
        get() = (requestState as? UiRequestState.Error)?.exception

    val registrationExpired: Boolean
        get() = type == OtpType.REGISTER && error == AppException.NotFound

    val alreadyVerified: Boolean
        get() = type == OtpType.REGISTER && error == AppException.Conflict

    val registrationClosed: Boolean
        get() = registrationExpired || alreadyVerified

    val verificationLocked: Boolean
        get() = verifySeconds > 0

    val canEdit: Boolean
        get() = email.isNotBlank() && !registrationClosed &&
            requestState != UiRequestState.Loading && requestState != UiRequestState.Success

    val canVerify: Boolean
        get() = canEdit && !verificationLocked && otpText.length == OTP_LENGTH &&
            otpText.all { it in '0'..'9' }

    val canResend: Boolean
        get() = canEdit && !verificationLocked && resendSeconds == 0
}
