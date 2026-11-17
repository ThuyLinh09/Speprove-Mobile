package com.example.speprove.domain.api.payment

data class CreditPackageResponse(
    val _id: String,
    val amount: Int,
    val points: Int,
    val isActive: Boolean = true
)