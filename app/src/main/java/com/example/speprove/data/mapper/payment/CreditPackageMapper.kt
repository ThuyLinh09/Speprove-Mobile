package com.example.speprove.data.mapper.payment

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.domain.api.payment.CreditPackageResponse
import com.example.speprove.domain.models.payment.CreditPackage

object CreditPackageMapper: BaseMapper<CreditPackageResponse, CreditPackage> {
    override fun toDomain(response: CreditPackageResponse): CreditPackage {
        return CreditPackage(
            _id = response._id,
            amount = response.amount,
            points = response.points,
            isActive = response.isActive
        )
    }
}