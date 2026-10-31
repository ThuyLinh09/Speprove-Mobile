package com.example.speprove.domain.useCases

import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceHistoryPage
import com.example.speprove.domain.repository.CreditRepository
import jakarta.inject.Inject

class GetCreditLogsUseCase @Inject constructor(
    private val repository: CreditRepository
) {
    suspend fun getCreditLog(
        page: Int,
        limit: Int,
        filter: BalanceFilter,
        search: String
    ): BalanceHistoryPage {
        return repository.getListCreditLog(
            page = page,
            limit = limit,
            filter = filter,
            search = search
        )
    }
}