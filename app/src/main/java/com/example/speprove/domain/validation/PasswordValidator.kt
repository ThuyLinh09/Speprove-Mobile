package com.example.speprove.domain.validation

import java.util.regex.Pattern

class PasswordValidator {

    private val passwordPattern = Pattern.compile(
        "^(?=.*[a-zA-Z])(?=.*\\d).{8,}$"
    )

    fun validate(password: String) : String? {
        if(password.isBlank()){
            return "Mật khẩu không được để trống"
        }

        if (!passwordPattern.matcher(password).matches()) {
            return "Mật khẩu phải có ít nhất 8 ký tự, gồm chữ cái và chữ số"
        }

        return null
    }
}