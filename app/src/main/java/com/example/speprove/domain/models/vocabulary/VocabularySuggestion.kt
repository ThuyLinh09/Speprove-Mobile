package com.example.speprove.domain.models.vocabulary

data class VocabularySuggestion(
    val id: String,
    val questionId: String,
    val text: String,
    val type: VocabularySuggestionKind,
    val meaning: String,
    val example: String,
    val level: VocabularySuggestionLevel,
    val audioUrl: String? = null,
    val ipaUs: String? = null,
    val ipaUk: String? = null,
    val cefr: String? = null
)
