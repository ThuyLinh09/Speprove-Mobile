package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.payment.CreditPackageMapper
import com.example.speprove.data.mapper.payment.PaymentResultMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.payment.CreatePaymentRequest
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentMethod
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.repository.PaymentRepository
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(private val api: ApiInterface) : PaymentRepository {
    override suspend fun getPackages(): List<CreditPackage> {
        val data = ApiRequest.requireData { api.getCreditPackages() }
        return data.filter { it.isActive }.map(CreditPackageMapper::toDomain)
    }

    override suspend fun createPayment(packageId: String, method: PaymentMethod): PaymentResult {
        val data = ApiRequest.requireData { api.createPayment(CreatePaymentRequest(packageId, method.value)) }
        return PaymentResultMapper.toDomain(data)
    }

    override suspend fun getPayment(id: String): PaymentResult {
        val data = ApiRequest.requireData { api.getPayment(id) }
        return PaymentResultMapper.toDomain(data)
    }
}
