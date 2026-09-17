package com.example.speprove.domain.repository

import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.models.suggestion.VocabularySuggestion

interface QuestionRepository {
    suspend fun getListQuestion(topicId: String): List<Question>
    suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
}