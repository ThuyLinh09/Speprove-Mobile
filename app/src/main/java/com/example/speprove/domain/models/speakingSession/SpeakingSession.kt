package com.example.speprove.domain.models.speakingSession

import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.pagination.Pagination

data class SpeakingSession(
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
    val attempts: List<Attempt> = emptyList()
)

data class SpeakingSessionHistoryPage(
    val items: List<SpeakingSession>,
    val pagination: Pagination
)
