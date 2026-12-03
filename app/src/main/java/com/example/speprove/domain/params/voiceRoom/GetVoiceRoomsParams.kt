package com.example.speprove.domain.params.voiceRoom

import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType

data class GetVoiceRoomsParams(
    val page: Int = 1,
    val limit: Int = 12,
    val search: String = "",
    val topicType: VoiceRoomTopicType? = null,
    val level: VoiceRoomLevel? = null
)
