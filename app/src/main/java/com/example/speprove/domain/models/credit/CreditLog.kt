package com.example.speprove.domain.models.credit

data class CreditLog(
    val id: String,
    val label: String,
    val amount: Int,
    val balanceAfter: Int,
    val createdAt: String,
    val balanceBefore: Int,
    val refType: String? = null
)

enum class CreditLogFilter(val apiValue: String?) {
    ALL(null), PAYMENT("payment"), USAGE("usage"), REFUND("refund"), MANUAL("manual")
}
