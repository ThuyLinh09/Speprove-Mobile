package com.example.speprove.domain.models.auth

data class AuthData(
    val refreshTokenExpires: String,
    val requiresRefresh: Boolean
)
