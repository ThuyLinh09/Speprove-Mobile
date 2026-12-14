package com.example.speprove.data.remote

import android.util.Log
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.dto.auth.RefreshTokenRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokenStorage: TokenStorage,
    private val apiInterface: RefreshApiInterface
) : Authenticator {

    override fun authenticate(
        route: Route?,
        response: Response
    ): Request? {

        val refreshToken = tokenStorage.getRefreshToken()
            ?: return null
        val refreshResponse = runBlocking {
            apiInterface.refreshToken(
                RefreshTokenRequest(refreshToken)
            )
        }

        if (!refreshResponse.isSuccessful) {
            return null
        }

        val apiResponse = refreshResponse.body()
            ?: return null

        val body = apiResponse.data
            ?: return null

        val refreshed = tokenStorage.refreshSession(
            previousRefreshToken = refreshToken,
            accessToken = body.accessToken,
            refreshToken = body.refreshToken,
            refreshTokenExpiresAt = body.refreshTokenExpiresAt
        )
        if (!refreshed) return null

        return response.request
            .newBuilder()
            .header(
                "Authorization",
                "Bearer ${body.accessToken}"
            )
            .build()
    }
}
