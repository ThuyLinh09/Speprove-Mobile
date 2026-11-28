package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.forecast.ForecastTopicsMapper
import com.example.speprove.data.mapper.forecast.ForecastsMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.repository.ForecastRepository
import javax.inject.Inject

class ForecastRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : ForecastRepository {
    override suspend fun getListForecast(): List<Forecast> {
        val data = ApiRequest.requireData { apiInterface.getListForecast() }
        return ForecastsMapper.mapList(data)
    }

    override suspend fun getListForecastTopic(forecastId: String): List<ForecastTopic> {
        val data = ApiRequest.requireData { apiInterface.getListForecastTopic(forecastId) }
        return ForecastTopicsMapper.mapList(data)
    }
}
