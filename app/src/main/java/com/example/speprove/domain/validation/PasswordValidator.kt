package com.example.speprove.domain.validation

enum class PasswordError { REQUIRED, INVALID_FORMAT, TOO_MANY_BYTES }

object PasswordValidator {
    fun validate(value: String): PasswordError? = when {
        value.isBlank() -> PasswordError.REQUIRED
        value.length !in 8..72 || value.none { it in 'a'..'z' || it in 'A'..'Z' } ||
            value.none { it in '0'..'9' } || '_' in value -> PasswordError.INVALID_FORMAT
        value.toByteArray(Charsets.UTF_8).size > 72 -> PasswordError.TOO_MANY_BYTES
        else -> null
    }
}
