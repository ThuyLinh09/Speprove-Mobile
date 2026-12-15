package com.example.speprove.domain.useCases

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.params.auth.ResendRegisterOtpParams
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.repository.AuthRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.text.ParsePosition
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
        currentCoroutineContext().ensureActive()

        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        val position = ParsePosition(0)
        val expiresAt = format.parse(authData.refreshTokenExpires, position) ?: return false
        if (position.index != authData.refreshTokenExpires.length || !expiresAt.after(Date())) return false
        if (!authData.requiresRefresh) return true
        return try {
            repository.refreshSession()
            true
        } catch (error: AppException) {
            if (error.endsSession() || error == AppException.AccountLocked || error == AppException.TokenMissing) {
                false
            } else {
                throw error
            }
        }
    }

    suspend fun login(params: LoginParams) {
        repository.login(params)
    }

    suspend fun loginWithGoogle(params: GoogleLoginParams) {
        repository.loginWithGoogle(params)
    }

    suspend fun register(params: RegisterParams): Int = repository.register(params)

    suspend fun resendRegisterOtp(email: String): Int =
        repository.resendRegisterOtp(ResendRegisterOtpParams(email))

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

    suspend fun refreshSession() = repository.refreshSession()

    suspend fun logout() {
        repository.logout()
    }
}
