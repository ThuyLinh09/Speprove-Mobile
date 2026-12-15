package com.example.speprove.domain.validation

class EmailValidator {
    companion object {
        private val pattern = Regex("""\S+@\S+\.\S+""")

        fun normalize(email: String): String = email.trim().lowercase()

        fun isValid(email: String): Boolean = pattern.matches(email)
    }

    fun validate(email: String) : String?{
        if(email.isBlank()){
            return "Email không được để trống"
        }

        if (!isValid(email)) {
            return "Email không hợp lệ"
        }

        return null
    }
}
