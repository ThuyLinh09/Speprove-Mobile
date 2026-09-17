package com.example.speprove.domain.useCases.question

import com.example.speprove.domain.models.suggestion.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class VocabularySuggestionsUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend operator fun invoke(questionId: String): List<VocabularySuggestion> {
        return repository.getListVocabularySuggestion(questionId)
    }
}