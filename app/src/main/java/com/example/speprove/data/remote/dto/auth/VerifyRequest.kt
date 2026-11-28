package com.example.speprove.data.remote.dto.auth

data class VerifyRequest(
    val email: String,
    val otp: String
)