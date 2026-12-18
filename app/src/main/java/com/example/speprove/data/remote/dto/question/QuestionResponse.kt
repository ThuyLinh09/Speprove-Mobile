package com.example.speprove.data.remote.dto.question

data class QuestionResponse(
    val id: String,
    val questionId: String,
    val content: String,
    val part: Int,
    val order: Int,
    val category: String?,
    val bulletPoints: List<String>?,
    val part3Count: Int?,
    val forecast: IdRef? = null,
    val forecastTopic: IdRef? = null,
    val parent: ParentRef? = null,
    val prev: IdRef? = null,
    val next: IdRef? = null
) {
    data class IdRef(val id: String)
    data class ParentRef(val id: String?, val questionId: String, val content: String)
}
