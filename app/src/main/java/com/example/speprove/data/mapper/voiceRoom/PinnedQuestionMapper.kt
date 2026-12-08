package com.example.speprove.data.mapper.voiceRoom

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.voiceRoom.PinnedQuestionResponse
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion

object PinnedQuestionMapper : BaseMapper<PinnedQuestionResponse, PinnedQuestion> {
    override fun toDomain(response: PinnedQuestionResponse): PinnedQuestion = PinnedQuestion(
        questionId = response.questionId,
        content = response.content,
        part = response.part,
        category = response.category,
        topicName = response.topicName,
        bulletPoints = response.bulletPoints.orEmpty(),
        parentContent = response.parentContent,
        pinnedBy = response.pinnedBy,
        pinnedAt = response.pinnedAt
    )
}
