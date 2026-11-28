package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.account.AccountMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.repository.AccountRepository
import javax.inject.Inject

class AccountRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface
) : AccountRepository {
    override suspend fun updateProfile(params: UpdateProfileParams): Account {
        val data = ApiRequest.requireData { apiInterface.updateProfile(params) }
        return AccountMapper.toDomain(data)
    }

    override suspend fun getProfile(): Account {
        val data = ApiRequest.requireData { apiInterface.getMyAccount() }
        return AccountMapper.toDomain(data)
    }
}
