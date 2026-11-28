package com.example.speprove.domain.useCases

import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class VocabularySuggestionsUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend operator fun invoke(questionId: String): List<VocabularySuggestion> {
        return repository.getListVocabularySuggestion(questionId)
    }
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): AudioUrlResponse{
        return repository.getSuggestionAudio(suggestionId, voiceId)
    }
}