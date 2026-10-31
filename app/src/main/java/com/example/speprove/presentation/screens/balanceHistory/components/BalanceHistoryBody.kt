package com.example.speprove.presentation.screens.balanceHistory.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.BalanceFilter
import com.example.speprove.domain.models.account.BalanceTransaction
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.components.ListResultHeader
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.account.AccountRequestState
import com.example.speprove.presentation.screens.balanceHistory.BalanceHistoryUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceHistoryBody(
    state: BalanceHistoryUiState,
    onBack: () -> Unit = {},
    onFilter: (BalanceFilter) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val refreshing = state.balanceState == AccountRequestState.Loading
    val loadMoreLabel = stringResource(R.string.balance_history_load_more)
    val filterOptions = BalanceFilter.entries.map { FilterOption(it, stringResource(it.labelRes())) }
    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text(stringResource(R.string.balance_history_title), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back))
                }
            }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "controls") {
                SearchFilterBar(
                    query = state.balanceSearch,
                    onQueryChange = onSearch,
                    options = filterOptions,
                    selectedFilter = state.balanceFilter,
                    onFilterChange = onFilter
                )
            }
            item(key = "list-header") {
                ListResultHeader(
                    resultText = if (state.balanceState == AccountRequestState.Success)
                        stringResource(R.string.balance_history_count, state.balanceTotal) else null,
                    onRefresh = onRefresh,
                    refreshEnabled = !refreshing && !state.balanceLoadingMore
                )
            }
            if (refreshing || state.balanceState == AccountRequestState.Idle) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp))
                    }
                }
            }
            val error = state.balanceState as? AccountRequestState.Error
            if (error != null) {
                item(key = "error") { BalanceError(error.message, onRefresh) }
            }
            if (state.balanceState == AccountRequestState.Success && state.balanceTransactions.isEmpty()) {
                item(key = "empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null,
                                modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                stringResource(if (state.balanceFilter == BalanceFilter.ALL && state.balanceSearch.isBlank())
                                    R.string.balance_history_empty else R.string.balance_history_empty_filter),
                                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(state.balanceTransactions, key = { "transaction-${it.id}" }) { transaction ->
                BalanceTransactionCard(transaction)
            }
            loadMoreFooter(
                hasNext = state.balanceHasNext && state.balanceState == AccountRequestState.Success,
                onLoadMore = onLoadMore,
                isLoading = state.balanceLoadingMore,
                errorMessage = state.balanceLoadMoreError,
                key = "balance-pagination",
                loadMoreLabel = loadMoreLabel
            )
        }
    }
}

@Composable
private fun BalanceError(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}



private fun BalanceFilter.labelRes(): Int = when (this) {
    BalanceFilter.ALL -> R.string.all
    BalanceFilter.PAYMENT -> R.string.balance_history_payment
    BalanceFilter.USAGE -> R.string.balance_history_usage
    BalanceFilter.REFUND -> R.string.balance_history_refund
    BalanceFilter.MANUAL -> R.string.balance_history_manual
}

@Preview(name = "Balance history · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Balance history · Dark", widthDp = 393, heightDp = 852,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Balance history · Narrow", widthDp = 320, heightDp = 852, fontScale = 1.2f)
@Composable
private fun BalanceHistoryPreview() {
    SpeproveTheme {
        BalanceHistoryBody(
            BalanceHistoryUiState(
                balanceState = AccountRequestState.Success,
                balanceTotal = 3,
                balanceTransactions = listOf(
                    BalanceTransaction(
                        "1",
                        "Thi thử Speaking: FULL TEST",
                        -100,
                        400,
                        "2026-10-29T03:00:00Z",
                        500,
                        "usage"
                    ),
                    BalanceTransaction(
                        "2",
                        "Nạp 500 điểm",
                        500,
                        500,
                        "2026-10-28T03:00:00Z",
                        0,
                        "payment"
                    ),
                    BalanceTransaction(
                        "3", "Hoàn điểm luyện tập Speaking Part 2 do lỗi hệ thống", 20, 20,
                        "2026-10-27T03:00:00Z", 0, "refund"
                    )
                )
            )
        )
    }
}