package com.example.speprove.data.remote.dto.question

data class VocabularySuggestionResponse(
    val id: String,
    val questionId: String,
    val text: String,
    val type: String,
    val meaning: String,
    val example: String,
    val level: String
)