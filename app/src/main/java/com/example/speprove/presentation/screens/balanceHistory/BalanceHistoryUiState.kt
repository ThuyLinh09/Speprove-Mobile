package com.example.speprove.presentation.screens.balanceHistory

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.presentation.common.UiRequestState

data class BalanceHistoryUiState(
    val creditLogs: List<CreditLog> = emptyList(),
    val balanceSearch: String = "",
    val creditLogFilter: CreditLogFilter = CreditLogFilter.ALL,
    val balancePage: Int = 0,
    val balanceHasNext: Boolean = false,
    val balanceTotal: Int = 0,
    val balanceLoadingMore: Boolean = false,
    val balanceLoadMoreError: AppException? = null,
    val balanceState: UiRequestState = UiRequestState.Idle,
)