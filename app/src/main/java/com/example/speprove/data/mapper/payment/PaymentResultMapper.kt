package com.example.speprove.data.mapper.payment

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.domain.api.payment.PaymentResponse
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.models.payment.PaymentStatus

object PaymentResultMapper: BaseMapper<PaymentResponse, PaymentResult> {
    override fun toDomain(response: PaymentResponse): PaymentResult {
        return PaymentResult(
            id = response.id,
            orderCode = response.orderCode,
            amount = response.amount,
            points= response.points,
            status = response.status,
            method = response.method,
            expiredAt = response.expiredAt,
            qrCode = response.qrCode,
            accountName = response.accountName,
            accountNumber = response.accountNumber,
            bin = response.bin,
            description = response.description
        )
    }
}