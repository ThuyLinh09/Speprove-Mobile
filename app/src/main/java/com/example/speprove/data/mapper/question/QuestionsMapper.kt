package com.example.speprove.data.mapper.question

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.question.QuestionResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.CueCardRef
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question

object QuestionsMapper: BaseMapper<QuestionResponse, Question> {
    override fun toDomain(response: QuestionResponse): Question {
        return Question(
            id = response.id,
            content = response.content,
            questionId = response.questionId,
            part = response.part,
            order = response.order,
            category = response.category,
            bulletPoints = response.bulletPoints,
            childPart3 = if (response.part3Count == 0) emptyList() else null,
            part3Count = response.part3Count
        )
    }

    fun toDetail(response: QuestionResponse): PracticeQuestionDetail {
        val forecastId = response.forecast?.id
        if (forecastId.isNullOrBlank() || response.part !in 1..3 ||
            response.questionId.isNullOrBlank() || response.content.isNullOrBlank() ||
            (response.part == 3 && response.parent?.questionId.isNullOrBlank())
        ) throw AppException.InvalidServerResponse

        return PracticeQuestionDetail(
            question = toDomain(response),
            forecastId = forecastId,
            topicId = response.forecastTopic?.id,
            parent = response.parent?.let { CueCardRef(it.id, it.questionId, it.content) },
            prevId = response.prev?.id?.takeIf { it.isNotBlank() },
            nextId = response.next?.id?.takeIf { it.isNotBlank() }
        )
    }
}
