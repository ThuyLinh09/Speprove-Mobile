package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.auth.ChangePasswordRequest
import com.example.speprove.data.remote.dto.auth.ForgotPasswordRequest
import com.example.speprove.data.remote.dto.auth.LoginRequest
import com.example.speprove.data.remote.dto.auth.GoogleLoginRequest
import com.example.speprove.data.remote.dto.auth.RegisterRequest
import com.example.speprove.data.remote.dto.auth.ResetPasswordRequest
import com.example.speprove.data.remote.dto.auth.SetPasswordRequest
import com.example.speprove.data.remote.dto.auth.VerifyForgotPasswordResponse
import com.example.speprove.data.remote.dto.auth.VerifyRequest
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