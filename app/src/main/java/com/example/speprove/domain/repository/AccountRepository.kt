package com.example.speprove.domain.repository

import com.example.speprove.data.remote.dto.account.UpdateProfileRequest
import com.example.speprove.domain.models.account.Account

interface AccountRepository {
    suspend fun updateProfile(request: UpdateProfileRequest): Account
    suspend fun getProfile(): Account

}