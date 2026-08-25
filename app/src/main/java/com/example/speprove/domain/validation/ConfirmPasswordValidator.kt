package com.example.speprove.domain.validation

class ConfirmPasswordValidator{
    fun validate(
        password: String,
        confirmPassword: String
    ): String? {
        if(confirmPassword.isBlank()){
            return "Vui lòng nhập mật khẩu xác nhận"
        }
        if(password != confirmPassword){
            return "Mật khẩu xác nhận không khớp"
        }
        return null
    }
}