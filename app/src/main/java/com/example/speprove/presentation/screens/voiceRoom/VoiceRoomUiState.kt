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
    val roomsState: UiRequestState = UiRequestState.Idle,
    val realtimeState: UiRequestState = UiRequestState.Idle,
    val showCreateDialog: Boolean = false,
    val showExistingRoomDialog: Boolean = false,
    val creationUncertain: Boolean = false,
    val checkingCreatedRoom: Boolean = false,
    val creationCheckMessageRes: Int? = null,
    val createdRoom: VoiceRoom? = null,
    val pinRoom: VoiceRoom? = null,
    val createState: UiRequestState = UiRequestState.Idle,
    val joinState: UiRequestState = UiRequestState.Idle,
    val joinErrorRes: Int? = null,
    val joinedRoomId: String? = null,
    val messageRes: Int? = null
) {
    val isBusy: Boolean
        get() = createState == UiRequestState.Loading || joinState == UiRequestState.Loading ||
            joinedRoomId != null
}
