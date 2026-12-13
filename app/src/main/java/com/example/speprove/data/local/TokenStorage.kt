package com.example.speprove.data.local

import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject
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

    fun getAccountId(): String? {
        val payload = getAccessToken()?.split('.')?.getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE), Charsets.UTF_8)
            JSONObject(json).getString("_id").takeIf { it.isNotBlank() }
        }.getOrNull()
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
