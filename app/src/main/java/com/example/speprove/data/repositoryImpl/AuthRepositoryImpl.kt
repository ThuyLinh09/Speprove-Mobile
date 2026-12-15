package com.example.speprove.data.repositoryImpl

import android.util.Log
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.PasswordAuthAttempt
import com.example.speprove.data.remote.TokenAuthenticator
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage,
    private val tokenAuthenticator: TokenAuthenticator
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
        val generation = tokenStorage.accountSessionGeneration() ?: return
        val request = RefreshTokenRequest(tokenStorage.getRefreshToken().orEmpty())
        try {
            withTimeoutOrNull(3_000L) {
                ApiRequest.requireSuccess { apiInterface.logout(request) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AuthRepository", "Remote logout failed: ${e.javaClass.simpleName}")
        } finally {
            tokenStorage.clearSessionIfCurrent(generation)
        }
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
        if (tokenStorage.hasPendingPasswordCheck()) {
            val generation = tokenStorage.accountSessionGeneration() ?: return null
            try {
                refreshSession()
            } catch (error: AppException) {
                if (!error.endsSession()) throw error
                if (tokenStorage.clearSessionIfCurrent(generation)) return null
            }
        }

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
        val auth = PasswordAuthAttempt()
        ApiRequest.requireSuccess(mapHttpError = { status, message ->
            when {
                status == 401 -> auth.failure
                status == 400 && message == "Current password is wrong" -> AppException.InvalidCurrentPassword
                else -> null
            }
        }) {
            apiInterface.changePassword(params, auth)
        }
    }

    override suspend fun setPassword(params: SetPasswordParams) {
        val auth = PasswordAuthAttempt()
        ApiRequest.requireSuccess(mapHttpError = { status, message ->
            when {
                status == 401 -> auth.failure
                status == 400 && message == "Account already has password" -> AppException.PasswordAlreadySet
                else -> null
            }
        }) {
            apiInterface.setPassword(params, auth)
        }
    }

    override suspend fun refreshSession() {
        val generation = tokenStorage.accountSessionGeneration() ?: throw AppException.TokenMissing
        tokenAuthenticator.refreshAccessToken()
        currentCoroutineContext().ensureActive()
        tokenStorage.clearPendingPasswordCheck(generation)
    }

}
