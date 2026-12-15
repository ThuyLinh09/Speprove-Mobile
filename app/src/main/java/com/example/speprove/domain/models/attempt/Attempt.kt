package com.example.speprove.domain.models.attempt

import com.example.speprove.domain.models.pagination.Pagination

data class Attempt(
    val id: String,
    val part: Int,
    val order: Int,
    val audioUrl: String?,
    val isPublic : Boolean,
    val status: Int,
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
)

data class AttemptPage(val items: List<Attempt>, val pagination: Pagination)
