package com.example.speprove.domain.models.speakingSession

data class SpeakingSessionQuestion(
    val isFinished: Boolean,
    val instruction: String?,
    val mode: String?,
    val questionIndex: Int?,
    val totalQuestions: Int?,
    val question: MockTestQuestion?
)
