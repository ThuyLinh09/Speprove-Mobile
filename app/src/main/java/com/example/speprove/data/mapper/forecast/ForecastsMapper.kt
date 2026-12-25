package com.example.speprove.data.mapper.forecast

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.forecast.ForecastResponse
import com.example.speprove.domain.models.forecast.Forecast

object ForecastsMapper: BaseMapper<ForecastResponse, Forecast> {
    override fun toDomain(response: ForecastResponse): Forecast {
        return Forecast(
            id = response.id,
            name = response.name,
            thumbnail = response.thumbnail,
            quarter = response.quarter,
            year = response.year,
            isActive = response.status == "PUBLISHED",
            description = response.description,
            validFrom = response.validFrom,
            validTo = response.validTo
        )
    }
}
