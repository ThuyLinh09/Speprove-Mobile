package com.example.speprove.domain.models.payment

data class PaymentResult(
    val id: String,
    val orderCode: Long,
    val amount: Double,
    val points: Int,
    val status: PaymentStatus,
    val method: PaymentMethod,
    val expiredAt: String,
    val qrCode: String,
    val accountHolderName: String,
    val bankAccountNumber: String,
    val bankBin: String,
    val description: String
)
