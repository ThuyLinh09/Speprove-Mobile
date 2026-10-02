package com.example.speprove.domain.api.question

data class QuestionResponse(
    val id: String,
    val questionId: String,
    val content: String,
    val part: Int,
    val order: Int,
    val prev: Int,
    val next: Int
)