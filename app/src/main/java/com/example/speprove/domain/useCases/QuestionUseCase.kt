package com.example.speprove.domain.useCases

import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.models.question.Question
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
    suspend fun getAudioQuestion(questionId: String, voiceId: String): AudioUrlResponse {
        return repository.getAudioUrl(questionId, voiceId)
    }
}