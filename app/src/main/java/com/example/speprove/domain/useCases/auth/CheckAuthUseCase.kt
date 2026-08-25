package com.example.speprove.domain.useCases.auth

import android.util.Log
import com.example.speprove.domain.repository.AuthRepository
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

class CheckAuthUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(

    ): Boolean {
        val authData = repository.getAuthData() ?: return false

        return try {
            val format = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.US
            )

            format.timeZone = TimeZone.getTimeZone("UTC")

            val date = format.parse(authData.refreshTokenExpires)
            Log.d("TokenExpires", "Token Expires: $date")

            date != null && date.after(Date())
        } catch (e: Exception){
            false
        }
    }
}