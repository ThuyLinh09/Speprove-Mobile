package com.example.speprove.data.mapper

import com.example.speprove.domain.api.forecast.ForecastResponse
import com.example.speprove.domain.models.forecast.Forecast
import javax.inject.Inject

object ForecastsMapper: BaseMapper<ForecastResponse, Forecast>{
    override fun toDomain(response: ForecastResponse): Forecast{
        return Forecast(
            id= response.id,
            name = response.name,
            thumbnail = response.thumbnail
        )
    }
}