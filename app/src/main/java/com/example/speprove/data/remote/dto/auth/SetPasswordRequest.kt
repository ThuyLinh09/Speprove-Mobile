package com.example.speprove.data.remote.dto.auth

data class SetPasswordRequest(
    val newPassword: String,
    val confirmPassword: String
)