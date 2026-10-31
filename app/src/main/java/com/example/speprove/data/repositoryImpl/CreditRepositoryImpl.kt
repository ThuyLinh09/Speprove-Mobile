package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.account.CreditLogMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.api.ApiResponse
import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceHistoryPage
import com.example.speprove.domain.repository.CreditRepository
import com.google.gson.Gson
import java.io.IOException
import javax.inject.Inject

class CreditRepositoryImpl @Inject constructor(private val api: ApiInterface) : CreditRepository {
    override suspend fun getListCreditLog(page: Int, limit: Int, filter: BalanceFilter, search: String): BalanceHistoryPage {
        val pagination = ListQuery(page = page, limit = limit, search = search)
        val response = api.getCreditLogs(pagination = pagination.toQueryMap(), refType = filter.apiValue)
        if (!response.isSuccessful) {
            val error = runCatching {
                Gson().fromJson(response.errorBody()?.string(), ApiResponse::class.java)
            }.getOrNull()
            throw NetworkExceptionMapper.map(error?.errorCode)
        }
        val body = response.body() ?: throw IOException("Empty response")
        if (!body.success) throw NetworkExceptionMapper.map(body.errorCode)
        val result = body.data ?: throw IOException("Empty credit log data")
        return BalanceHistoryPage(result.map(CreditLogMapper::toDomain), body.meta?: throw IOException("Empty pagination metadata"))
    }
}
