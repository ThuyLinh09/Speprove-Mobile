package com.example.speprove.data.remote.dto.auth

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)