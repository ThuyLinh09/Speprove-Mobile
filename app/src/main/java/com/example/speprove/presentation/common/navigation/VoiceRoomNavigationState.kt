package com.example.speprove.presentation.common.navigation

import com.example.speprove.domain.models.voiceRoom.VoiceRoomConnection
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject

// Keeps connection credentials in memory while handing them to the room screen.
@ActivityRetainedScoped
class VoiceRoomNavigationState @Inject constructor() {
    private var pendingConnection: VoiceRoomConnection? = null
    private var exitMessageRes: Int? = null

    fun clear() {
        pendingConnection = null
        exitMessageRes = null
    }

    fun saveConnection(connection: VoiceRoomConnection) {
        pendingConnection = connection
        exitMessageRes = null
    }

    fun takeConnection(roomId: String): VoiceRoomConnection? {
        val connection = pendingConnection?.takeIf { it.room.id == roomId } ?: return null
        pendingConnection = null
        return connection
    }

    fun clearPendingConnection(roomId: String?) {
        if (pendingConnection?.room?.id == roomId) pendingConnection = null
    }

    fun setExitMessage(messageRes: Int?) {
        exitMessageRes = messageRes
    }

    fun takeExitMessage(): Int? = exitMessageRes.also { exitMessageRes = null }
}
