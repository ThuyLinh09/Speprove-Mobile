package com.example.speprove.data.mapper.attempt

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.attempt.AttemptResponse
import com.example.speprove.domain.models.attempt.AssessmentStage
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.StageStatus
import com.example.speprove.domain.models.attempt.AttemptStatus

object AttemptsMapper: BaseMapper<AttemptResponse, Attempt> {
    fun mapStages(stages: List<AttemptResponse.Stage>): Map<AssessmentStage, StageStatus> = buildMap {
        for (stage in stages) {
            val name = when (stage.name) {
                "AZURE" -> AssessmentStage.PRONUNCIATION
                else -> AssessmentStage.entries.firstOrNull { it.name == stage.name } ?: continue
            }
            val status = StageStatus.entries.firstOrNull { it.name == stage.status } ?: continue
            put(name, status)
        }
    }

    override fun toDomain(response: AttemptResponse): Attempt {
        return Attempt(
            id = response.id,
            part = response.part,
            order = response.order,
            audioUrl = response.audioUrl?.takeIf { it.isNotBlank() },
            status = response.status ?: AttemptStatus.UNKNOWN,
            isPublic = response.isPublic == true,
            summary = response.summary,
            refundedAt = response.refundedAt,
            failureCode = response.failure?.code,
            stages = mapStages(response.stages.orEmpty()),
            createdAt = response.createdAt,
            updatedAt = response.updatedAt,

            transcript = response.transcript,
            evaluation = response.evaluation,
            fluencyMetrics = response.fluencyMetrics,
            wordAssessments = response.wordAssessments,
            questionId = response.questionId,
            questionContent = response.question?.content?.trim()?.takeIf { it.isNotEmpty() }
        )
    }
}
