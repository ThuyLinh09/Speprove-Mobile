package com.example.speprove.data.remote.dto.voiceRoom

data class VoiceRoomResponse(
    val id: String,
    val title: String,
    val topicType: String,
    val level: String,
    val maxParticipants: Int,
    val isPrivate: Boolean,
    val host: VoiceRoomUserResponse,
    val status: String,
    val currentParticipants: Int,
    val members: List<VoiceRoomUserResponse>?,
    val speakingPolicy: String,
    val questionPinPolicy: String,
    val createdAt: String,
    val pinCode: String? = null,
    val welcomeMessage: String? = null,
    val pinnedQuestion: PinnedQuestionResponse? = null
)

data class VoiceRoomUserResponse(val id: String, val name: String, val avatar: String?)
