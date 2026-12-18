package com.example.speprove.data.mapper.mockTest

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionQuestionResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion

object SpeakingSessionQuestionMapper : BaseMapper<SpeakingSessionQuestionResponse, SpeakingSessionQuestion> {
    override fun toDomain(response: SpeakingSessionQuestionResponse): SpeakingSessionQuestion {
        return SpeakingSessionQuestion(
            isFinished = response.isFinished,
            instruction = response.instruction,
            questionIndex = response.questionIndex,
            totalQuestions = response.totalQuestions,
            question = response.question?.let { question ->
                MockTestQuestion(
                    id = question.questionId?.takeIf { it.isNotBlank() }
                        ?: question.id?.takeIf { it.isNotBlank() }
                        ?: throw AppException.InvalidServerResponse,
                    part = question.part,
                    content = question.content,
                    bulletPoints = question.bulletPoints.orEmpty(),
                    audioUrl = question.audioUrl
                )
            }
        )
    }
}
