package com.example.speprove.data.remote.socket

internal object VoiceRoomSocketEvents {
    const val LOBBY_JOIN = "voice-room:lobby:join"
    const val LOBBY_LEAVE = "voice-room:lobby:leave"
    const val ROOM_JOIN = "voice-room:room:join"
    const val ROOM_LEAVE = "voice-room:room:leave"
    const val CHAT_SEND = "voice-room:chat:send"
    const val CHAT_MESSAGE = "voice-room:chat:message"
    const val ROOM_CREATED = "voice-room:created"
    const val ROOM_UPDATED = "voice-room:updated"
    const val ROOM_CLOSED = "voice-room:closed"
    const val DETAILS_UPDATED = "voice-room:details-updated"
    const val HOST_TRANSFERRED = "voice-room:host-transferred"
    const val MEMBER_JOINED = "voice-room:member-joined"
    const val MEMBER_LEFT = "voice-room:member-left"
    const val MEMBER_MUTED = "voice-room:member-muted"
    const val MEMBER_KICKED = "voice-room:member-kicked"
    const val QUESTION_PINNED = "voice-room:question:pinned"
    const val QUESTION_UNPINNED = "voice-room:question:unpinned"
}
