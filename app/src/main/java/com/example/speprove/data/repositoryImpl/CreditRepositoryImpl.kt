package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.account.CreditLogMapper
import com.example.speprove.data.mapper.pagination.PaginationMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CreditLogPage
import com.example.speprove.domain.repository.CreditRepository
import javax.inject.Inject

class CreditRepositoryImpl @Inject constructor(private val api: ApiInterface) : CreditRepository {
    override suspend fun getListCreditLog(page: Int, limit: Int, filter: CreditLogFilter, search: String): CreditLogPage {
        val query = ListQuery(page = page, limit = limit, search = search)
        val response = ApiRequest.requireBody {
            api.getCreditLogs(pagination = query.toQueryMap(), refType = filter.apiValue)
        }
        val logs = response.data ?: throw AppException.InvalidServerResponse
        val pagination = response.meta ?: throw AppException.InvalidServerResponse
        return CreditLogPage(
            items = logs.map(CreditLogMapper::toDomain),
            pagination = PaginationMapper.toDomain(pagination)
        )
    }
}
