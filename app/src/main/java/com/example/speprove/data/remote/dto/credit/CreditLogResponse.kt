package com.example.speprove.data.remote.dto.credit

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
