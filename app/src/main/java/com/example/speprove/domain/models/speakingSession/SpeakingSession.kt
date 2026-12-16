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
    val scoringQueuedAt: String?,
    val retryCount: Int?,
    val attempts: List<Attempt> = emptyList()
) {
    val hasFinishedAnswering: Boolean
        get() = status == SpeakingSessionStatus.PROCESSING ||
            status == SpeakingSessionStatus.COMPLETED ||
            status == SpeakingSessionStatus.FAILED
}

enum class SpeakingSessionStatus(val value: Int) {
    NOT_STARTED(0),
    IN_PROGRESS(1),
    PROCESSING(2),
    COMPLETED(3),
    FAILED(4),
    UNKNOWN(-1)
}
