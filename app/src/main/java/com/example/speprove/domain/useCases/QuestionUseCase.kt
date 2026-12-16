package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getQuestionPage(params: GetQuestionsParams): Page<Question> =
        repository.getQuestionPage(params)

    suspend fun getPracticeQuestionGroup(forecastQuestionId: String): PracticeQuestionGroup =
        repository.getPracticeQuestionGroup(forecastQuestionId)

    suspend fun getAudioQuestion(questionId: String, voiceId: String): String =
        repository.getAudioUrl(questionId, voiceId)
}
