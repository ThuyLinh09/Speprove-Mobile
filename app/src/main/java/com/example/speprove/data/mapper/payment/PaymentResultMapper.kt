package com.example.speprove.data.mapper.payment

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.payment.PaymentResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.payment.PaymentResult
import java.text.SimpleDateFormat
import java.util.Locale

object PaymentResultMapper: BaseMapper<PaymentResponse, PaymentResult> {
    override fun toDomain(response: PaymentResponse): PaymentResult {
        val expiresAtMillis = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX")
            .firstNotNullOfOrNull { pattern ->
                runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(response.expiresAt)?.time
                }.getOrNull()
            } ?: throw AppException.InvalidServerResponse
        return PaymentResult(
            id = response.id,
            amount = response.amount,
            points = response.points,
            status = response.status ?: throw AppException.InvalidServerResponse,
            expiresAtMillis = expiresAtMillis,
            qrCode = response.qrCode,
            accountHolderName = response.accountName,
            bankAccountNumber = response.accountNumber,
            bankBin = response.bin,
            description = response.description
        )
    }
}
