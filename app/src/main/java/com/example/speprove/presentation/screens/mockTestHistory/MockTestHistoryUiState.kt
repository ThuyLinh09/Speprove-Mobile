package com.example.speprove.presentation.screens.mockTestHistory

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.common.UiRequestState

internal object HistorySessionStatus {
    const val NOT_STARTED = 0
    const val IN_PROGRESS = 1
    const val PROCESSING = 2
    const val COMPLETED = 3
    const val FAILED = 4
}

data class MockTestHistoryUiState(
    val mockTestHistory: List<SpeakingSession> = emptyList(),
    val mockTestHistoryState: UiRequestState = UiRequestState.Idle,
    val mockTestHistoryTotal: Int = 0,
    val mockTestHistoryHasNext: Boolean = false,
    val mockTestHistoryLoadingMore: Boolean = false,
    val mockTestHistoryLoadMoreError: AppException? = null,
    val sessionRefreshError: AppException? = null,
    val retryingSessionId: String? = null,
    val retryState: UiRequestState = UiRequestState.Idle,
)
