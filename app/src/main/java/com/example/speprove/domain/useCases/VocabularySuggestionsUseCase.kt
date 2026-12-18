package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class VocabularySuggestionsUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getSuggestions(questionId: String): List<VocabularySuggestion> =
        repository.getListVocabularySuggestion(questionId)

    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): String =
        repository.getSuggestionAudio(suggestionId, voiceId)
}
