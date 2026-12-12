package com.example.speprove.domain.params.auth

data class ResendRegisterOtpParams(val email: String) {
    val type: String = "REGISTER"
}
