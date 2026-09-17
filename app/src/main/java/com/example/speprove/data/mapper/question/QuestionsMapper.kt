package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.domain.api.forecast.QuestionResponse
import com.example.speprove.domain.models.forecast.Question

object QuestionsMapper: BaseMapper<QuestionResponse, Question> {
    override fun toDomain(response: QuestionResponse): Question {
        return Question(
            id = response.id,
            content = response.content,
            part = response.part,
            status = response.status
        )
    }
}