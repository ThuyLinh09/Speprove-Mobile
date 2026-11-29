package com.example.speprove.data.remote.dto.payment

data class CreditPackageResponse(
    val _id: String,
    val amount: Int,
    val points: Int,
    val isActive: Boolean = true
)