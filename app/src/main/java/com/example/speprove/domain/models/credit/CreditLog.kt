package com.example.speprove.domain.models.credit

import com.example.speprove.domain.models.pagination.Pagination

data class CreditLog(
    val id: String,
    val label: String,
    val amount: Int,
    val balanceAfter: Int,
    val createdAt: String,
    val balanceBefore: Int? = null,
    val refType: String? = null
)

enum class CreditLogFilter(val apiValue: String?) {
    ALL(null), PAYMENT("payment"), USAGE("usage"), REFUND("refund"), MANUAL("manual")
}

data class CrediLogPage(val items: List<CreditLog>, val pagination: Pagination)
