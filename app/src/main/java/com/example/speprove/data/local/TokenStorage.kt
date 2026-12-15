package com.example.speprove.data.local

import android.content.SharedPreferences
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        editTokens(accessToken, refreshToken, refreshTokenExpiresAt, readAccountId(accessToken))
            .remove(PENDING_PASSWORD_CHECK)
            .remove(SELECTED_VOICE_ID)
            .apply()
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
        editTokens(accessToken, refreshToken, refreshTokenExpiresAt, accountId).apply()
        return true
    }

    private fun editTokens(
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String,
        accountId: String?
    ): SharedPreferences.Editor =
        prefs.edit()
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putString("refresh_token_expires", refreshTokenExpiresAt)
            .putString(ACCOUNT_ID_KEY, accountId)

    fun hasPendingPasswordCheck(): Boolean = prefs.getBoolean(PENDING_PASSWORD_CHECK, false)

    suspend fun markPasswordCheckPending(generation: Long) = withContext(Dispatchers.IO) {
        synchronized(this@TokenStorage) {
            check(generation == accountSessionGeneration()) { "Session changed before password update" }
            check(prefs.edit().putBoolean(PENDING_PASSWORD_CHECK, true).commit()) {
                "Could not persist pending password check"
            }
        }
    }

    @Synchronized
    fun clearPendingPasswordCheck(generation: Long) {
        if (generation == accountSessionGeneration()) prefs.edit().remove(PENDING_PASSWORD_CHECK).apply()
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

    @Synchronized
    fun saveSelectedVoiceId(voiceId: String?, generation: Long?) {
        if (generation == null || generation != accountSessionGeneration()) return
        prefs.edit().putString(SELECTED_VOICE_ID, voiceId?.takeIf { it.isNotBlank() }).apply()
    }

    fun getSelectedVoiceId(): String? {
        return prefs.getString(SELECTED_VOICE_ID, null)
    }

    @Synchronized
    fun clearSessionIfCurrent(generation: Long?): Boolean {
        if (generation == null || generation != accountSessionGeneration()) return false
        clear()
        return true
    }

    @Synchronized
    fun clear() {
        sessionGeneration++
        prefs.edit().clear().apply()
    }

    private companion object {
        const val SELECTED_VOICE_ID = "selected_voice_id"
        const val ACCOUNT_ID_KEY = "account_id"
        const val PENDING_PASSWORD_CHECK = "pending_password_session_check"
    }
}
