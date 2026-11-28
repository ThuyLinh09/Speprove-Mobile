package com.example.speprove.data.mapper.forecast

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.mapper.forecast.TopicMapper
import com.example.speprove.data.remote.dto.forecast.ForecastTopicResponse
import com.example.speprove.domain.models.forecast.ForecastTopic

object ForecastTopicsMapper: BaseMapper<ForecastTopicResponse, ForecastTopic> {
    override fun toDomain(response: ForecastTopicResponse): ForecastTopic {
        return ForecastTopic(
            id = response.id,
            order = response.order,
            topic = TopicMapper.toDomain(response.topic)
        )
    }
}
