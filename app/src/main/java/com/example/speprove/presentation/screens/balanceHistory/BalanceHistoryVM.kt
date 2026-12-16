package com.example.speprove.presentation.screens.balanceHistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.useCases.CreditUseCase
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BalanceHistoryVM @Inject constructor(
    private val creditUseCase: CreditUseCase
) : ViewModel() {
    private val balancePager = PagedListStateHolder<CreditLog, CreditLogFilter>(
        scope = viewModelScope,
        initialFilter = CreditLogFilter.ALL,
        itemKey = { it.id },
        loadPage = { request ->
            creditUseCase.getCreditLogs(
                page = request.page,
                limit = request.limit,
                filter = request.filter,
                search = request.search
            )
        }
    )

    val uiState = balancePager.state

    init {
        balancePager.refresh()
    }

    fun setBalanceSearch(search: String) = balancePager.search(search)

    fun setBalanceFilter(filter: CreditLogFilter) = balancePager.setFilter(filter)

    fun loadBalanceTransactions() = balancePager.refresh()

    fun loadMoreBalanceTransactions() = balancePager.loadMore()
}
