package com.example.speprove.domain.params.voiceRoom

import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

data class CreateVoiceRoomParams(
    val title: String,
    val topicType: VoiceRoomTopicType = VoiceRoomTopicType.FREE_TALK,
    val level: VoiceRoomLevel = VoiceRoomLevel.ALL,
    val maxParticipants: Int = 2,
    val isPrivate: Boolean = false,
    val pinCode: String? = null
)
