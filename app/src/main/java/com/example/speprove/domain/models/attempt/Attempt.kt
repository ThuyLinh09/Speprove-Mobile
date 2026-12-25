package com.example.speprove.domain.models.attempt

data class Attempt(
    val id: String,
    val part: Int,
    val order: Int,
    val audioUrl: String?,
    val status: AttemptStatus,
    val summary: AttemptSummary?,
    val createdAt: String,
    val updatedAt: String,

    val transcript: String?,
    val evaluation: Evaluation?,
    val fluencyMetrics: FluencyMetrics?,
    val wordAssessments: List<AttemptWordAssessment>?,
    val questionId: String? = null,
    val questionContent: String? = null,
    val refundedAt: String? = null,
    val failureCode: String? = null,
    val stages: Map<AssessmentStage, StageStatus> = emptyMap(),
    val isPublic: Boolean = false
) {
    val isAwaitingGrade: Boolean
        get() = status == AttemptStatus.PENDING || status == AttemptStatus.SCORING
}

enum class AttemptStatus {
    PENDING,
    SCORING,
    DONE,
    FAILED,
    UNKNOWN
}

enum class AssessmentStage { ASR, PRONUNCIATION, FEATURES, JUDGE }

enum class StageStatus { PENDING, RUNNING, DONE, FAILED, SKIPPED }
