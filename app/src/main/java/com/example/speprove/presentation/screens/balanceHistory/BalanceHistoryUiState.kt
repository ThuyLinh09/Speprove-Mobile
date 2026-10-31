package com.example.speprove.presentation.screens.balanceHistory

import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceTransaction
import com.example.speprove.presentation.screens.account.AccountRequestState

data class BalanceHistoryUiState(
    val balanceTransactions: List<BalanceTransaction> = emptyList(),
    val balanceSearch: String = "",
    val balanceFilter: BalanceFilter = BalanceFilter.ALL,
    val balancePage: Int = 0,
    val balanceHasNext: Boolean = false,
    val balanceTotal: Int = 0,
    val balanceLoadingMore: Boolean = false,
    val balanceLoadMoreError: String? = null,
    val balanceState: AccountRequestState = AccountRequestState.Idle,
)