package com.example.speprove.domain.models.vocabulary

enum class VocabularySuggestionKind(val value: String) {
    WORD("word"),
    NOUN("noun"),
    VERB("verb"),
    ADJECTIVE("adjective"),
    ADVERB("adverb"),
    PREPOSITION("preposition"),
    CONJUNCTION("conjunction"),
    PHRASAL_VERB("phrasal_verb"),
    PHRASE("phrase"),
    IDIOM("idiom")
}
