package com.example.speprove.domain.useCases

import com.example.speprove.domain.api.forecast.AudioUrlResponse
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionUseCase @Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun getListQuestion(topicId: String): List<Question> {
        return repository.getListQuestion(topicId)
    }
    suspend fun getAudioQuestion(questionId: String, voiceId: String): AudioUrlResponse {
        return repository.getAudioUrl(questionId, voiceId)
    }
}