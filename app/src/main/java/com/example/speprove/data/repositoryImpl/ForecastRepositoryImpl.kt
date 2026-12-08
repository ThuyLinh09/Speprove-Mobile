package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.forecast.ForecastTopicsMapper
import com.example.speprove.data.mapper.forecast.ForecastsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.query.SortOrder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.ForecastPage
import com.example.speprove.domain.models.forecast.ForecastTopicPage
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : ForecastRepository {
    override suspend fun getListForecast(page: Int, limit: Int, search: String): ForecastPage {
        val body = ApiRequest.requireBody {
            apiInterface.getListForecast(ListQuery(page = page, limit = limit, search = search).toQueryMap())
        }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return ForecastPage(ForecastsMapper.mapList(data), PaginationMapper.toDomain(meta))
    }

    override suspend fun getListForecastTopic(forecastId: String, page: Int, limit: Int, search: String): ForecastTopicPage {
        val query = ListQuery(page = page, limit = limit, search = search, sortBy = "order", sortOrder = SortOrder.ASC)
        val body = ApiRequest.requireBody { apiInterface.getListForecastTopic(forecastId, query.toQueryMap()) }
        val data = body.data ?: throw AppException.InvalidServerResponse
        val meta = body.meta ?: throw AppException.InvalidServerResponse
        return ForecastTopicPage(ForecastTopicsMapper.mapList(data), PaginationMapper.toDomain(meta))
    }
}
