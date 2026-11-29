package com.example.speprove.data.remote

import com.example.speprove.data.local.TokenStorage
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor (
    private val tokenStorage: TokenStorage
): Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request()
            .newBuilder()
            .addHeader("x-client-type", "mobile")

        val token = tokenStorage.getAccessToken()

        val path = chain.request().url.encodedPath
        val isAuthEndpoint =
            path.contains("auth/register")||
            path.contains("auth/google/mobile")||
            path.contains("auth/login")

        if(!token.isNullOrBlank() && !isAuthEndpoint) {
            builder.addHeader(
                "Authorization",
                "Bearer $token"
            )
        }

        return chain.proceed(builder.build())
    }

}