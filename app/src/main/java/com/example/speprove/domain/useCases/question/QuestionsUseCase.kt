package com.example.speprove.domain.useCases.question

import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.repository.ForecastRepository
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionsUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend operator fun invoke(topicId: String): List<Question> {
        return repository.getListQuestion(topicId)
    }
}