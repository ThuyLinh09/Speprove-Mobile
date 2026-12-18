package com.example.speprove.data.remote.dto.attempt

import com.example.speprove.data.remote.dto.question.QuestionResponse
import com.example.speprove.domain.models.attempt.AnalysisMeta
import com.example.speprove.domain.models.attempt.AnalysisProfile
import com.example.speprove.domain.models.attempt.AttemptScores
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.FluencyMetrics
import com.google.gson.annotations.SerializedName

data class AttemptResponse(
    val id: String,
    @SerializedName(value = "mockTestId", alternate = ["speakingSessionId"]) val speakingSessionId: String?,
    val mode: String,
    @SerializedName(value = "questionId", alternate = ["forecastQuestionId"]) val forecastQuestionId: String,
    val audioUrl: String?,
    val duration: Double?,
    val part: Int,
    val order: Int,
    val status: AttemptStatus?,
    val isPublic : Boolean,
    val analysisProfile: AnalysisProfile?,
    val analysisVersion: String?,
    val transcriptPreview: String?,
    @SerializedName(value = "summary", alternate = ["scores"]) val scores: AttemptScores?,
    val analysisMeta: AnalysisMeta?,
    val createdAt: String,
    val updatedAt: String,

    val transcript: String?,
    val evaluation: Evaluation?,
    val fluencyMetrics: FluencyMetrics?,
    val wordAssessments: List<AttemptWordAssessment>?,
    val question: QuestionResponse? = null
)
