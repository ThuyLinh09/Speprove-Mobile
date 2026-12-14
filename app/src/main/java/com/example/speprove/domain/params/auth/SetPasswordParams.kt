package com.example.speprove.domain.params.auth

data class SetPasswordParams(
    val password: String,
    val confirmPassword: String
)
