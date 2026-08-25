package com.example.speprove.data.remote

import android.content.SharedPreferences
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor (
    private val prefs : SharedPreferences
): Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request()
            .newBuilder()
            .addHeader("x-client-type", "mobile")

        val token = prefs.getString("token", null)

        val path = chain.request().url.encodedPath
        val isAuthEndpoint =
            path.contains("auth/register")||
            path.contains("auth/google")||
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