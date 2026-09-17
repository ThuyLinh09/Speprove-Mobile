package com.example.speprove.domain.api.suggestion

import com.example.speprove.domain.models.suggestion.VocabularySuggestionKind
import com.example.speprove.domain.models.suggestion.VocabularySuggestionLevel

data class VocabularySuggestionResponse(
    val id: String,
    val questionId: String,
    val text: String,
    val type: String,
    val meaning: String,
    val example: String,
    val level: String
)