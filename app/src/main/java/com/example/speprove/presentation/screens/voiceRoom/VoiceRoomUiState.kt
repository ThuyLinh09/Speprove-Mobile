package com.example.speprove.presentation.screens.voiceRoom

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.VoiceRoom
import com.example.speprove.domain.models.voiceRoom.VoiceRoomLevel
import com.example.speprove.domain.models.voiceRoom.VoiceRoomTopicType
import com.example.speprove.presentation.common.UiRequestState

data class VoiceRoomFilter(
    val topicType: VoiceRoomTopicType? = null,
    val level: VoiceRoomLevel? = null
)

data class VoiceRoomUiState(
    val rooms: List<VoiceRoom> = emptyList(),
    val search: String = "",
    val filter: VoiceRoomFilter = VoiceRoomFilter(),
    val total: Int = 0,
    val hasNext: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: AppException? = null,
    val roomsState: UiRequestState = UiRequestState.Idle
)
