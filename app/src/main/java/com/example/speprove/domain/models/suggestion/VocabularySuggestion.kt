package com.example.speprove.domain.models.suggestion

import com.example.speprove.domain.models.suggestion.VocabularySuggestionKind
import com.example.speprove.domain.models.suggestion.VocabularySuggestionLevel

data class VocabularySuggestion(
    val id: String,
    val questionId: String,
    val text: String,
    val type: VocabularySuggestionKind,
    val meaning: String,
    val example: String,
    val level: VocabularySuggestionLevel
)