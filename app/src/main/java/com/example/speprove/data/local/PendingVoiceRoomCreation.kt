package com.example.speprove.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject

class PendingVoiceRoomCreation @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("pending_voice_room_creation", Context.MODE_PRIVATE)

    fun hasPendingCreations(): Boolean = preferences.all.containsValue(true)

    fun contains(accountId: String): Boolean = preferences.getBoolean(accountId, false)

    fun markPending(accountId: String) {
        if (!preferences.edit().putBoolean(accountId, true).commit()) {
            throw IOException("Could not save pending room creation")
        }
    }

    fun clear(accountId: String) {
        preferences.edit().remove(accountId).apply()
    }
}
