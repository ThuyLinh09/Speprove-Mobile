package com.example.speprove.data.remote.dto.payment

import com.example.speprove.domain.models.payment.PaymentStatus

data class PaymentResponse(
    val id: String,
    val amount: Double,
    val points: Int,
    val status: PaymentStatus?,
    val expiresAt: String,
    val qrCode: String,
    val accountName: String,
    val accountNumber: String,
    val bin: String,
    val description: String
)
