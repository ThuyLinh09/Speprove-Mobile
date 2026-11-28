package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.question.QuestionsMapper
import com.example.speprove.data.mapper.question.VocabularySuggestionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.question.AudioUrlResponse
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import com.google.gson.Gson
import retrofit2.Response
import javax.inject.Inject

class QuestionRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): QuestionRepository {
    private fun handleError(response: Response<*>): Nothing {
        val errorBody = response.errorBody()?.string()

        if (errorBody.isNullOrBlank()) {
            throw Exception("Unknown error")
        }

        val apiError = try {
            Gson().fromJson(
                errorBody,
                ApiResponse::class.java
            )
        } catch (e: Exception) {
            throw Exception("Server error")
        }

        throw NetworkExceptionMapper.map(apiError.errorCode)
    }
    override suspend fun getListPart1Question(forecastId: String, topicId: String): List<Question> {
        val response = apiInterface.getListPart1Question(forecastId, topicId,1)
        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val listQuestionData = body.data ?: throw Exception("Empty data")
            return QuestionsMapper.mapList(listQuestionData)
        }

        handleError(response)
    }

    override suspend fun getListPart2Question(forecastId: String, category: String): List<Question> {
        val response = apiInterface.getListPart2Question(forecastId, category,"2,3")
        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val listQuestionData = body.data ?: throw Exception("Empty data")
            return QuestionsMapper.mapList(listQuestionData)
        }

        handleError(response)
    }

    override suspend fun getAudioUrl(questionId: String, voiceId: String): AudioUrlResponse {
        val response = apiInterface.getUrlAudio(questionId, voiceId)

        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val audioUrlData = body.data
                ?: throw Exception("Empty data")
            return audioUrlData
        }
        handleError(response)
    }

    override suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion>  {
        val response = apiInterface.getVocabularySuggestion(questionId)

        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val data = body.data ?: throw Exception("Empty data")
            return VocabularySuggestionMapper.mapList(data)
        }
        handleError(response)
    }

    override suspend fun getSuggestionAudio(
        suggestionId: String,
        voiceId: String
    ): AudioUrlResponse {
        val response = apiInterface.getSuggestionAudio(suggestionId, voiceId)

        if(response.isSuccessful){
            val body = response.body() ?: throw Exception("Empty response")
            val audioUrlData = body.data
                ?: throw Exception("Empty data")
            return audioUrlData
        }
        handleError(response)
    }
}