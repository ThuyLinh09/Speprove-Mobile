package com.example.speprove.data.mapper.account

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.account.AccountResponse
import com.example.speprove.data.remote.dto.account.IntroductionResponse
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.models.account.ProfileDetails

object AccountMapper: BaseMapper<AccountResponse, Account> {
    override fun toDomain(response: AccountResponse): Account {
        return Account(
            id = response.id,
            email = response.email,
            fullName = response.fullName,
            avatarUrl = response.avatarUrl,
            status = response.status,
            createdAt = response.createdAt,
            selectedVoiceId = response.selectedVoiceId,
            balance = response.balance,
            hasPassword = response.hasPassword,
            details = ProfileDetails(
                phone = response.phone.orEmpty(),
                introduction = IntroductionMapper.toDomain(
                    IntroductionResponse(response.bio, response.occupation, response.interests)
                )
            )
        )
    }
}
