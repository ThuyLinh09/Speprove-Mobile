package com.example.speprove.domain.params.auth

data class ChangePasswordParams(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)
