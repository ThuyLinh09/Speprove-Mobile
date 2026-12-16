package com.example.speprove.data.remote.dto.attempt

import com.example.speprove.data.remote.dto.question.QuestionResponse
import com.example.speprove.domain.models.attempt.AnalysisMeta
import com.example.speprove.domain.models.attempt.AnalysisProfile
import com.example.speprove.domain.models.attempt.AttemptScores
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.FluencyMetrics

data class AttemptResponse(
    val id: String,
    val speakingSessionId: String?,
    val mode: String,
    val forecastQuestionId: String,
    val audioUrl: String?,
    val duration: Int?,
    val part: Int,
    val order: Int,
    val status: AttemptStatus?,
    val isPublic : Boolean,
    val analysisProfile: AnalysisProfile?,
    val analysisVersion: String?,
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
    val question: QuestionResponse? = null
)
