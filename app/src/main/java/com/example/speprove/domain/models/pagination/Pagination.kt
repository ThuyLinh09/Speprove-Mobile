package com.example.speprove.domain.models.pagination

data class Pagination(
    val page: Int,
    val limit: Int,
    val total: Int,
    val totalPages: Int,
    val hasNext: Boolean,
    val hasPrev: Boolean
)

data class Page<T>(val items: List<T>, val pagination: Pagination)
