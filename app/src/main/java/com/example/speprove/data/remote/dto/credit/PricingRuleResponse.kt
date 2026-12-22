package com.example.speprove.data.remote.dto.credit

data class PricingRuleResponse(
    val id: String,
    val type: String,
    val part: Int?,
    val points: Int
)
