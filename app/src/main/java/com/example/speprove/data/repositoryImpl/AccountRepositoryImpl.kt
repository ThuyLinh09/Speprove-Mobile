package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.mapper.account.AccountMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.repository.AccountRepository
import javax.inject.Inject

class AccountRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage
) : AccountRepository {
    override suspend fun updateProfile(params: UpdateProfileParams): Account {
        val data = ApiRequest.requireData { apiInterface.updateProfile(params) }
        return AccountMapper.toDomain(data)
    }

    override suspend fun getProfile(): Account {
        val generation = tokenStorage.accountSessionGeneration()
        val data = ApiRequest.requireData { apiInterface.getMyAccount() }
        return AccountMapper.toDomain(data).also { tokenStorage.saveAccountId(it.id, generation) }
    }

    override suspend fun getAccountId(): String {
        tokenStorage.getAccountId()?.let { return it }
        val generation = tokenStorage.accountSessionGeneration() ?: throw AppException.TokenMissing
        val id = ApiRequest.requireData { apiInterface.getMyAccountIdentity() }.id?.takeIf { it.isNotBlank() }
            ?: throw AppException.InvalidServerResponse
        if (tokenStorage.accountSessionGeneration() != generation) throw AppException.SessionExpired
        tokenStorage.saveAccountId(id, generation)
        return id
    }
}
