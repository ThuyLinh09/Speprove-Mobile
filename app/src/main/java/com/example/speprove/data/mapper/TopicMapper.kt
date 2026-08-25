package com.example.speprove.data.mapper

import com.example.speprove.domain.api.forecast.TopicResponse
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