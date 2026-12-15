package com.example.speprove.domain.validation

enum class ConfirmPasswordError { REQUIRED, MISMATCH }

object ConfirmPasswordValidator {
    fun validate(password: String, confirmPassword: String): ConfirmPasswordError? = when {
        confirmPassword.isBlank() -> ConfirmPasswordError.REQUIRED
        password != confirmPassword -> ConfirmPasswordError.MISMATCH
        else -> null
    }
}
