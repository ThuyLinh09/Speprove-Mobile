package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.mapper.account.AccountMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.params.account.UpdateProfileParams
import com.example.speprove.domain.models.account.Account
import com.example.speprove.domain.repository.AccountRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import org.json.JSONArray

class AccountRepositoryImpl @Inject constructor(
    private val apiInterface: ApiInterface,
    private val tokenStorage: TokenStorage
) : AccountRepository {
    override suspend fun updateProfile(params: UpdateProfileParams): Account {
        val body = JSONObject().apply {
            params.fullName?.let { put("fullName", it) }
            when {
                params.removeAvatar -> put("avatarId", JSONObject.NULL)
                params.avatarId != null -> put("avatarId", params.avatarId)
            }
            params.details?.let { details ->
                put("phone", details.phone.ifEmpty { JSONObject.NULL })
                put("bio", details.introduction.bio)
                put("occupation", details.introduction.occupation?.name ?: JSONObject.NULL)
                put("interests", JSONArray(details.introduction.interests.map { it.name }))
            }
        }.toString().toRequestBody("application/json".toMediaType())
        val data = ApiRequest.requireData { apiInterface.updateProfile(body) }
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
