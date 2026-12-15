package com.example.speprove.domain.repository

import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CreditLogPage

interface CreditRepository {
    suspend fun getListCreditLog(page: Int, limit: Int, filter: CreditLogFilter, search: String = ""): CreditLogPage
}
