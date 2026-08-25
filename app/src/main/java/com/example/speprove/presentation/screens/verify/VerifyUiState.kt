package com.example.speprove.presentation.screens.verify

import com.example.speprove.domain.exception.AppException

data class VerifyUiState(
    val email: String = "",
    val otpText: String = "",
    val error: AppException? = null,
    val isLoading: Boolean = false,
    val isVerifySuccess: Boolean = false,
    val resetToken: String = ""
)