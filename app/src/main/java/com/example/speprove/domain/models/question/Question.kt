package com.example.speprove.domain.models.question

import com.example.speprove.domain.models.pagination.Pagination

data class Question(
    val id: String,
    val questionId: String,
    val content: String,
    val part: Int,
    val order: Int,
    val prev: Int,
    val next: Int,
    val category: String?,
    val bulletPoints: List<String>?,
    val childPart3: List<Question>?,
    val parent: Parent?,

    ) {
    fun containsForecastQuestion(id: String): Boolean =
        this.id == id || childPart3.orEmpty().any { it.id == id }
}
data class QuestionPage(val items: List<Question>, val pagination: Pagination)

data class PracticeQuestionGroup(val part: Int, val topicId: String?, val category: String?)

data class Parent(
    val id: String,
    val questionId: String
)
