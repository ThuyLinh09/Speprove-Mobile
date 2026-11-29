package com.example.speprove.domain.params.auth

data class ResetPasswordParams(
    val newPassword: String,
    val confirmPassword: String,
    val resetToken: String
)
