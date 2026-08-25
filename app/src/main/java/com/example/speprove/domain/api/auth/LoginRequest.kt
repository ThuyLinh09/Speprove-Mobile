package com.example.speprove.domain.api.auth

data class LoginRequest(
    val email: String,
    val password: String
)