package com.example.speprove.presentation.screens.mockTestResult

import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.presentation.common.UiRequestState

data class MockTestResultUiState(
    val resultState: UiRequestState = UiRequestState.Idle,
    val session: SpeakingSession? = null
) {
    val gradedResult
        get() = session?.takeIf { it.status == SpeakingSessionStatus.COMPLETED && it.refundedAt == null }
            ?.result?.takeIf { it.overall != null }
}
