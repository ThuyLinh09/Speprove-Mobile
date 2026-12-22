package com.example.speprove.domain.models.payment

data class CreditPackage(
    val id: String,
    val amount: Int,
    val points: Int,
    val bonusPercent: Int = 0
) {
    val bonusPoints: Int
        get() = if (bonusPercent > 0) (points.toLong() * bonusPercent / (100L + bonusPercent)).toInt() else 0
}
