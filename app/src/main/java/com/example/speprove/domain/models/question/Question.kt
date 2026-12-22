package com.example.speprove.domain.models.question

data class Question(
    val id: String,
    val questionId: String,
    val content: String,
    val part: Int,
    val order: Int,
    val category: String?,
    val bulletPoints: List<String>?,
    val childPart3: List<Question>? = null,
    val part3Count: Int? = null
)

data class PracticeQuestionDetail(
    val question: Question,
    val forecastId: String,
    val topicId: String? = null,
    val parent: CueCardRef? = null,
    val prevId: String? = null,
    val nextId: String? = null
)

data class CueCardRef(val id: String?, val questionId: String, val content: String)
