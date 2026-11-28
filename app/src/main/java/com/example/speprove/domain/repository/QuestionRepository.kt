package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion

interface QuestionRepository {
    suspend fun getListPart1Question(forecastId: String, topicId: String): List<Question>
    suspend fun getListPart2Question(forecastId: String, category: String): List<Question>

    suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): AudioUrlResponse
}