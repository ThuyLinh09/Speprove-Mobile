package com.example.speprove.domain.useCases.forecast

import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class QuestionsUseCase @Inject constructor(
    private val repository: ForecastRepository
) {
    suspend operator fun invoke(topicId: String): List<Question> {
        return repository.getListQuestion(topicId)
    }
}