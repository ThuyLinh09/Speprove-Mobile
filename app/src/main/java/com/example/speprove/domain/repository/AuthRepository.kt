package com.example.speprove.domain.repository

import com.example.speprove.domain.api.auth.ChangePasswordRequest
import com.example.speprove.domain.api.auth.ForgotPasswordRequest
import com.example.speprove.domain.api.auth.LoginRequest
import com.example.speprove.domain.api.auth.GoogleLoginRequest
import com.example.speprove.domain.api.auth.RegisterRequest
import com.example.speprove.domain.api.auth.ResetPasswordRequest
import com.example.speprove.domain.api.auth.SetPasswordRequest
import com.example.speprove.domain.api.auth.VerifyForgotPasswordResponse
import com.example.speprove.domain.api.auth.VerifyRequest
import com.example.speprove.domain.models.auth.AuthData

interface AuthRepository {
    suspend fun login(
        request: LoginRequest
    )
    suspend fun loginWithGoogle(request: GoogleLoginRequest)
    suspend fun logout()
    suspend fun register(
        request: RegisterRequest
    )

    suspend fun verifyRegister(
        request: VerifyRequest
    )

    suspend fun forgotPassword(
        request: ForgotPasswordRequest
    )

    suspend fun verifyForgotPassword(
        request: VerifyRequest
    ): VerifyForgotPasswordResponse

    suspend fun resetPassword(
        request: ResetPasswordRequest
    )

    suspend fun getAuthData() : AuthData?

    suspend fun changePassword(
        request: ChangePasswordRequest
    )

    suspend fun setPassword(
        request: SetPasswordRequest
    )
}