package com.example.speprove.domain.models.attempt

data class Evaluation(
    val fluency: SimpleCriterionEvaluation?,
    val pronunciation: SimpleCriterionEvaluation?,
    val lexical: IssueCriterionEvaluation?,
    val grammar: IssueCriterionEvaluation?,
    val overall: Double?,
    val confidence: Double?,
    val alignmentConfidence: Double?
)

data class SimpleCriterionEvaluation(
    val band: Double?,
    val strengths: List<String>?,
    val limitations: List<String>?,
    val confidence: Double?
)

data class IssueCriterionEvaluation(
    val band: Double?,
    val issues: List<AssessmentIssue>?,
    val strengths: List<String>?,
    val limitations: List<String>?,
    val confidence: Double?
)

data class AssessmentIssue(
    val spanText: String?,
    val suggestion: String?,
    val reason: String,
    val severity: IssueSeverity?,
    val startWordIndex: Int?,
    val endWordIndex: Int?,
    val alignmentStatus: AlignmentStatus?,
    val alignmentConfidence: Double
)

enum class IssueSeverity(
    val value: String
) {
    MINOR("minor"),
    MAJOR("major")
}

enum class AlignmentStatus(
    val value: String
) {
    ALIGNED("aligned"),
    UNMATCHED("unmatched"),
    NOT_APPLICABLE("not_applicable")
}
