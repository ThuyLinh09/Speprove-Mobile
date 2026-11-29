package com.example.speprove.data.mapper.forecast

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.forecast.TopicResponse
import com.example.speprove.domain.models.forecast.Topic

object TopicMapper : BaseMapper<TopicResponse, Topic> {
    override fun toDomain(response: TopicResponse): Topic {
        return Topic(
            id = response.id,
            name = response.name,
            slug = response.slug
        )
    }
}
