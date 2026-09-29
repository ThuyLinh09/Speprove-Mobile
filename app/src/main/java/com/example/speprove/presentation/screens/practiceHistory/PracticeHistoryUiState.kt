package com.example.speprove.presentation.screens.practiceHistory

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.presentation.common.UiRequestState

data class PracticeHistoryUiState(
    val attempts: List<Attempt> = emptyList(),
    val selectedAttempt: Attempt? = null,
    val expandedId: String? = null,
    val practiceHistoryState: UiRequestState = UiRequestState.Idle
)