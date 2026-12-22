package com.example.speprove.data.repositoryImpl

import com.example.speprove.data.error.ApiRequest
import com.example.speprove.data.mapper.account.CreditLogMapper
import com.example.speprove.data.mapper.credit.PricingMapper
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.query.ListQuery
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.Pricing
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.CreditRepository
import javax.inject.Inject

class CreditRepositoryImpl @Inject constructor(private val api: ApiInterface) : CreditRepository {
    override suspend fun getPricing(): Pricing =
        PricingMapper.toDomain(ApiRequest.requireData { api.getPricing() })

    override suspend fun getListCreditLog(page: Int, limit: Int, filter: CreditLogFilter, search: String): Page<CreditLog> {
        val query = ListQuery(page = page, limit = limit, search = search)
        return ApiRequest.requirePage(CreditLogMapper) {
            api.getCreditLogs(pagination = query.toQueryMap(), refType = filter.apiValue)
        }
    }
}
