package com.example.speprove.data.mapper.payment

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.payment.CreditPackageResponse
import com.example.speprove.domain.models.payment.CreditPackage

object CreditPackageMapper: BaseMapper<CreditPackageResponse, CreditPackage> {
    override fun toDomain(response: CreditPackageResponse): CreditPackage {
        return CreditPackage(
            id = response.id,
            amount = response.amount,
            points = response.points,
            bonusPercent = response.bonusPercent
        )
    }
}
