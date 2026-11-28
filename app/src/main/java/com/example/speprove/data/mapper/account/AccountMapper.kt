package com.example.speprove.data.mapper.account

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.account.AccountResponse
import com.example.speprove.domain.models.account.Account

object AccountMapper: BaseMapper<AccountResponse, Account> {
    override fun toDomain(response: AccountResponse): Account {
        return Account(
            id = response.id,
            username = response.username,
            email = response.email,
            fullName = response.fullName,
            avatarUrl = response.avatarUrl,
            kind = response.kind,
            status = response.status,
            createdAt = response.createdAt,
            selectedVoiceId = response.selectedVoiceId,
            balance = response.balance,
            hasPassword = response.hasPassword
        )
    }
}
