package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.repository.PaymentRepository
import javax.inject.Inject

class PaymentUseCase @Inject constructor(
    private val repository: PaymentRepository
) {
    suspend fun getPackages(): List<CreditPackage> = repository.getPackages()

    suspend fun createPayment(packageId: String, method: PaymentMethod): PaymentResult =
        repository.createPayment(packageId, method)

    suspend fun getPayment(id: String): PaymentResult = repository.getPayment(id)
}
