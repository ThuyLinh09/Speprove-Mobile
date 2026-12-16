package com.example.speprove.presentation.screens.practiceHistory

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.presentation.common.UiRequestState

data class PracticeHistoryUiState(
    val selectedAttempt: Attempt? = null,
    val expandedId: String? = null,
    val attemptDetailState: UiRequestState = UiRequestState.Idle
)
