package com.example.speprove.domain.api.mockTest

data class SpeakingSessionResponse(
    val id: String,
    val userId: String,
    val forecastId: String,
    val voiceId: String?,
    val type: String,
    val status: String,
    val result: SpeakingSessionResult?,
    val startedAt: String?,
    val finishedAt: String?,
    val refundedAt: String?,
    val scoringQueuedAt: String?,
    val retryCount: Int?,
//    val attempts: List<AttemptResponseDto>?
)

data class SpeakingSessionResult(
    val fluency: Double?,
    val lexical: Double?,
    val grammar: Double?,
    val pronunciation: Double?,
    val overall: Double?
)
