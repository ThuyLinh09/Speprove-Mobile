package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.models.forecast.ForecastSize
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.params.question.GetQuestionsParams
import com.example.speprove.domain.repository.ForecastRepository
import com.example.speprove.domain.repository.QuestionRepository
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class ForecastUseCase @Inject constructor(
    private val repository: ForecastRepository,
    private val questions: QuestionRepository
) {
    suspend fun getListForecast(
        page: Int,
        limit: Int,
        search: String,
        filter: ForecastFilter = ForecastFilter()
    ): Page<Forecast> = repository.getListForecast(page, limit, search, filter)

    suspend fun getListForecastTopic(
        forecastId: String,
        page: Int,
        limit: Int,
        search: String
    ): Page<ForecastTopic> = repository.getListForecastTopic(forecastId, page, limit, search)

    suspend fun getForecastSize(forecastId: String): ForecastSize = coroutineScope {
        val topics = async { repository.getListForecastTopic(forecastId, page = 1, limit = 1, search = "") }
        val cueCards = async {
            questions.getQuestionPage(GetQuestionsParams(forecastId, part = 2, page = 1, limit = 1))
        }
        ForecastSize(topics.await().pagination.total, cueCards.await().pagination.total)
    }
}
