package com.example.speprove.domain.api.auth

data class ResetPasswordRequest(
    val newPassword: String,
    val confirmPassword: String,
    val resetToken: String
)