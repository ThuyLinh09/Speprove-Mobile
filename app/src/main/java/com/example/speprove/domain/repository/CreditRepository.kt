package com.example.speprove.domain.repository

import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.pagination.Page

interface CreditRepository {
    suspend fun getListCreditLog(page: Int, limit: Int, filter: CreditLogFilter, search: String = ""): Page<CreditLog>
}
