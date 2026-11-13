package com.example.speprove.domain.api.payment

import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentStatus

data class PaymentResponse(
    val id: String,
    val orderCode: Long,
    val amount: Int,
    val points: Int,
    val status: PaymentStatus,
    val method: PaymentMethod,
    val expiredAt: String,
    val qrCode: String,
    val accountName: String,
    val accountNumber: String,
    val bin: String,
    val description: String
)
