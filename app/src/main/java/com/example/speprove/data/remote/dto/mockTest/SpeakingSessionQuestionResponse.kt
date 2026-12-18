package com.example.speprove.data.remote.dto.mockTest

data class SpeakingSessionQuestionResponse(
    val isFinished: Boolean,
    val instruction: String?,
    val questionIndex: Int?,
    val totalQuestions: Int?,
    val question: MockTestQuestionResponse?
)
