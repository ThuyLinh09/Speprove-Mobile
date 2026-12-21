package com.example.speprove.data.remote.dto.question

import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel

data class VocabularySuggestionResponse(
    val id: String,
    val questionId: String,
    val text: String,
    val type: VocabularySuggestionKind?,
    val meaning: String,
    val example: String,
    val level: VocabularySuggestionLevel?,
    val ipaUs: String?,
    val ipaUk: String?,
    val cefr: String?
)
