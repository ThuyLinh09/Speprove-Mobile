package com.example.speprove.data.mapper

import com.example.speprove.domain.api.forecast.ForecastTopicResponse
import com.example.speprove.domain.api.forecast.TopicResponse
import com.example.speprove.domain.models.forecast.ForecastTopic
import kotlin.String

object ForecastTopicsMapper: BaseMapper<ForecastTopicResponse, ForecastTopic> {
    override fun toDomain(response: ForecastTopicResponse): ForecastTopic {
        return ForecastTopic(
            id = response.id,
            order = response.order,
            topic = TopicMapper.toDomain(response.topic)
        )
    }
}