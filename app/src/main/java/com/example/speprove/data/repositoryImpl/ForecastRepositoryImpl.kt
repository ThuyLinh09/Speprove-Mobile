package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.forecast.ForecastTopicsMapper
import com.example.speprove.data.mapper.forecast.ForecastsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.query.SortOrder
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : ForecastRepository {
    override suspend fun getListForecast(page: Int, limit: Int, search: String): Page<Forecast> {
        return ApiRequest.requirePage(ForecastsMapper) {
            apiInterface.getListForecast(ListQuery(page = page, limit = limit, search = search).toQueryMap())
        }
    }

    override suspend fun getListForecastTopic(forecastId: String, page: Int, limit: Int, search: String): Page<ForecastTopic> {
        val query = ListQuery(page = page, limit = limit, search = search, sortBy = "order", sortOrder = SortOrder.ASC)
        return ApiRequest.requirePage(ForecastTopicsMapper) {
            apiInterface.getListForecastTopic(forecastId, query.toQueryMap())
        }
    }
}
