package com.example.speprove.data.remote.dto.question

data class PracticeQuestionContextResponse(
    val part: Int,
    val forecastTopic: TopicRef?,
    val category: String?,
    val parent: ParentRef?
) {
    data class TopicRef(val id: String)
    data class ParentRef(val category: String?)
}

data class QuestionResponse(
    val id: String,
    val questionId: String,
    val content: String,
    val part: Int,
    val order: Int,
    val prev: Int,
    val next: Int,
    val category: String?,
    val bulletPoints: List<String>?,
    val childPart3: List<QuestionResponse>?,
    val parent: ParentResponse?,
)
data class ParentResponse(
    val id: String,
    val questionId: String
)
