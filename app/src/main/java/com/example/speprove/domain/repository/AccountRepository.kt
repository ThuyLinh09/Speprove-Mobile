package com.example.speprove.domain.repository

import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account

interface AccountRepository {
    suspend fun updateProfile(params: UpdateProfileParams): Account
    suspend fun getProfile(): Account
    suspend fun getAccountId(): String

}
