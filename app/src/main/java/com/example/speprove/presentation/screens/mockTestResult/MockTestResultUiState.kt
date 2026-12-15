package com.example.speprove.presentation.screens.mockTestResult

import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.mockTestHistory.HistorySessionStatus

data class MockTestResultUiState(
    val resultState: UiRequestState = UiRequestState.Idle,
    val session: SpeakingSession? = null,

    val selectedAttempt: Attempt? = null,
    val expandedId: String? = null,
    val attemptDetailState: UiRequestState = UiRequestState.Idle,
    val audioPlayerState: AudioPlayerState = AudioPlayerState(),
    val recordedPlaybackErrorUrl: String? = null,
    val expectedAudioUrl: String? = null,
    val expectedAudioState: UiRequestState = UiRequestState.Idle,
    val spokenAudioState: UiRequestState = UiRequestState.Idle
) {
    val gradedResult
        get() = session?.takeIf { it.status == HistorySessionStatus.COMPLETED && it.refundedAt == null }
            ?.result?.takeIf { it.overall != null }
}
