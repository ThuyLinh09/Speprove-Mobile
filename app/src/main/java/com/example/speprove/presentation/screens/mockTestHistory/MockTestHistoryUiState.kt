package com.example.speprove.presentation.screens.mockTestHistory

import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.common.UiRequestState

data class MockTestHistoryUiState(
    val mockTestHistory: List<SpeakingSession> = emptyList(),
    val mockTestHistoryState: UiRequestState = UiRequestState.Idle,
    val mockTestHistoryTotal: Int = 0,
    val mockTestHistoryHasNext: Boolean = false,
    val mockTestHistoryLoadingMore: Boolean = false,
    val mockTestHistoryLoadMoreError: String? = null,
    val retryingSessionId: String? = null,
    val retryState: UiRequestState = UiRequestState.Idle,
)
