package com.example.speprove.domain.api.auth

data class RegisterRequest(
    val email: String,
    val password: String,
    val confirmPassword: String
)