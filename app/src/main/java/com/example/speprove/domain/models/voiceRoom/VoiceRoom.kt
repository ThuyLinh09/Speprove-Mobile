package com.example.speprove.domain.models.voiceRoom

data class VoiceRoom(
    val id: String,
    val title: String,
    val topicType: VoiceRoomTopicType,
    val level: VoiceRoomLevel,
    val maxParticipants: Int,
    val isPrivate: Boolean,
    val host: VoiceRoomHost,
    val status: VoiceRoomStatus,
    val currentParticipants: Int,
    val members: List<VoiceRoomMember>,
    val speakingPolicy: VoiceRoomPolicy,
    val questionPinPolicy: VoiceRoomPolicy,
    val createdAt: String,
    val inviteCode: String? = null,
    val welcomeMessage: String? = null,
    val pinnedQuestion: PinnedQuestion? = null
)

data class VoiceRoomHost(val id: String, val name: String, val avatar: String?)

data class VoiceRoomMember(val id: String, val name: String, val avatar: String?)
