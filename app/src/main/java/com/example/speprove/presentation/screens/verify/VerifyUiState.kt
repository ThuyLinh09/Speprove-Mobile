package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.UiRequestState

data class VerifyUiState(
    val email: String = "",
    val otpText: String = "",

    val verifyState: UiRequestState = UiRequestState.Idle,
    val resetToken: String = ""
)