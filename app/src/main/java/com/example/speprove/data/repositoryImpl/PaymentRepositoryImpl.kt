package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.payment.CreditPackageMapper
import com.example.speprove.data.mapper.payment.PaymentResultMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.data.remote.dto.payment.CreditPackageResponse
import com.example.speprove.data.remote.dto.payment.CreatePaymentRequest
import com.example.speprove.data.remote.dto.payment.PaymentResponse
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.payment.PaymentResult
import com.example.speprove.domain.repository.PaymentRepository
import com.google.gson.Gson
import java.io.IOException
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(private val api: ApiInterface) : PaymentRepository {
    override suspend fun getPackages(): List<CreditPackage> = unwrap(api.getCreditPackages())
        .filter { it.isActive }
        .map(CreditPackageMapper::toDomain)

    override suspend fun createPayment(packageId: String): PaymentResult =
        PaymentResultMapper.toDomain(
            unwrap(api.createPayment(CreatePaymentRequest(packageId)))

        )

    override suspend fun getPayment(id: String): PaymentResult =
        PaymentResultMapper.toDomain(
            unwrap(api.getPayment(id))
        )

    private fun <T> unwrap(response: retrofit2.Response<ApiResponse<T>>): T {
        if (!response.isSuccessful) {
            val error = runCatching {
                Gson().fromJson(response.errorBody()?.string(), ApiResponse::class.java)
            }.getOrNull()
            throw NetworkExceptionMapper.map(error?.errorCode)
        }
        val body = response.body() ?: throw IOException("Empty response")
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        return body.data ?: throw IOException("Empty response data")
    }
}
