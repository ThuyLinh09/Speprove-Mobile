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
        val request = response.request
        val session = request.tag(RequestSession::class.java) ?: return null
        val authorization = request.header("Authorization") ?: return null
        val attempt = request.tag(PasswordAuthAttempt::class.java)
        val accessToken = try {
            runBlocking { refreshAccessToken(session.generation, authorization) }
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

        if (session.generation != tokenStorage.accountSessionGeneration()) return null
        return request.newBuilder()
            .tag(RequestSession::class.java, null)
            .header("Authorization", "Bearer $accessToken")
            .build()
    }

    suspend fun refreshAccessToken(generation: Long, authorization: String? = null): String {
        val previousToken = tokenStorage.getRefreshToken() ?: throw AppException.TokenMissing
        return refreshLock.withLock {
            if (generation != tokenStorage.accountSessionGeneration()) throw AppException.TokenMissing
            val accessToken = tokenStorage.getAccessToken() ?: throw AppException.TokenMissing
            if (previousToken != tokenStorage.getRefreshToken() ||
                (authorization != null && authorization != "Bearer $accessToken")
            ) {
                return@withLock accessToken
            }
            withContext(NonCancellable) {
                val tokens = try {
                    ApiRequest.requireData(mapHttpError = { status, message ->
                        when {
                            status == 404 && message == "User not found" -> AppException.SessionExpired
                            status == 403 && message == "Your account is not active" -> AppException.SessionExpired
                            else -> null
                        }
                    }) { apiInterface.refreshToken(RefreshTokenRequest(previousToken)) }
                } catch (error: AppException) {
                    val failure = if (error == AppException.InvalidToken) AppException.SessionExpired else error
                    if (failure.endsSession() || failure == AppException.AccountLocked) {
                        tokenStorage.invalidateSession(generation, failure)
                    }
                    throw failure
                }
                if (tokens.accessToken.isNullOrBlank() || tokens.refreshToken.isNullOrBlank() ||
                    tokens.refreshTokenExpiresAt.isNullOrBlank()
                ) throw AppException.InvalidServerResponse
                val saved = tokenStorage.refreshSession(
                    generation, previousToken, tokens.accessToken, tokens.refreshToken, tokens.refreshTokenExpiresAt
                )
                if (!saved) throw AppException.TokenMissing
                tokens.accessToken
            }
        }
    }
}
