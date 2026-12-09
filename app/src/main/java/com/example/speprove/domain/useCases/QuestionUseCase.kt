package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.question.QuestionPage
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getListPart1Question(forecastId: String, topicId: String): List<Question> {
        return repository.getListPart1Question(forecastId, topicId)
    }
    suspend fun getListPart2Question(forecastId: String, category: String): List<Question> {
        return repository.getListPart2Question(forecastId, category)
    }
    suspend fun getQuestionPage(
        forecastId: String, part: Int, topicId: String?, category: String?,
        page: Int, limit: Int, search: String
    ): QuestionPage = repository.getQuestionPage(forecastId, part, topicId, category, page, limit, search)

    suspend fun getPracticeGroup(forecastId: String, forecastQuestionId: String): List<Question> =
        repository.getPracticeGroup(forecastId, forecastQuestionId)

    suspend fun getAudioQuestion(questionId: String, voiceId: String): String {
        return repository.getAudioUrl(questionId, voiceId)
    }
}
