package com.example.speprove.domain.api.credit

import com.example.speprove.domain.api.PaginationMeta

data class CreditLogResponse(
    val id: String,
    val type: String,
    val amount: Int,
    val description: String?,
    val balanceBefore: Int,
    val balanceAfter: Int,
    val createdAt: String,
    val refType: String?
)

data class CreditLogPageResponse(
    val data: List<CreditLogResponse>,
    val pagination: PaginationMeta
)
