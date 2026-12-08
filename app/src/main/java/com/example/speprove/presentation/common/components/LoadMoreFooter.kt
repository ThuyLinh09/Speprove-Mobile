package com.example.speprove.presentation.common.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

/** Add at the end of a LazyColumn. No item (or extra spacing) is added when pagination is exhausted. */
fun LazyListScope.loadMoreFooter(
    hasNext: Boolean,
    onLoadMore: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    key: Any = "load-more-footer",
    loadMoreLabel: String? = null
) {
    if (hasNext || isLoading || errorMessage != null) {
        item(key = key) {
            LoadMoreFooter(hasNext = hasNext, onLoadMore = onLoadMore, isLoading = isLoading,
                errorMessage = errorMessage, loadMoreLabel = loadMoreLabel)
        }
    }
}

@Composable
fun LoadMoreFooter(
    hasNext: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    loadMoreLabel: String? = null,
    retryLabel: String = stringResource(R.string.retry)
) {
    when {
        isLoading -> Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp))
        }
        errorMessage != null -> Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onLoadMore) { Text(retryLabel) }
        }
        hasNext -> OutlinedButton(onClick = onLoadMore, modifier = modifier.fillMaxWidth()) {
            Text(loadMoreLabel ?: stringResource(R.string.load_more))
        }
    }
}

/** Start loading when the footer enters the lazy list. Errors require an explicit retry. */
@Composable
fun AutoLoadMoreFooter(
    hasNext: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onLoadMore: () -> Unit
) {
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(hasNext, isLoading, errorMessage) {
        if (hasNext && !isLoading && errorMessage == null) loadMore()
    }
    LoadMoreFooter(
        hasNext = hasNext,
        isLoading = isLoading,
        errorMessage = errorMessage,
        onLoadMore = onLoadMore
    )
}

@Preview(name = "Pagination states", widthDp = 360, showBackground = true)
@Composable
private fun LoadMoreFooterPreview() {
    SpeproveTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LoadMoreFooter(hasNext = true, onLoadMore = {})
            LoadMoreFooter(hasNext = true, onLoadMore = {}, isLoading = true)
            LoadMoreFooter(hasNext = true, onLoadMore = {}, errorMessage = "Không thể tải thêm dữ liệu.")
        }
    }
}
