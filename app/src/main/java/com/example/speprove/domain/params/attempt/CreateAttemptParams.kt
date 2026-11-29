package com.example.speprove.domain.params.attempt

data class CreateAttemptParams(
    val speakingSessionId: String? = null,
    val forecastQuestionId: String,
    val audioFileId: String,
    val mode: String
)
