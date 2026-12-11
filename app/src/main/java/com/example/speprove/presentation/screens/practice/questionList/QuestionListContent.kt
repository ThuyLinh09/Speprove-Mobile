package com.example.speprove.presentation.screens.practice.questionList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.loadMoreFooter
import kotlinx.coroutines.flow.first

internal const val QUESTION_PREFETCH_DISTANCE = 5

@Composable
internal fun QuestionListContent(
    questions: List<Question>,
    onQuestionSelected: (Question) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    heading: String? = null,
    selectedQuestionId: String? = null,
    pagination: Pagination? = null,
    loadMoreState: UiRequestState = UiRequestState.Idle,
    onLoadMore: () -> Unit = {}
) {
    val loadMore by rememberUpdatedState(onLoadMore)
    val headingCount = if (heading == null) 0 else 1
    val prefetchIndex = (questions.lastIndex - QUESTION_PREFETCH_DISTANCE).coerceAtLeast(0) + headingCount
    LaunchedEffect(listState, pagination, loadMoreState, prefetchIndex) {
        if (pagination?.hasNext != true || loadMoreState != UiRequestState.Idle) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .first { index -> index != null && index >= prefetchIndex }
        loadMore()
    }
    val loadMoreError = (loadMoreState as? UiRequestState.Error)?.let {
        stringResource(ErrorMessageProvider.get(it.exception))
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (heading != null) {
            item(key = "heading") {
                Text(
                    text = heading,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        itemsIndexed(questions, key = { _, question -> "question-" + question.id }) { index, question ->
            QuestionItem(
                number = index + 1,
                content = question.content,
                selected = question.id == selectedQuestionId,
                onClick = { onQuestionSelected(question) }
            )
        }
        loadMoreFooter(
            hasNext = false,
            isLoading = loadMoreState == UiRequestState.Loading,
            errorMessage = loadMoreError,
            onLoadMore = onLoadMore
        )
    }
}
