package com.example.speprove.domain.useCases

import android.util.Log
import com.example.speprove.data.remote.dto.auth.ChangePasswordRequest
import com.example.speprove.data.remote.dto.auth.ForgotPasswordRequest
import com.example.speprove.data.remote.dto.auth.LoginRequest
import com.example.speprove.data.remote.dto.auth.GoogleLoginRequest
import com.example.speprove.data.remote.dto.auth.RegisterRequest
import com.example.speprove.data.remote.dto.auth.ResetPasswordRequest
import com.example.speprove.data.remote.dto.auth.SetPasswordRequest
import com.example.speprove.data.remote.dto.auth.VerifyForgotPasswordResponse
import com.example.speprove.data.remote.dto.auth.VerifyRequest
import com.example.speprove.domain.repository.AuthRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

class AuthUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend fun checkAuth(): Boolean {
        val authData = repository.getAuthData() ?: return false

        return try {
            val format = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.US
            )

            format.timeZone = TimeZone.getTimeZone("UTC")

            val date = format.parse(authData.refreshTokenExpires)
            Log.d("TokenExpires", "Token Expires: $date")

            date != null && date.after(Date())
        } catch (e: Exception){
            false
        }
    }

    suspend fun forgotPassword(
        request: ForgotPasswordRequest
    ){
        return repository.forgotPassword(request)
    }

    suspend fun login(
        request: LoginRequest
    ){
        return repository.login(request)
    }

    suspend fun loginWithGoogle(request: GoogleLoginRequest) {
        repository.loginWithGoogle(request)
    }

    suspend fun logout(){
        return repository.logout()
    }

    suspend fun register(
        request: RegisterRequest
    ) {
        return repository.register(request)
    }

    suspend fun resetPassword(
        request: ResetPasswordRequest
    ){
        return repository.resetPassword(request)
    }

    suspend fun verifyForgotPassword(
        request: VerifyRequest
    ): VerifyForgotPasswordResponse {
        return repository.verifyForgotPassword(request)
    }

    suspend fun verifyRegister(
        request: VerifyRequest
    ){
        return repository.verifyRegister(request)
    }

    suspend fun changePassword(
        request: ChangePasswordRequest
    ){
        return repository.changePassword(request)
    }

    suspend fun setPassword(
        request: SetPasswordRequest
    ){
        return repository.setPassword(request)
    }
}