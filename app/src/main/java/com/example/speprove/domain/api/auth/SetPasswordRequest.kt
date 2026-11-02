package com.example.speprove.domain.api.auth

data class SetPasswordRequest(
    val newPassword: String,
    val confirmPassword: String
)