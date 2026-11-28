package com.example.speprove.domain.useCases

import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import android.util.Log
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

    suspend fun login(params: LoginParams) {
        repository.login(params)
    }

    suspend fun loginWithGoogle(params: GoogleLoginParams) {
        repository.loginWithGoogle(params)
    }

    suspend fun register(params: RegisterParams) {
        repository.register(params)
    }

    suspend fun verifyRegister(params: VerifyParams) {
        repository.verifyRegister(params)
    }

    suspend fun forgotPassword(params: ForgotPasswordParams) {
        repository.forgotPassword(params)
    }

    suspend fun verifyForgotPassword(params: VerifyParams): String {
        return repository.verifyForgotPassword(params)
    }

    suspend fun resetPassword(params: ResetPasswordParams) {
        repository.resetPassword(params)
    }

    suspend fun changePassword(params: ChangePasswordParams) {
        repository.changePassword(params)
    }

    suspend fun setPassword(params: SetPasswordParams) {
        repository.setPassword(params)
    }

    suspend fun logout() {
        repository.logout()
    }
}
