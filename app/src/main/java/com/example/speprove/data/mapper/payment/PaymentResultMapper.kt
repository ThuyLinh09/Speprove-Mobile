package com.example.speprove.data.mapper.payment

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.payment.PaymentResponse
import com.example.speprove.domain.models.payment.PaymentResult

object PaymentResultMapper: BaseMapper<PaymentResponse, PaymentResult> {
    override fun toDomain(response: PaymentResponse): PaymentResult {
        return PaymentResult(
            id = response._id,
            orderCode = response.orderCode,
            amount = response.amount,
            points= response.points,
            status = response.status,
            method = response.method,
            expiredAt = response.expiredAt,
            qrCode = response.qrCode,
            accountHolderName = response.accountName,
            bankAccountNumber = response.accountNumber,
            bankBin = response.bin,
            description = response.description
        )
    }
}
