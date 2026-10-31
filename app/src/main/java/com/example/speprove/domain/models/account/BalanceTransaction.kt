package com.example.speprove.domain.models.account

import com.example.speprove.domain.api.PaginationMeta

data class BalanceTransaction(
    val id: String,
    val label: String,
    val amount: Int,
    val balanceAfter: Int,
    val createdAt: String,
    val balanceBefore: Int? = null,
    val refType: String? = null
)

enum class BalanceFilter(val apiValue: String?) {
    ALL(null), PAYMENT("payment"), USAGE("usage"), REFUND("refund"), MANUAL("manual")
}

data class BalanceHistoryPage(val items: List<BalanceTransaction>, val pagination: PaginationMeta)
