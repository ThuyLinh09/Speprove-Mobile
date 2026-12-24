package com.example.speprove.data.remote.dto.voiceRoom

import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomStatus
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

data class VoiceRoomResponse(
    val id: String,
    val title: String,
    val topicType: VoiceRoomTopicType?,
    val level: VoiceRoomLevel?,
    val maxParticipants: Int,
    val isPrivate: Boolean,
    val host: VoiceRoomUserResponse,
    val status: VoiceRoomStatus?,
    val currentParticipants: Int,
    val members: List<VoiceRoomUserResponse>?,
    val speakingPolicy: VoiceRoomPolicy?,
    val questionPinPolicy: VoiceRoomPolicy?,
    val createdAt: String,
    val inviteCode: String? = null,
    val welcomeMessage: String? = null,
    val pinnedQuestion: PinnedQuestionResponse? = null
)

data class VoiceRoomUserResponse(val id: String, val name: String, val avatar: String?)
