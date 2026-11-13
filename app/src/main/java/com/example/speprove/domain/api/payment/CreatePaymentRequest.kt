package com.example.speprove.domain.api.payment

import com.example.speprove.domain.models.payment.PaymentMethod

data class CreatePaymentRequest(
    val packageId: String,
    val method: PaymentMethod = PaymentMethod.BANK_TRANSFER
)