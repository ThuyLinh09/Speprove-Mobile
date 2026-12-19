package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.question.QuestionsMapper
import com.example.speprove.data.mapper.question.VocabularySuggestionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): QuestionRepository {
    override suspend fun getQuestionPage(params: GetQuestionsParams): Page<Question> {
        val query = ListQuery(
            page = params.page,
            limit = params.limit,
            search = params.search,
            sortBy = null
        ).toQueryMap().toMutableMap().apply {
            put("forecastId", params.forecastId)
            put("part", params.part.toString())
            when (params.part) {
                1 -> params.topicId?.let { put("forecastTopicId", it) }
                2 -> params.category?.let { put("category", it.uppercase()) }
                3 -> put("parentId", requireNotNull(params.parentId))
                else -> throw AppException.BadRequest
            }
        }
        return ApiRequest.requirePage(QuestionsMapper) {
            apiInterface.getForecastQuestions(query)
        }
    }

    override suspend fun getPracticeQuestionDetail(forecastQuestionId: String): PracticeQuestionDetail {
        val response = ApiRequest.requireData { apiInterface.getPracticeQuestionDetail(forecastQuestionId) }
        if (response.id != forecastQuestionId) throw AppException.InvalidServerResponse
        return QuestionsMapper.toDetail(response)
    }

    override suspend fun getAudioUrl(questionId: String, voiceId: String): String {
        return ApiRequest.requireAudioUrl { apiInterface.getUrlAudio(questionId, voiceId) }
    }

    override suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion> {
        val suggestions = mutableListOf<VocabularySuggestion>()
        var page = 1
        do {
            val result = ApiRequest.requirePage(VocabularySuggestionMapper) {
                apiInterface.getVocabularySuggestion(questionId, page, limit = 50)
            }
            suggestions.addAll(result.items)
            page++
        } while (result.pagination.hasNext && result.items.isNotEmpty())
        return suggestions.distinctBy(VocabularySuggestion::id)
    }

    override suspend fun getSuggestionAudio(
        suggestionId: String,
        voiceId: String
    ): String {
        return ApiRequest.requireAudioUrl { apiInterface.getSuggestionAudio(suggestionId, voiceId) }
    }
}
