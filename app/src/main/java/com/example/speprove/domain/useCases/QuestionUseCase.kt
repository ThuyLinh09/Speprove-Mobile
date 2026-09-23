package com.example.speprove.domain.useCases

import com.example.speprove.domain.api.question.AudioUrlResponse
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getListQuestion(forecastId: String, topicId: String): List<Question> {
        return repository.getListQuestion(forecastId, topicId)
    }
    suspend fun getAudioQuestion(questionId: String, voiceId: String): AudioUrlResponse {
        return repository.getAudioUrl(questionId, voiceId)
    }
}