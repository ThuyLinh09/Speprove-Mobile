package com.example.speprove.domain.api.auth

data class VerifyRequest(
    val email: String,
    val otp: String
)