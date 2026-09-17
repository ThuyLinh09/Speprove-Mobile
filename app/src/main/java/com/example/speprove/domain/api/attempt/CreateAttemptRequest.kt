package com.example.speprove.domain.api.attempt

import com.example.speprove.domain.models.question.SpeakingSessionMode

data class CreateAttemptRequest(
    val speakingSessionId: String? = null,
    val forecastQuestionId: String,
    val audioFileId: String,
    val mode: SpeakingSessionMode
)