package com.example.speprove.domain.models.payment

data class CreditPackage(
    val _id: String,
    val amount: Int,
    val points: Int,
    val isActive: Boolean = true
)