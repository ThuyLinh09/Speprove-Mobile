package com.example.speprove.domain.models.suggestion

enum class VocabularySuggestionLevel(val value: String) {
    BASIC("basic"),
    INTERMEDIATE("intermediate"),
    ADVANCED("advanced");

    companion object {
        fun fromValue(value: String): VocabularySuggestionLevel {
            return entries.first { it.value == value }
        }
    }
}