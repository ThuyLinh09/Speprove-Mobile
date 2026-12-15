package com.example.speprove.domain.repository

import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult

interface PaymentRepository {
    suspend fun getPackages(): List<CreditPackage>
    suspend fun createPayment(packageId: String, method: PaymentMethod): PaymentResult
    suspend fun getPayment(id: String): PaymentResult
}
