package com.example.speprove.domain.models.speakingSession

import com.example.speprove.domain.models.attempt.Attempt

data class SpeakingSession(
    val id: String,
    val userId: String,
    val forecastId: String,
    val voiceId: String?,
    val type: SpeakingSessionType?,
    val status: SpeakingSessionStatus,
    val result: SpeakingSessionResult?,
    val startedAt: String?,
    val finishedAt: String?,
    val refundedAt: String?,
    val attempts: List<Attempt> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val totalQuestions: Int = 0,
    val failures: List<MockTestFailure> = emptyList()
) {
    val hasFinishedAnswering: Boolean
        get() = status == SpeakingSessionStatus.PROCESSING ||
            status == SpeakingSessionStatus.COMPLETED ||
            status == SpeakingSessionStatus.FAILED
}

data class MockTestFailure(
    val attemptId: String,
    val code: String
)

enum class SpeakingSessionStatus {
    NOT_STARTED,
    IN_PROGRESS,
    PROCESSING,
    COMPLETED,
    FAILED,
    UNKNOWN
}
