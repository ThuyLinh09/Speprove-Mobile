package com.example.speprove.domain.repository

import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.question.QuestionPage
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion

interface QuestionRepository {
    suspend fun getListPart1Question(forecastId: String, topicId: String): List<Question>
    suspend fun getListPart2Question(forecastId: String, category: String): List<Question>

    suspend fun getQuestionPage(
        forecastId: String, part: Int, topicId: String?, category: String?,
        page: Int, limit: Int, search: String
    ): QuestionPage

    suspend fun getPracticeGroup(forecastId: String, forecastQuestionId: String): List<Question>

    suspend fun getAudioUrl(questionId: String, voiceId: String): String
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): String
}
