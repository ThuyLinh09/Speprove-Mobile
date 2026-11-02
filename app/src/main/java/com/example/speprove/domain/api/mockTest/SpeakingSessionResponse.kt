package com.example.speprove.domain.api.mockTest

import com.example.speprove.domain.api.PaginationMeta

data class SpeakingSessionResponse(
    val id: String,
    val userId: String,
    val forecastId: String,
    val voiceId: String?,
    val type: String,
    val status: Int,
    val result: SpeakingSessionResult?,
    val startedAt: String?,
    val finishedAt: String?,
    val refundedAt: String?,
    val scoringQueuedAt: String?,
    val retryCount: Int?,
//    val attempts: List<AttemptResponseDto>?
)

data class SpeakingSessionHistoryPage(
    val items: List<SpeakingSessionResponse>,
    val pagination: PaginationMeta
)

data class SpeakingSessionResult(
    val fluency: Double?,
    val lexical: Double?,
    val grammar: Double?,
    val pronunciation: Double?,
    val overall: Double?
)
