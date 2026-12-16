package com.example.speprove.data.remote.dto.payment

data class CreatePaymentRequest(
    val packageId: String,
    val method: String
)
