package com.example.speprove.data.mapper.mockTest

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.mapper.attempt.AttemptsMapper
import com.example.speprove.data.remote.dto.mockTest.SpeakingSessionResponse
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus

object SpeakingSessionMapper: BaseMapper<SpeakingSessionResponse, SpeakingSession> {
    override fun toDomain(response: SpeakingSessionResponse): SpeakingSession {
        return SpeakingSession(
            id = response.id,
            userId = response.userId,
            forecastId = response.forecastId,
            voiceId = response.voiceId,
            type = response.type,
            status = response.status ?: SpeakingSessionStatus.UNKNOWN,
            result = response.result,
            startedAt = response.startedAt,
            finishedAt = response.finishedAt,
            refundedAt = response.refundedAt,
            currentQuestionIndex = response.currentQuestionIndex,
            totalQuestions = response.totalQuestions,
            failures = response.failures.orEmpty(),
            attempts = response.attempts.orEmpty().map(AttemptsMapper::toDomain)
        )
    }
}
