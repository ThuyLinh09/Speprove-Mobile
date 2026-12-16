package com.example.speprove.domain.repository

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion

interface QuestionRepository {
    suspend fun getQuestionPage(
        forecastId: String, part: Int, topicId: String?, category: String?,
        page: Int, limit: Int, search: String
    ): Page<Question>

    suspend fun getPracticeQuestionGroup(forecastQuestionId: String): PracticeQuestionGroup

    suspend fun getAudioUrl(questionId: String, voiceId: String): String
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): String
}
