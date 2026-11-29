package com.example.speprove.data.remote.dto.payment

import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentStatus
import com.google.gson.annotations.SerializedName

data class PaymentResponse(
    @SerializedName(value = "_id", alternate = ["id"])
    val _id: String,
    val userId: String,
    val orderCode: Long,
    val externalId: String,

    val packageId: String,
    val amount: Double,
    val points: Int,
    val provider: String,
    val status: PaymentStatus,
    val method: PaymentMethod,
    val expiredAt: String,
    val qrCode: String,
    val accountName: String,
    val accountNumber: String,
    val bin: String,
    val description: String,
    val webhookVerified: Boolean,
    val webhookReceivedAt: String?,
    val retryCount: Int,
    val paidAt: String?,
    val createdAt: String?
)
