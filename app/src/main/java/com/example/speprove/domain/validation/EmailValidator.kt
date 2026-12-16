package com.example.speprove.domain.validation

object EmailValidator {
    private val pattern = Regex("""\S+@\S+\.\S+""")

    fun normalize(email: String): String = email.trim().lowercase()

    fun isValid(email: String): Boolean = pattern.matches(email)
}
