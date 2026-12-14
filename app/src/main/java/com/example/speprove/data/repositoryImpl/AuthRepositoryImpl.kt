package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.params.auth.ChangePasswordParams
import com.example.speprove.domain.params.auth.ForgotPasswordParams
import com.example.speprove.domain.params.auth.LoginParams
import com.example.speprove.data.remote.dto.auth.LoginResponse
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.domain.params.auth.GoogleLoginParams
import com.example.speprove.domain.params.auth.RegisterParams
import com.example.speprove.domain.params.auth.ResendRegisterOtpParams
import com.example.speprove.domain.params.auth.ResetPasswordParams
import com.example.speprove.domain.params.auth.SetPasswordParams
import com.example.speprove.domain.params.auth.VerifyParams
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.auth.AuthData
import com.example.speprove.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage
): AuthRepository {
    override suspend fun login(params: LoginParams) {
        val data = ApiRequest.requireData { apiInterface.login(params) }
        saveLoginTokens(data)
    }

    override suspend fun loginWithGoogle(params: GoogleLoginParams) {
        val data = ApiRequest.requireData { apiInterface.loginWithGoogle(params) }
        saveLoginTokens(data)
    }

    private fun saveLoginTokens(loginData: LoginResponse) {
        if (loginData.accessToken.isNullOrBlank() ||
            loginData.refreshToken.isNullOrBlank() ||
            loginData.refreshTokenExpiresAt.isNullOrBlank()
        ) {
            throw AppException.InvalidServerResponse
        }

        tokenStorage.startSession(
            accessToken = loginData.accessToken,
            refreshToken = loginData.refreshToken,
            refreshTokenExpiresAt = loginData.refreshTokenExpiresAt
        )
    }

    override suspend fun logout() {
        val request = RefreshTokenRequest(tokenStorage.getRefreshToken().orEmpty())
        ApiRequest.requireSuccess { apiInterface.logout(request) }
        tokenStorage.clear()
    }

    override suspend fun register(params: RegisterParams): Int {
        return ApiRequest.requireBody {
            apiInterface.register(params)
        }.data?.cooldownSeconds ?: 0
    }

    override suspend fun resendRegisterOtp(params: ResendRegisterOtpParams): Int {
        return ApiRequest.requireData { apiInterface.resendRegisterOtp(params) }.cooldownSeconds
    }

    override suspend fun verifyRegister(params: VerifyParams) {
        ApiRequest.requireSuccess {
            apiInterface.verifyRegister(params)
        }
    }

    override suspend fun forgotPassword(params: ForgotPasswordParams) {
        ApiRequest.requireSuccess {
            apiInterface.forgotPassword(params)
        }
    }

    override suspend fun verifyForgotPassword(params: VerifyParams): String {
        val data = ApiRequest.requireData { apiInterface.verifyForgotPassword(params) }
        if (data.resetToken.isNullOrBlank()) throw AppException.InvalidServerResponse
        return data.resetToken
    }

    override suspend fun resetPassword(params: ResetPasswordParams) {
        ApiRequest.requireSuccess {
            apiInterface.resetPassword(params)
        }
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

    override suspend fun changePassword(params: ChangePasswordParams) {
        ApiRequest.requireSuccess(mapHttpError = { status, message ->
            if (status == 400 && message == "Current password is wrong") {
                AppException.InvalidCurrentPassword
            } else null
        }) {
            apiInterface.changePassword(params)
        }
    }

    override suspend fun setPassword(params: SetPasswordParams) {
        ApiRequest.requireSuccess {
            apiInterface.setPassword(params)
        }
    }

}
