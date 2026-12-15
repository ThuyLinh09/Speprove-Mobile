package com.example.speprove.domain.repository

import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.params.auth.ResendRegisterOtpParams
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.domain.models.auth.AuthData

interface AuthRepository {
    suspend fun login(params: LoginParams)
    suspend fun loginWithGoogle(params: GoogleLoginParams)
    suspend fun register(params: RegisterParams): Int
    suspend fun resendRegisterOtp(params: ResendRegisterOtpParams): Int
    suspend fun verifyRegister(params: VerifyParams)
    suspend fun forgotPassword(params: ForgotPasswordParams)
    suspend fun verifyForgotPassword(params: VerifyParams): String
    suspend fun resetPassword(params: ResetPasswordParams)
    suspend fun changePassword(params: ChangePasswordParams)
    suspend fun setPassword(params: SetPasswordParams)
    suspend fun refreshSession()
    suspend fun logout()
    suspend fun getAuthData(): AuthData?
}
