package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.question.QuestionsMapper
import com.example.speprove.data.mapper.question.VocabularySuggestionMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.query.SortOrder
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.models.question.PracticeQuestionGroup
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
            sortBy = "order",
            sortOrder = SortOrder.ASC
        ).toQueryMap().toMutableMap().apply {
            put("forecastId", params.forecastId)
            // The backend groups cue cards and their follow-up questions under "2,3".
            put("part", if (params.part == 1) "1" else "2,3")
            params.topicId?.let { put("forecastTopicId", it) }
            params.category?.let { put("category", it) }
        }
        return ApiRequest.requirePage(QuestionsMapper) {
            apiInterface.getForecastQuestions(query)
        }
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
        return ApiRequest.requireAudioUrl { apiInterface.getUrlAudio(questionId, voiceId) }
    }

    override suspend fun getListVocabularySuggestion(questionId: String): List<VocabularySuggestion> {
        val data = ApiRequest.requireData { apiInterface.getVocabularySuggestion(questionId) }
        return VocabularySuggestionMapper.mapList(data)
    }

    override suspend fun getSuggestionAudio(
        suggestionId: String,
        voiceId: String
    ): String {
        return ApiRequest.requireAudioUrl { apiInterface.getSuggestionAudio(suggestionId, voiceId) }
    }
}
