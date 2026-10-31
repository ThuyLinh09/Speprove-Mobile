package com.example.speprove.domain.api.account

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
