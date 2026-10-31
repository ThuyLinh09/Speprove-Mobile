package com.example.speprove.presentation.screens.balanceHistory

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.screens.balanceHistory.components.BalanceHistoryBody

@Composable
fun BalanceHistoryScreen(
    balanceHistoryVM: BalanceHistoryVM = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by balanceHistoryVM.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(balanceHistoryVM) {
        balanceHistoryVM.loadBalanceTransactions()
    }
    BalanceHistoryBody(
        state = state,
        onBack = onBack,
        onFilter = balanceHistoryVM::setBalanceFilter,
        onSearch = balanceHistoryVM::setBalanceSearch,
        onRefresh = {
            balanceHistoryVM.loadBalanceTransactions()
        },
        onLoadMore = balanceHistoryVM::loadMoreBalanceTransactions
    )
}
