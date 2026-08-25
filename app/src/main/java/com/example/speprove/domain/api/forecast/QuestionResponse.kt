package com.example.speprove.domain.api.forecast

data class QuestionResponse(
    val id: String,
    val content: String,
    val part: Int,
    val status: Int,
    val topicId: String,
    val createdAt: String,
    val updatedAt: String
)
