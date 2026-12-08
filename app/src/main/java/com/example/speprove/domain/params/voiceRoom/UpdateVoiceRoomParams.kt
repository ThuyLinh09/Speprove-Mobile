package com.example.speprove.domain.params.voiceRoom

import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomPolicy
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

data class UpdateVoiceRoomParams(
    val title: String? = null,
    val topicType: VoiceRoomTopicType? = null,
    val level: VoiceRoomLevel? = null,
    val maxParticipants: Int? = null,
    val isPrivate: Boolean? = null,
    val pinCode: String? = null,
    val speakingPolicy: VoiceRoomPolicy? = null,
    val questionPinPolicy: VoiceRoomPolicy? = null,
    // Null omits this field; an empty string clears the welcome message.
    val welcomeMessage: String? = null
)
