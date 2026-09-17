package com.example.speprove.domain.models.question

enum class VocabularySuggestionKind(val value: String) {
    WORD("word"),
    PHRASE("phrase"),
    IDIOM("idiom");

    companion object {
        fun fromValue(value: String): VocabularySuggestionKind {
            return entries.first { it.value == value }
        }
    }
}