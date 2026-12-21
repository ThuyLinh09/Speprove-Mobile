package com.example.speprove.presentation.screens.leaderboard

import com.example.speprove.domain.models.attempt.LeaderboardEntry
import com.example.speprove.presentation.common.UiRequestState

data class LeaderboardUiState(
    val band: Int,
    val entries: List<LeaderboardEntry> = emptyList(),
    val expandedId: String? = null,
    val playbackErrorUrl: String? = null,
    val request: UiRequestState = UiRequestState.Loading
)
