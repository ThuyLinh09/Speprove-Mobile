package com.example.speprove.data.remote.dto.auth

data class ResetPasswordRequest(
    val newPassword: String,
    val confirmPassword: String,
    val resetToken: String
)