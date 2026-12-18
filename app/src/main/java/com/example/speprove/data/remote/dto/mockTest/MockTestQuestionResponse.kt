package com.example.speprove.data.remote.dto.mockTest

data class MockTestQuestionResponse(
    val id: String?,
    val questionId: String?,
    val part: Int,
    val content: String,
    val bulletPoints: List<String>?,
    val audioUrl: String?
)
