package com.example.speprove.domain.params.auth

data class SetPasswordParams(
    val newPassword: String,
    val confirmPassword: String
)
