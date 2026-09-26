package com.example.speprove.domain.api.auth

data class RefreshTokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val refreshTokenExpiresAt: String
)