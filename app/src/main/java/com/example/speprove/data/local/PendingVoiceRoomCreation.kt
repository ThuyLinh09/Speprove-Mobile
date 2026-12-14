package com.example.speprove.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject

class PendingVoiceRoomCreation @Inject constructor(
    @ApplicationContext context: Context,
    private val tokens: TokenStorage
) {
    private val preferences = context.getSharedPreferences("pending_voice_room_creation", Context.MODE_PRIVATE)

    fun contains(): Boolean = tokens.getAccountId()?.let { preferences.getBoolean(it, false) } == true

    fun markPending() {
        val accountId = tokens.getAccountId() ?: throw IOException("Missing account ID")
        if (!preferences.edit().putBoolean(accountId, true).commit()) {
            throw IOException("Could not save pending room creation")
        }
    }

    fun clear() {
        tokens.getAccountId()?.let { preferences.edit().remove(it).apply() }
    }
}
