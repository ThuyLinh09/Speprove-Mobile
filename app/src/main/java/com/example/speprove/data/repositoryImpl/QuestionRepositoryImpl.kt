package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.mapper.question.QuestionsMapper
import com.example.speprove.data.mapper.question.VocabularySuggestionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.query.SortOrder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.PracticeQuestionGroup
import com.example.speprove.domain.models.question.QuestionPage
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject

class QuestionRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
): QuestionRepository {
    override suspend fun getQuestionPage(
        forecastId: String, part: Int, topicId: String?, category: String?,
        page: Int, limit: Int, search: String
    ): QuestionPage {
        val query = ListQuery(
            page, limit, search, "order", SortOrder.ASC
        ).toQueryMap().toMutableMap().apply {
            put("forecastId", forecastId)
            // The backend groups cue cards and their follow-up questions under "2,3".
            put("part", if (part == 1) "1" else "2,3")
            topicId?.let { put("forecastTopicId", it) }
            category?.let { put("category", it) }
        }
        val body = ApiRequest.requireBody { apiInterface.getForecastQuestions(query) }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return QuestionPage(
            QuestionsMapper.mapList(data), PaginationMapper.toDomain(meta)
        )
    }

    override suspend fun getPracticeQuestionGroup(forecastQuestionId: String): PracticeQuestionGroup {
        val context = ApiRequest.requireData { apiInterface.getPracticeQuestionContext(forecastQuestionId) }
        return PracticeQuestionGroup(
            part = if (context.part == 1) 1 else 2,
            topicId = context.forecastTopic?.id,
            category = if (context.part == 3) context.parent?.category else context.category
        )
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
