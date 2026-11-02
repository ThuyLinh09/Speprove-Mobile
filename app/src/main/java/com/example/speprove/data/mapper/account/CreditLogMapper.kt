package com.example.speprove.data.mapper.account

import com.example.speprove.domain.api.credit.CreditLogResponse
import com.example.speprove.domain.models.credit.CreditLog
import kotlin.math.abs

object CreditLogMapper {
    fun toDomain(response: CreditLogResponse): CreditLog = CreditLog(
        id = response.id,
        label = response.description.orEmpty(),
        amount = if (response.type == "minus") -abs(response.amount) else abs(response.amount),
        balanceBefore = response.balanceBefore,
        balanceAfter = response.balanceAfter,
        createdAt = response.createdAt,
        refType = response.refType
    )
}
