package com.example.speprove.domain.models.question

data class Question(
    val id: String,
    val content: String,
    val part: Int,
    val status: Int
)