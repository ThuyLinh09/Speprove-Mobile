package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.api.ApiResponse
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
import com.example.speprove.domain.repository.AuthRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage
): AuthRepository {
    private fun handleError(response: Response<*>): Nothing {
        val errorBody = response.errorBody()?.string()

        if (errorBody.isNullOrBlank()) {
            throw Exception("Unknown error")
        }

        val apiError = try {
            Gson().fromJson(
                errorBody,
                ApiResponse::class.java
            )
        } catch (e: Exception) {
            throw Exception("Server error")
        }

        throw NetworkExceptionMapper.map(apiError.errorCode)
    }

    override suspend fun login(
        request: LoginRequest
    ){
        val response = apiInterface.login(request)


        if(response.isSuccessful){

            val body = response.body()
                ?: throw Exception("Empty response")
            val loginData = body.data
                ?: throw Exception("Empty login data")

            tokenStorage.saveTokens(
                accessToken = loginData.accessToken,
                refreshToken = loginData.refreshToken,
                refreshTokenExpiresAt = loginData.refreshTokenExpiresAt
            )
            return
        }
        handleError(response)
    }

    override suspend fun loginWithGoogle(request: GoogleLoginRequest) {
        val response = apiInterface.loginWithGoogle(request)
        if (response.isSuccessful) {
            val loginData = response.body()?.data ?: throw Exception("Empty login data")
            tokenStorage.saveTokens(
                accessToken = loginData.accessToken,
                refreshToken = loginData.refreshToken,
                refreshTokenExpiresAt = loginData.refreshTokenExpiresAt
            )
            return
        }
        handleError(response)
    }
    override suspend fun logout(){
        val response = apiInterface.logout()
        if (response.isSuccessful) {
            return
        }

        handleError(response)
    }

    override suspend fun register(request: RegisterRequest) {
        val response = apiInterface.register(request)
        if (response.isSuccessful) {
            return
        }

        handleError(response)
    }

    override suspend fun verifyRegister(request: VerifyRequest) {
        val response = apiInterface.verifyRegister(request)

        if(response.isSuccessful){
            return
        }

        handleError(response)
    }

    override suspend fun forgotPassword(request: ForgotPasswordRequest) {
        val response = apiInterface.forgotPassword(request)

        if(response.isSuccessful){
            return
        }

        handleError(response)
    }

    override suspend fun verifyForgotPassword(request: VerifyRequest): VerifyForgotPasswordResponse {
        val response = apiInterface.verifyForgotPassword(request)

        if(response.isSuccessful) {
            val body = response.body()
                ?: throw Exception("Empty response")
            val data = body.data
                ?: throw Exception("Empty data")
            return data
        }
        handleError(response)
    }

    override suspend fun resetPassword(request: ResetPasswordRequest) {
        val response = apiInterface.resetPassword(request)

        if(response.isSuccessful){
            return
        }
        handleError(response)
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
        val response = apiInterface.changePassword(request)

        if(response.isSuccessful){
            return
        }
        handleError(response)
    }

    override suspend fun setPassword(request: SetPasswordRequest) {
        val response = apiInterface.setPassword(request)

        if(response.isSuccessful){
            return
        }
        handleError(response)
    }

}