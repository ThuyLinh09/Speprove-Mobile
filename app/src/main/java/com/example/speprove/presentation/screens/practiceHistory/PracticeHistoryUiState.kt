package com.example.speprove.presentation.screens.practiceHistory

import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState

data class PracticeHistoryUiState(
    val attempts: List<Attempt> = emptyList(),
    val selectedAttempt: Attempt? = null,
    val expandedId: String? = null,
    val practiceHistoryState: UiRequestState = UiRequestState.Idle,
    val attemptDetailState: UiRequestState = UiRequestState.Idle,
    val audioPlayerState: AudioPlayerState = AudioPlayerState(),
    val audioState: AudioState = AudioState.IDLE,
    val expectedAudioUrl: String? = null,
    val expectedAudioState: UiRequestState = UiRequestState.Idle,
    val spokenAudioState: UiRequestState = UiRequestState.Idle
)
