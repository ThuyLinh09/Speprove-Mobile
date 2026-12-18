package com.example.speprove.presentation.screens.mockTestHistory

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListState

data class MockTestHistoryUiState(
    val history: PagedListState<SpeakingSession, Unit> = PagedListState(filter = Unit),
    val sessionRefreshError: AppException? = null,
    val retryingSessionId: String? = null,
    val retryState: UiRequestState = UiRequestState.Idle,
)
