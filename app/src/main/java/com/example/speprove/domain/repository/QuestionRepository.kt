package com.example.speprove.domain.repository

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.params.question.GetQuestionsParams

interface QuestionRepository {
    suspend fun getQuestionPage(params: GetQuestionsParams): Page<Question>

    suspend fun getPracticeQuestionDetail(forecastQuestionId: String): PracticeQuestionDetail

    suspend fun getAudioUrl(questionId: String, voiceId: String): String
    suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>
    suspend fun getSuggestionAudio(suggestionId: String, voiceId: String): String
}
