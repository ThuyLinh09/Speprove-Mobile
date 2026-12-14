package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.PinnedQuestionResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion

object PinnedQuestionMapper : BaseMapper<PinnedQuestionResponse, PinnedQuestion> {
    override fun toDomain(response: PinnedQuestionResponse): PinnedQuestion =
        toDomainOrNull(response) ?: throw AppException.InvalidServerResponse

    // A room summary may only contain the ID until the detail request completes.
    fun toDomainOrNull(response: PinnedQuestionResponse): PinnedQuestion? {
        return PinnedQuestion(
            questionId = response.questionId?.takeIf { it.isNotBlank() } ?: return null,
            content = response.content?.takeIf { it.isNotBlank() } ?: return null,
            part = response.part?.takeIf { it in 1..3 } ?: return null,
            category = response.category,
            topicName = response.topicName,
            bulletPoints = response.bulletPoints.orEmpty(),
            parentContent = response.parentContent,
            pinnedBy = response.pinnedBy,
            pinnedAt = response.pinnedAt
        )
    }
}
