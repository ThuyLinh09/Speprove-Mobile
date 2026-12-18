package com.example.speprove.data.remote.dto.mockTest

import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.speakingSession.MockTestFailure

data class SpeakingSessionResponse(
    val id: String,
    val userId: String,
    val forecastId: String,
    val voiceId: String?,
    val type: SpeakingSessionType?,
    val status: SpeakingSessionStatus?,
    val result: SpeakingSessionResult?,
    val startedAt: String?,
    val finishedAt: String?,
    val refundedAt: String?,
    val currentQuestionIndex: Int,
    val totalQuestions: Int,
    val failures: List<MockTestFailure>?,
    val attempts: List<AttemptResponse>? = null
)
