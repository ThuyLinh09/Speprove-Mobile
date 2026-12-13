package com.example.speprove.data.local

import android.content.Context
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PendingMockTestCreations @Inject constructor(
    @ApplicationContext context: Context,
    tokens: TokenStorage
) {
    private val preferences = context.getSharedPreferences("pending_mock_test_creations", Context.MODE_PRIVATE)
    private val accountId = tokens.getAccountId()

    fun contains(part: SpeakingSessionType): Boolean {
        val key = keyFor(part) ?: return false
        return preferences.getBoolean(key, false)
    }

    fun markPending(part: SpeakingSessionType) {
        val key = keyFor(part) ?: return
        preferences.edit().putBoolean(key, true).apply()
    }

    fun clear(part: SpeakingSessionType) {
        val key = keyFor(part) ?: return
        preferences.edit().remove(key).apply()
    }

    private fun keyFor(part: SpeakingSessionType): String? =
        accountId?.let { "$it:${part.value}" }
}
