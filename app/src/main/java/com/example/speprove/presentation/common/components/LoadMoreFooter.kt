package com.example.speprove.presentation.common.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.speprove.domain.exception.AppException
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.ui.theme.SpeproveTheme

fun LazyListScope.loadMoreFooter(
    hasNext: Boolean,
    onLoadMore: () -> Unit,
    isLoading: Boolean = false,
    error: AppException? = null,
    key: String = "load-more-footer",
    autoLoad: Boolean = false,
    @StringRes loadMoreLabel: Int = R.string.load_more
) {
    if (!hasNext && !isLoading && error == null) return

    item(key = key) {
        if (autoLoad && hasNext && !isLoading && error == null) {
            val loadMore by rememberUpdatedState(onLoadMore)
            LaunchedEffect(Unit) { loadMore() }
        }
        LoadMoreFooter(
            hasNext = hasNext,
            onLoadMore = onLoadMore,
            isLoading = isLoading,
            error = error,
            loadMoreLabel = loadMoreLabel
        )
    }
}

@Composable
fun LoadMoreFooter(
    hasNext: Boolean,
    onLoadMore: () -> Unit,
    isLoading: Boolean = false,
    error: AppException? = null,
    @StringRes loadMoreLabel: Int = R.string.load_more
) {
    when {
        isLoading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp))
        }
        error != null -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(ErrorMessageProvider.get(error)),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onLoadMore) { Text(stringResource(R.string.retry)) }
        }
        hasNext -> OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(loadMoreLabel))
        }
    }
}

@Preview(name = "Pagination states", widthDp = 360, showBackground = true)
@Composable
private fun LoadMoreFooterPreview() {
    SpeproveTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LoadMoreFooter(hasNext = true, onLoadMore = {})
            LoadMoreFooter(hasNext = true, onLoadMore = {}, isLoading = true)
            LoadMoreFooter(hasNext = true, onLoadMore = {}, error = AppException.NetworkUnavailable)
        }
    }
}
