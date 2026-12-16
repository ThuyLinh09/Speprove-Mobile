package com.example.speprove.data.mapper.attempt

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptStatus

object AttemptsMapper: BaseMapper<AttemptResponse, Attempt> {
    override fun toDomain(response: AttemptResponse): Attempt {
        return Attempt(
            id = response.id,
            part = response.part,
            order = response.order,
            audioUrl = response.audioUrl?.takeIf { it.isNotBlank() },
            isPublic = response.isPublic,
            status = response.status ?: AttemptStatus.UNKNOWN,
            analysisProfile = response.analysisProfile,
            transcriptPreview = response.transcriptPreview,
            scores = response.scores,
            analysisMeta = response.analysisMeta,
            createdAt = response.createdAt,
            updatedAt = response.updatedAt,

            transcript = response.transcript,
            evaluation = response.evaluation,
            fluencyMetrics = response.fluencyMetrics,
//            pronunciationScores = response.pronunciationScores,
            wordAssessments = response.wordAssessments,
            forecastQuestionId = response.forecastQuestionId,
            questionContent = response.question?.content?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}
