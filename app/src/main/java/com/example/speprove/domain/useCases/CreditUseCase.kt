package com.example.speprove.domain.useCases

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.Pricing
import com.example.speprove.domain.models.pagination.Page
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.CreditRepository
import javax.inject.Inject

class CreditUseCase @Inject constructor(
    private val repository: CreditRepository,
    private val accountRepository: AccountRepository
) {
    suspend fun getPricing(): Pricing = repository.getPricing()

    suspend fun requireSufficientBalance(cost: Int) {
        if (accountRepository.getProfile().balance < cost) throw AppException.InsufficientBalance
    }

    suspend fun getCreditLogs(
        page: Int,
        limit: Int,
        filter: CreditLogFilter,
        search: String
    ): Page<CreditLog> = repository.getListCreditLog(page, limit, filter, search)
}
