package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.NetworkExceptionMapper
import com.example.speprove.data.mapper.account.CreditLogMapper
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.data.remote.dto.ApiResponse
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CrediLogPage
import com.example.speprove.domain.repository.CreditRepository
import com.google.gson.Gson
import java.io.IOException
import javax.inject.Inject

class CreditRepositoryImpl @Inject constructor(private val api: ApiInterface) : CreditRepository {
    override suspend fun getListCreditLog(page: Int, limit: Int, filter: CreditLogFilter, search: String): CrediLogPage {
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
        val result = body.data?.data ?: throw IOException("Empty credit log data")
        return CrediLogPage(
            items = result.map(CreditLogMapper::toDomain),
            pagination = PaginationMapper.toDomain(
                body.data.pagination ?: throw IOException("Empty pagination metadata")
            )
        )
    }
}
