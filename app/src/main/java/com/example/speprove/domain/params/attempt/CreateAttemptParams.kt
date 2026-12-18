package com.example.speprove.domain.params.attempt

import com.example.speprove.domain.models.speakingSession.SpeakingSessionMode

data class CreateAttemptParams(
    val speakingSessionId: String? = null,
    val forecastQuestionId: String,
    val audioFileId: String,
    val mode: SpeakingSessionMode
)
