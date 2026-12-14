package com.example.speprove.data.audio

data class VoiceRoomAudioState(
    val status: VoiceRoomAudioStatus = VoiceRoomAudioStatus.IDLE,
    val participants: List<VoiceRoomAudioParticipant> = emptyList(),
    val microphoneEnabled: Boolean = false,
    val canPublish: Boolean = false,
    val roomAudioMuted: Boolean = false,
    val disconnectReason: VoiceRoomDisconnectReason? = null,
    val playbackFailed: Boolean = false
)

data class VoiceRoomAudioParticipant(
    val id: String,
    val name: String,
    val isLocal: Boolean,
    val microphoneEnabled: Boolean,
    val isSpeaking: Boolean,
    val canPublish: Boolean? = null
)

enum class VoiceRoomAudioStatus { IDLE, CONNECTING, CONNECTED, RECONNECTING, DISCONNECTED }

enum class VoiceRoomDisconnectReason { CONNECTION_FAILED, CONNECTION_LOST, ROOM_CLOSED, REMOVED, DUPLICATE_IDENTITY }
