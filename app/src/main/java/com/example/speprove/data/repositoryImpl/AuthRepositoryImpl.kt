package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.auth.ChangePasswordRequest
import com.example.speprove.data.remote.dto.auth.ForgotPasswordRequest
import com.example.speprove.data.remote.dto.auth.LoginRequest
import com.example.speprove.data.remote.dto.auth.LoginResponse
import com.example.speprove.data.remote.dto.auth.GoogleLoginRequest
import com.example.speprove.data.remote.dto.auth.RegisterRequest
import com.example.speprove.data.remote.dto.auth.ResetPasswordRequest
import com.example.speprove.data.remote.dto.auth.SetPasswordRequest
import com.example.speprove.data.remote.dto.auth.VerifyForgotPasswordResponse
import com.example.speprove.data.remote.dto.auth.VerifyRequest
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.auth.AuthData
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage
): AuthRepository {
    override suspend fun login(request: LoginRequest) {
        saveLoginTokens(ApiRequest.requireData { apiInterface.login(request) })
    }

    override suspend fun loginWithGoogle(request: GoogleLoginRequest) {
        saveLoginTokens(ApiRequest.requireData { apiInterface.loginWithGoogle(request) })
    }

    private fun saveLoginTokens(loginData: LoginResponse) {
        if (loginData.accessToken.isNullOrBlank() ||
            loginData.refreshToken.isNullOrBlank() ||
            loginData.refreshTokenExpiresAt.isNullOrBlank()
        ) {
            throw AppException.InvalidServerResponse
        }

        tokenStorage.saveTokens(
            accessToken = loginData.accessToken,
            refreshToken = loginData.refreshToken,
            refreshTokenExpiresAt = loginData.refreshTokenExpiresAt
        )
    }

    override suspend fun logout(){
        ApiRequest.requireSuccess { apiInterface.logout() }
        tokenStorage.clear()
    }

    override suspend fun register(request: RegisterRequest) {
        ApiRequest.requireSuccess { apiInterface.register(request) }
    }

    override suspend fun verifyRegister(request: VerifyRequest) {
        ApiRequest.requireSuccess { apiInterface.verifyRegister(request) }
    }

    override suspend fun forgotPassword(request: ForgotPasswordRequest) {
        ApiRequest.requireSuccess { apiInterface.forgotPassword(request) }
    }

    override suspend fun verifyForgotPassword(request: VerifyRequest): VerifyForgotPasswordResponse {
        val data = ApiRequest.requireData { apiInterface.verifyForgotPassword(request) }
        if (data.resetToken.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data
    }

    override suspend fun resetPassword(request: ResetPasswordRequest) {
        ApiRequest.requireSuccess { apiInterface.resetPassword(request) }
    }

    override suspend fun getAuthData(): AuthData? {
        val accessToken = tokenStorage.getAccessToken()
        val refreshToken = tokenStorage.getRefreshToken()
        val refreshTokenExpires = tokenStorage.getRefreshTokenExpired()

        if(
            accessToken == null ||
            refreshToken == null ||
            refreshTokenExpires == null
        ){
            return null
        }

        return AuthData(accessToken, refreshToken, refreshTokenExpires)
    }

    override suspend fun changePassword(request: ChangePasswordRequest) {
        ApiRequest.requireSuccess { apiInterface.changePassword(request) }
    }

    override suspend fun setPassword(request: SetPasswordRequest) {
        ApiRequest.requireSuccess { apiInterface.setPassword(request) }
    }

}
