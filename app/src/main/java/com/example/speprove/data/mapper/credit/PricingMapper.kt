package com.example.speprove.data.mapper.credit

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.credit.PricingRuleResponse
import com.example.speprove.domain.models.credit.Pricing
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

object PricingMapper : BaseMapper<List<PricingRuleResponse>, Pricing> {
    override fun toDomain(response: List<PricingRuleResponse>): Pricing {
        val practice = mutableMapOf<Int, Int>()
        val mock = mutableMapOf<SpeakingSessionType, Int>()
        for (rule in response) {
            if (rule.points <= 0) continue
            when (rule.type) {
                "PRACTICE" -> rule.part?.let { practice[it] = rule.points }
                "MOCK" -> {
                    val mode = SpeakingSessionType.entries.firstOrNull {
                        !it.isLevelTest && it.pricingPart == rule.part
                    } ?: continue
                    mock[mode] = rule.points
                }
            }
        }
        return Pricing(practice, mock)
    }
}
