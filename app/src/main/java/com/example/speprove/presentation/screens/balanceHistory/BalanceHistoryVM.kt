package com.example.speprove.presentation.screens.balanceHistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.useCases.GetCreditLogsUseCase
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BalanceHistoryVM @Inject constructor(
    private val getCreditLogs: GetCreditLogsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BalanceHistoryUiState()
    )
    val uiState: StateFlow<BalanceHistoryUiState> = _uiState.asStateFlow()

    private val balancePager = PagedListStateHolder<CreditLog, CreditLogFilter>(
        scope = viewModelScope,
        initialFilter = CreditLogFilter.ALL,
        itemKey = { it.id },
        loadPage = { request ->
            val result = getCreditLogs.getCreditLog(
                page = request.page, limit = request.limit, filter = request.filter, search = request.search
            )
            PageResult(result.items, result.pagination)
        }
    )

    init {
        balancePager.refresh()
        viewModelScope.launch {
            balancePager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        creditLogs = page.items,
                        balanceSearch = page.search,
                        creditLogFilter = page.filter,
                        balancePage = page.page,
                        balanceTotal = page.total,
                        balanceHasNext = page.hasNext,
                        balanceLoadingMore = page.isLoadingMore,
                        balanceLoadMoreError = page.loadMoreError,
                        balanceState = page.requestState
                    )
                }
            }
        }
    }

    fun setBalanceSearch(search: String) = balancePager.search(search)

    fun setBalanceFilter(filter: CreditLogFilter) = balancePager.setFilter(filter)

    fun loadBalanceTransactions() = balancePager.refresh()

    fun loadMoreBalanceTransactions() = balancePager.loadMore()
}
