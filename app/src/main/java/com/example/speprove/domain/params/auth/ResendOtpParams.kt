package com.example.speprove.domain.params.auth

enum class OtpType { REGISTER, FORGOT_PASSWORD }

data class ResendOtpParams(val email: String, val type: OtpType)
