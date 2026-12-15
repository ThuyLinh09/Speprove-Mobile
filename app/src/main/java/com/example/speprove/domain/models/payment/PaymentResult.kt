package com.example.speprove.domain.models.payment

data class PaymentResult(
    val id: String,
    val amount: Double,
    val points: Int,
    val status: PaymentStatus,
    val expiresAtMillis: Long,
    val qrCode: String,
    val accountHolderName: String,
    val bankAccountNumber: String,
    val bankBin: String,
    val description: String
)
