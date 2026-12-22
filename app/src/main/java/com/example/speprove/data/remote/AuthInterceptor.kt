package com.example.speprove.data.remote

import com.example.speprove.data.local.TokenStorage
import okhttp3.Interceptor
import okhttp3.Response

class RequestSession internal constructor(val generation: Long)

class AuthInterceptor(private val tokenStorage: TokenStorage) : Interceptor {
    private val publicRoutes = setOf(
        REGISTER, LOGIN, GOOGLE_MOBILE_LOGIN, RESEND_OTP, VERIFY_REGISTER,
        FORGOT_PASSWORD, VERIFY_FORGOT_PASSWORD, RESET_PASSWORD, PRICING
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val builder = request.newBuilder().header("x-client-type", "mobile")
        if (publicRoutes.none { request.url.encodedPath.endsWith("/$it") }) {
            synchronized(tokenStorage) {
                val generation = tokenStorage.accountSessionGeneration()
                val expected = request.tag(RequestSession::class.java)
                if (expected != null && expected.generation != generation) {
                    throw java.io.IOException("Account session changed")
                }
                val token = tokenStorage.getAccessToken()
                if (generation != null && !token.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer $token")
                        .tag(RequestSession::class.java, RequestSession(generation))
                }
            }
        }
        return chain.proceed(builder.build())
    }
}
