package com.example.speprove.domain.models.speakingSession

data class MockTestQuestion(
    val id: String,
    val questionId: String,
    val part: Int,
    val content: String,
    val bulletPoints: List<String>,
    val audioUrl: String?
)
