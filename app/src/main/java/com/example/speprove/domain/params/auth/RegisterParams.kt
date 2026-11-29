package com.example.speprove.domain.params.auth

data class RegisterParams(
    val email: String,
    val password: String,
    val confirmPassword: String
)
