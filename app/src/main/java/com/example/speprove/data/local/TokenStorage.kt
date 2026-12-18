package com.example.speprove.data.local

import android.content.SharedPreferences
import android.util.Base64
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.auth.AuthData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStorage @Inject constructor(
    private val prefs: SharedPreferences
) {
    private val _sessionChanges = MutableStateFlow(0L)
    val sessionChanges = _sessionChanges.asStateFlow()
    private val sessionGeneration get() = _sessionChanges.value
    private val _sessionFailure = MutableStateFlow<AppException?>(null)
    val sessionFailure = _sessionFailure.asStateFlow()

    @Synchronized
    fun startSession(
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String
    ) {
        _sessionFailure.value = null
        editTokens(accessToken, refreshToken, refreshTokenExpiresAt, readAccountId(accessToken))
            .remove(PENDING_PASSWORD_CHECK)
            .remove(SELECTED_VOICE_ID)
            .apply()
        _sessionChanges.value++
    }

    @Synchronized
    fun refreshSession(
        generation: Long,
        previousRefreshToken: String,
        accessToken: String,
        refreshToken: String,
        refreshTokenExpiresAt: String
    ): Boolean {
        if (generation != sessionGeneration || getRefreshToken() != previousRefreshToken) return false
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
            .putString(ACCESS_TOKEN, accessToken)
            .putString(REFRESH_TOKEN, refreshToken)
            .putString(REFRESH_TOKEN_EXPIRES, refreshTokenExpiresAt)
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

    fun getAccessToken(): String? = prefs.getString(ACCESS_TOKEN, null)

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
    internal fun getAccountIdForSession(generation: Long?): String? {
        if (generation == null || generation != sessionGeneration) return null
        return getAccountId()
    }

    @Synchronized
    fun saveAccountId(accountId: String, generation: Long?) {
        if (generation == null || generation != accountSessionGeneration() || accountId.isBlank()) return
        prefs.edit().putString(ACCOUNT_ID_KEY, accountId).apply()
    }

    private fun readClaims(accessToken: String): JSONObject? {
        val payload = accessToken.split('.', limit = 3).getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE), Charsets.UTF_8)
            JSONObject(json)
        }.getOrNull()
    }

    private fun readAccountId(accessToken: String): String? {
        val claims = readClaims(accessToken) ?: return null
        return (claims.opt("id") as? String)?.takeIf { it.isNotBlank() }
            ?: (claims.opt("_id") as? String)?.takeIf { it.isNotBlank() }
    }

    fun getRefreshToken(): String? = prefs.getString(REFRESH_TOKEN, null)

    @Synchronized
    fun getAuthData(): AuthData? {
        val token = getAccessToken()?.takeIf { it.isNotBlank() } ?: return null
        if (getRefreshToken().isNullOrBlank()) return null
        val refreshExpires = prefs.getString(REFRESH_TOKEN_EXPIRES, null) ?: return null
        val accessExpires = readClaims(token)?.optLong("exp", 0L) ?: 0L
        return AuthData(
            refreshTokenExpires = refreshExpires,
            requiresRefresh = hasPendingPasswordCheck() || accessExpires <= System.currentTimeMillis() / 1000L
        )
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
    fun invalidateSession(generation: Long, error: AppException) {
        if (clearSessionIfCurrent(generation)) _sessionFailure.value = error
    }

    fun consumeSessionFailure(error: AppException) = _sessionFailure.compareAndSet(error, null)

    @Synchronized
    fun clearSessionIfCurrent(generation: Long?): Boolean {
        if (generation == null || generation != accountSessionGeneration()) return false
        clear()
        return true
    }

    @Synchronized
    fun clear() {
        prefs.edit().clear().apply()
        _sessionChanges.value++
    }

    private companion object {
        const val ACCESS_TOKEN = "access_token"
        const val REFRESH_TOKEN = "refresh_token"
        const val REFRESH_TOKEN_EXPIRES = "refresh_token_expires"
        const val SELECTED_VOICE_ID = "selected_voice_id"
        const val ACCOUNT_ID_KEY = "account_id"
        const val PENDING_PASSWORD_CHECK = "pending_password_session_check"
    }
}
