package com.example.speprove.domain.validation

import android.util.Patterns
import javax.inject.Inject

class EmailValidator {
    fun validate(email: String) : String?{
        if(email.isBlank()){
            return "Email không được để trống"
        }

        if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            return "Email không hợp lệ"
        }

        return null
    }
}