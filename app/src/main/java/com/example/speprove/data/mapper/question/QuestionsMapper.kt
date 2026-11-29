package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.question.QuestionResponse
import com.example.speprove.domain.models.question.Parent
import com.example.speprove.domain.models.question.Question

object QuestionsMapper: BaseMapper<QuestionResponse, Question> {
    override fun toDomain(response: QuestionResponse): Question {
        return Question(
            id = response.id,
            content = response.content,
            questionId = response.questionId,
            part = response.part,
            order = response.order,
            prev = response.prev,
            next = response.next,
            category = response.category,
            bulletPoints = response.bulletPoints,
            childPart3 = response.childPart3?.let { mapList(it) },
            parent = response.parent?.let {
                Parent(
                    id = it.id,
                    questionId = it.questionId
                )
            }
        )
    }
}
