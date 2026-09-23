package com.example.speprove.domain.repository

import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.question.VocabularySuggestion

interface QuestionRepository {
    suspend fun getListQuestion(forecastId: String, topicId: String): List<Question>
    suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): AudioUrlResponse
}