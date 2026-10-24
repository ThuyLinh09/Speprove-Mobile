package com.example.speprove.domain.api.mockTest

data class MockTestQuestionResponse(
    val id: String,
    val questionId: String,
    val part: Int,
    val content: String,
    val bulletPoints: List<String>,
    val audioUrl: String?
)
