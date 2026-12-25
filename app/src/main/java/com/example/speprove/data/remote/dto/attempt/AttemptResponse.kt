package com.example.speprove.data.remote.dto.attempt

import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.FluencyMetrics

data class AttemptResponse(
    val id: String,
    val questionId: String?,
    val audioFileId: String?,
    val mockTestId: String?,
    val audioUrl: String?,
    val refundedAt: String?,
    val part: Int,
    val order: Int,
    val status: AttemptStatus?,
    val summary: AttemptSummary?,
    val createdAt: String,
    val updatedAt: String,

    val transcript: String?,
    val evaluation: Evaluation?,
    val fluencyMetrics: FluencyMetrics?,
    val wordAssessments: List<AttemptWordAssessment>?,
    val question: QuestionSnapshot? = null,
    val failure: Failure? = null,
    val stages: List<Stage>? = null,
    val isPublic: Boolean? = null
) {
    data class QuestionSnapshot(val content: String?)
    data class Failure(val code: String?)
    data class Stage(val name: String?, val status: String?)
}
