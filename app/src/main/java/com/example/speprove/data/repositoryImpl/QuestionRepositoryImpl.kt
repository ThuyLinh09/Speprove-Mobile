package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.question.QuestionsMapper
import com.example.speprove.data.mapper.question.VocabularySuggestionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): QuestionRepository {
    override suspend fun getListPart1Question(forecastId: String, topicId: String): List<Question> {
        val data = ApiRequest.requireData {
            apiInterface.getListPart1Question(forecastId, topicId, 1)
        }
        return QuestionsMapper.mapList(data)
    }

    override suspend fun getListPart2Question(forecastId: String, category: String): List<Question> {
        val data = ApiRequest.requireData {
            apiInterface.getListPart2Question(forecastId, category, "2,3")
        }
        return QuestionsMapper.mapList(data)
    }

    override suspend fun getAudioUrl(questionId: String, voiceId: String): String {
        val data = ApiRequest.requireData { apiInterface.getUrlAudio(questionId, voiceId) }
        return data.audioUrl
    }

    override suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion> {
        val data = ApiRequest.requireData { apiInterface.getVocabularySuggestion(questionId) }
        return VocabularySuggestionMapper.mapList(data)
    }

    override suspend fun getSuggestionAudio(
        suggestionId: String,
        voiceId: String
    ): String {
        val data = ApiRequest.requireData { apiInterface.getSuggestionAudio(suggestionId, voiceId) }
        return data.audioUrl
    }
}
