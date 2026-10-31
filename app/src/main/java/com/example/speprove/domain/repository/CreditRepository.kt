package com.example.speprove.domain.repository

import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceHistoryPage

interface CreditRepository {
    suspend fun getListCreditLog(page: Int, limit: Int, filter: BalanceFilter, search: String = ""): BalanceHistoryPage
}
