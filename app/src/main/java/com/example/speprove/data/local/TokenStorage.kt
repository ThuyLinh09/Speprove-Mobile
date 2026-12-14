package com.example.speprove.data.local

import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStorage @Inject constructor(
    private val prefs: SharedPreferences
) {
    private var sessionGeneration = 0L

    @Synchronized
    fun startSession(
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String
    ) {
        sessionGeneration++
        saveTokens(accessToken, refreshToken, refreshTokenExpiresAt, readAccountId(accessToken))
    }

    @Synchronized
    fun refreshSession(
        previousRefreshToken: String,
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String
    ): Boolean {
        if (getRefreshToken() != previousRefreshToken) return false
        val accountId = readAccountId(accessToken) ?: getAccountId()
        saveTokens(accessToken, refreshToken, refreshTokenExpiresAt, accountId)
        return true
    }

    private fun saveTokens(
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String,
        accountId: String?
    ) {
        prefs.edit()
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putString("refresh_token_expires", refreshTokenExpiresAt)
            .putString(ACCOUNT_ID_KEY, accountId)
            .apply()
    }

    fun getAccessToken(): String? {
        return prefs.getString("access_token", null)
    }

    @Synchronized
    fun getAccountId(): String? {
        val accessToken = getAccessToken() ?: return null
        return prefs.getString(ACCOUNT_ID_KEY, null) ?: readAccountId(accessToken)?.also {
            prefs.edit().putString(ACCOUNT_ID_KEY, it).apply()
        }
    }

    @Synchronized
    fun accountSessionGeneration(): Long? = sessionGeneration.takeIf { getAccessToken() != null }

    @Synchronized
    fun saveAccountId(accountId: String, generation: Long?) {
        if (generation == null || generation != accountSessionGeneration() || accountId.isBlank()) return
        prefs.edit().putString(ACCOUNT_ID_KEY, accountId).apply()
    }

    private fun readAccountId(accessToken: String): String? {
        val payload = accessToken.split('.', limit = 3).getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE), Charsets.UTF_8)
            (JSONObject(json).opt("_id") as? String)?.takeIf { it.isNotBlank() }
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

    @Synchronized
    fun clear() {
        sessionGeneration++
        prefs.edit().clear().apply()
    }

    private companion object {
        const val ACCOUNT_ID_KEY = "account_id"
    }
}
