package com.example.speprove.domain.api.auth

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)