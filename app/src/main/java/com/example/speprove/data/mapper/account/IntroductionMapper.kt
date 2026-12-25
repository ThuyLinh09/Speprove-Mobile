package com.example.speprove.data.mapper.account

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.account.IntroductionResponse
import com.example.speprove.domain.models.account.Interest
import com.example.speprove.domain.models.account.Introduction
import com.example.speprove.domain.models.account.Occupation

object IntroductionMapper : BaseMapper<IntroductionResponse, Introduction> {
    override fun toDomain(response: IntroductionResponse): Introduction = Introduction(
        bio = response.bio.orEmpty(),
        occupation = Occupation.entries.firstOrNull { it.name == response.occupation },
        interests = response.interests.orEmpty().mapNotNull { name -> Interest.entries.firstOrNull { it.name == name } }
    )
}
