package com.example.speprove.data.remote.dto.mockTest

import com.example.speprove.data.remote.dto.PaginationMeta
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.google.gson.annotations.SerializedName

data class SpeakingSessionResponse(
    @SerializedName(value = "id", alternate = ["_id"]) val id: String,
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
    val attempts: List<AttemptResponse>? = null
)

data class SpeakingSessionHistoryPageResponse(
    val items: List<SpeakingSessionResponse>,
    val pagination: PaginationMeta
)
