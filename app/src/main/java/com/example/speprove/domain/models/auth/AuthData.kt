package com.example.speprove.domain.models.auth

data class AuthData(
    val accessToken: String,
    val refreshToken: String,
    val refreshTokenExpires: String
)