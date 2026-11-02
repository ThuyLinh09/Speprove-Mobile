package com.example.speprove.data.local

import android.content.SharedPreferences
import android.util.Log
import javax.inject.Inject

class TokenStorage @Inject constructor(
    private val prefs: SharedPreferences
) {
    fun saveTokens(
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String
    ){
        prefs.edit()
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putString("refresh_token_expires", refreshTokenExpiresAt)
            .apply()
    }

    fun getAccessToken(): String? {
        return prefs.getString("access_token", null)
    }

    fun getRefreshToken(): String? {
        return prefs.getString("refresh_token", null)
    }

    fun getRefreshTokenExpired(): String? {
        return prefs.getString("refresh_token_expires", null)
    }

    fun saveSelectedVoiceId(voiceId: String) {
        prefs.edit().putString("selected_voice_id", voiceId).apply()
    }

    fun getSelectedVoiceId(): String? {
        return prefs.getString("selected_voice_id", null)
    }

    fun clear(){
        prefs.edit().clear().apply()
    }
}
