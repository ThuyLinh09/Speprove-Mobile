package com.example.speprove.presentation.screens.balanceHistory.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.EmptyHistoryCard
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.balanceHistory.BalanceHistoryUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceHistoryBody(
    state: BalanceHistoryUiState,
    onBack: () -> Unit = {},
    onFilter: (CreditLogFilter) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val config = LocalConfiguration.current
    val shortHint = config.screenWidthDp < 340 || config.fontScale > 1.2f
    val focus = LocalFocusManager.current
    val loading = state.balanceState == UiRequestState.Loading
    val filtered = state.creditLogFilter != CreditLogFilter.ALL
    val showCount = state.balanceState == UiRequestState.Success || state.creditLogs.isNotEmpty()
    val loadMoreLabel = stringResource(R.string.balance_history_load_more)
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings_balance_history),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchFilterBar(
                    query = state.balanceSearch,
                    onQueryChange = {
                        listState.requestScrollToItem(0)
                        onSearch(it)
                    },
                    options = emptyList(),
                    selectedFilter = Unit,
                    onFilterChange = {},
                    modifier = Modifier.weight(1f),
                    placeholder = stringResource(if (shortHint) R.string.search else R.string.balance_history_search)
                )
                TransactionFilter(state.creditLogFilter) {
                    listState.requestScrollToItem(0)
                    onFilter(it)
                }
            }
            PullToRefreshBox(
                isRefreshing = loading && state.balancePage > 0,
                onRefresh = {
                    if (!loading && !state.balanceLoadingMore) {
                        focus.clearFocus()
                        onRefresh()
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered || showCount) {
                        item("summary") {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (showCount) stringResource(R.string.balance_history_count, state.balanceTotal) else "",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (filtered) {
                                    InputChip(
                                        selected = true,
                                        onClick = {
                                            focus.clearFocus()
                                            onFilter(CreditLogFilter.ALL)
                                        },
                                        label = { Text(stringResource(state.creditLogFilter.labelRes())) },
                                        trailingIcon = {
                                            Icon(Icons.Default.Close, stringResource(R.string.balance_history_clear_filter), Modifier.size(18.dp))
                                        }
                                    )
                                }
                            }
                        }
                    }
                    when (val request = state.balanceState) {
                        UiRequestState.Loading, UiRequestState.Idle -> if (state.creditLogs.isEmpty()) {
                            items(4, key = { "skeleton-$it" }) { SkeletonCard(height = 112.dp, showLeading = false) }
                        }
                        is UiRequestState.Error -> item("error") {
                            Column {
                                Text(
                                    stringResource(ErrorMessageProvider.get(request.exception)),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
                            }
                        }
                        UiRequestState.Success -> if (state.creditLogs.isEmpty()) {
                            item("empty") {
                                EmptyHistoryCard(
                                    stringResource(
                                        if (filtered || state.balanceSearch.isNotBlank()) R.string.balance_history_empty_filter
                                        else R.string.balance_history_empty
                                    )
                                )
                            }
                        }
                    }
                    items(state.creditLogs, key = { "transaction-${it.id}" }) { BalanceTransactionCard(it) }
                    loadMoreFooter(
                        hasNext = state.balanceHasNext && state.balanceState == UiRequestState.Success,
                        onLoadMore = onLoadMore,
                        isLoading = state.balanceLoadingMore,
                        errorMessage = state.balanceLoadMoreError,
                        key = "balance-pagination",
                        loadMoreLabel = loadMoreLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionFilter(selected: CreditLogFilter, onFilter: (CreditLogFilter) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    Box {
        FilledTonalIconButton(
            onClick = {
                focus.clearFocus()
                expanded = true
            },
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (selected == CreditLogFilter.ALL) colors.surfaceBright else colors.primaryContainer,
                contentColor = colors.primary
            )
        ) {
            Icon(Icons.Default.FilterList, stringResource(R.string.filter))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CreditLogFilter.entries.forEach { filter ->
                DropdownMenuItem(
                    text = { Text(stringResource(filter.labelRes())) },
                    trailingIcon = {
                        if (filter == selected) Icon(Icons.Default.Check, null, tint = colors.primary)
                    },
                    onClick = {
                        expanded = false
                        if (filter != selected) onFilter(filter)
                    }
                )
            }
        }
    }
}

internal fun CreditLogFilter.labelRes(): Int = when (this) {
    CreditLogFilter.ALL -> R.string.all
    CreditLogFilter.PAYMENT -> R.string.balance_history_payment
    CreditLogFilter.USAGE -> R.string.balance_history_usage
    CreditLogFilter.REFUND -> R.string.balance_history_refund
    CreditLogFilter.MANUAL -> R.string.balance_history_manual
}

private val historyPreview = BalanceHistoryUiState(
    balanceState = UiRequestState.Success,
    balancePage = 1,
    balanceTotal = 4,
    creditLogs = listOf(
        CreditLog("1", "IELTS Speaking · Full Test", -100, 1140, "2026-10-29T03:00:00Z", 1240, "usage"),
        CreditLog("2", "Gói 1.200 credit", 1200, 1240, "2026-10-28T03:00:00Z", 40, "payment"),
        CreditLog("3", "Hoàn credit do lỗi chấm bài luyện tập Speaking Part 2", 20, 40, "2026-10-27T03:00:00Z", 20, "refund"),
        CreditLog("4", "Điều chỉnh số dư", 20, 20, "2026-10-26T03:00:00Z", 0, "manual")
    )
)

@Preview(name = "Credit history - Light", widthDp = 393, heightDp = 852)
@Preview(name = "Credit history - Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Credit history - Narrow", widthDp = 320, heightDp = 760, fontScale = 1.2f)
@Composable
private fun BalanceHistoryPreview() {
    SpeproveTheme { BalanceHistoryBody(historyPreview) }
}

@Preview(name = "Credit history - Filtered", widthDp = 360, heightDp = 640)
@Preview(name = "Credit history - Filtered dark", widthDp = 360, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FilteredHistoryPreview() {
    SpeproveTheme {
        BalanceHistoryBody(
            historyPreview.copy(
                balanceSearch = "Speaking",
                creditLogFilter = CreditLogFilter.REFUND,
                balanceTotal = 1,
                creditLogs = historyPreview.creditLogs.filter { it.refType == "refund" }
            )
        )
    }
}

@Preview(name = "Credit history - Empty", widthDp = 360, heightDp = 640)
@Preview(name = "Credit history - Empty dark", widthDp = 360, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptyHistoryPreview() {
    SpeproveTheme {
        BalanceHistoryBody(historyPreview.copy(balanceTotal = 0, creditLogs = emptyList()))
    }
}
