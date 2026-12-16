package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getQuestionPage(
        forecastId: String, part: Int, topicId: String?, category: String?,
        page: Int, limit: Int, search: String
    ): Page<Question> = repository.getQuestionPage(forecastId, part, topicId, category, page, limit, search)

    suspend fun getPracticeQuestionGroup(forecastQuestionId: String): PracticeQuestionGroup =
        repository.getPracticeQuestionGroup(forecastQuestionId)

    suspend fun getAudioQuestion(questionId: String, voiceId: String): String {
        return repository.getAudioUrl(questionId, voiceId)
    }
}
