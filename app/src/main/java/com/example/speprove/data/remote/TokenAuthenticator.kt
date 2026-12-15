package com.example.speprove.data.remote

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import com.example.speprove.domain.exception.AppException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.net.SocketTimeoutException

class PasswordAuthAttempt {
    internal var refreshAttempted = false
    internal var failure: AppException? = null
}

class TokenAuthenticator(
    private val tokenStorage: TokenStorage,
    private val apiInterface: RefreshApiInterface
) : Authenticator {
    private val refreshLock = Mutex()

    override fun authenticate(
        route: Route?,
        response: Response
    ): Request? {
        val attempt = response.request.tag(PasswordAuthAttempt::class.java)
        if (attempt?.refreshAttempted == true) return null
        attempt?.refreshAttempted = true
        val accessToken = try {
            runBlocking { refreshAccessToken() }
        } catch (error: AppException) {
            if (attempt != null) {
                attempt.failure = if (error.endsSession()) error else AppException.RefreshFailed(error)
                return null
            }
            when (error) {
                AppException.NetworkUnavailable -> throw IOException(error)
                AppException.ServiceTimeout -> throw SocketTimeoutException()
                else -> return null
            }
        }

        return response.request.newBuilder()
            .header("Authorization", "Bearer $accessToken")
            .build()
    }

    suspend fun refreshAccessToken(): String {
        val generation = tokenStorage.accountSessionGeneration() ?: throw AppException.TokenMissing
        val previousToken = tokenStorage.getRefreshToken() ?: throw AppException.TokenMissing
        return refreshLock.withLock {
            if (generation != tokenStorage.accountSessionGeneration()) throw AppException.TokenMissing
            if (previousToken != tokenStorage.getRefreshToken()) {
                return@withLock tokenStorage.getAccessToken() ?: throw AppException.TokenMissing
            }
            withContext(NonCancellable) {
                val tokens = try {
                    ApiRequest.requireData { apiInterface.refreshToken(RefreshTokenRequest(previousToken)) }
                } catch (error: AppException) {
                    if (error == AppException.InvalidToken) throw AppException.SessionExpired
                    throw error
                }
                if (tokens.accessToken.isNullOrBlank() || tokens.refreshToken.isNullOrBlank() ||
                    tokens.refreshTokenExpiresAt.isNullOrBlank()
                ) throw AppException.InvalidServerResponse
                val saved = tokenStorage.refreshSession(
                    previousToken, tokens.accessToken, tokens.refreshToken, tokens.refreshTokenExpiresAt
                )
                if (!saved) throw AppException.TokenMissing
                tokens.accessToken
            }
        }
    }
}
