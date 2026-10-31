package com.example.speprove.presentation.screens.balanceHistory

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceTransaction
import com.example.speprove.domain.repository.CreditRepository
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.pagination.PageResult
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import com.example.speprove.presentation.screens.account.AccountRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BalanceHistoryVM @Inject constructor(
    private val creditLogRepository: CreditRepository,
    @ApplicationContext private val context: Context,
): ViewModel(){

    private val _uiState = MutableStateFlow(
        BalanceHistoryUiState()
    )
    val uiState: StateFlow<BalanceHistoryUiState> = _uiState.asStateFlow()

    private val balancePager = PagedListStateHolder<BalanceTransaction, BalanceFilter>(
        scope = viewModelScope,
        initialFilter = BalanceFilter.ALL,
        itemKey = { it.id },
        loadPage = { request ->
            val result = creditLogRepository.getListCreditLog(
                page = request.page, limit = request.limit, filter = request.filter, search = request.search
            )
            PageResult(result.items, result.pagination.page, result.pagination.total, result.pagination.hasNext)
        }
    )

    init {
        viewModelScope.launch {
            balancePager.state.collect { page ->
                _uiState.update {
                    it.copy(
                        balanceTransactions = page.items,
                        balanceSearch = page.search,
                        balanceFilter = page.filter,
                        balancePage = page.page,
                        balanceTotal = page.total,
                        balanceHasNext = page.hasNext,
                        balanceLoadingMore = page.isLoadingMore,
                        balanceLoadMoreError = page.loadMoreError?.let(::balanceErrorMessage),
                        balanceState = when {
                            page.isLoading -> AccountRequestState.Loading
                            page.error != null -> AccountRequestState.Error(balanceErrorMessage(page.error))
                            page.hasLoaded -> AccountRequestState.Success
                            else -> AccountRequestState.Idle
                        }
                    )
                }
            }
        }
    }

    fun setBalanceSearch(search: String) = balancePager.search(search)

    fun setBalanceFilter(filter: BalanceFilter) = balancePager.setFilter(filter)

    fun loadBalanceTransactions() = balancePager.refresh()

    fun loadMoreBalanceTransactions() = balancePager.loadMore()

    private fun balanceErrorMessage(error: Exception): String =
        if (error is AppException) context.getString(ErrorMessageProvider.get(error))
        else context.getString(R.string.balance_history_error)
}