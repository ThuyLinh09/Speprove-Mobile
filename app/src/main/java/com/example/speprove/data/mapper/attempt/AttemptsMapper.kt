package com.example.speprove.data.mapper.attempt

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.domain.api.attempt.AttemptResponse
import com.example.speprove.domain.models.attempt.Attempt

object AttemptsMapper: BaseMapper<AttemptResponse, Attempt> {
    override fun toDomain(response: AttemptResponse): Attempt {
        return Attempt(
            id = response.id,
            audioUrl = response.audioUrl,
            isPublic = response.isPublic,
            status = response.status,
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
            wordAssessments = response.wordAssessments
        )
    }
}