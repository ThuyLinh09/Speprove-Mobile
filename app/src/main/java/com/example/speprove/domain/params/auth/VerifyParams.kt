package com.example.speprove.domain.params.auth

data class VerifyParams(
    val email: String,
    val otp: String
)
