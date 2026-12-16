package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.CreditRepository
import javax.inject.Inject

class CreditUseCase @Inject constructor(
    private val repository: CreditRepository
) {
    suspend fun getCreditLogs(
        page: Int,
        limit: Int,
        filter: CreditLogFilter,
        search: String
    ): Page<CreditLog> = repository.getListCreditLog(page, limit, filter, search)
}
