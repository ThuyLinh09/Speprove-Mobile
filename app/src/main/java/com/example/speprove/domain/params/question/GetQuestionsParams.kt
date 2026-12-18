package com.example.speprove.domain.params.question

data class GetQuestionsParams(
    val forecastId: String,
    val part: Int,
    val page: Int,
    val limit: Int,
    val topicId: String? = null,
    val category: String? = null,
    val search: String = "",
    val parentId: String? = null
)
