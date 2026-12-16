package com.example.speprove.domain.models.attempt

data class Attempt(
    val id: String,
    val part: Int,
    val order: Int,
    val audioUrl: String?,
    val isPublic : Boolean,
    val status: AttemptStatus,
    val analysisProfile: AnalysisProfile?,
    val transcriptPreview: String?,
    val scores: AttemptScores?,
    val analysisMeta: AnalysisMeta?,
    val createdAt: String,
    val updatedAt: String,

    val transcript: String?,
    val evaluation: Evaluation?,
    val fluencyMetrics: FluencyMetrics?,
//    val pronunciationScores: String?,
    val wordAssessments: List<AttemptWordAssessment> ?,
    val forecastQuestionId: String? = null,
    val questionContent: String? = null
) {
    val isAwaitingGrade: Boolean
        get() = status == AttemptStatus.PENDING || status == AttemptStatus.PROCESSING
}

enum class AttemptStatus(val value: Int) {
    PENDING(0),
    PROCESSING(1),
    DONE(2),
    FAILED(3),
    UNKNOWN(-1)
}
