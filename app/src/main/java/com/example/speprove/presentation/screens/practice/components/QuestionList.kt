package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.flow.first

@Composable
internal fun QuestionBody(
    requestState: UiRequestState,
    questions: List<Question>,
    listState: LazyListState,
    heading: String,
    onQuestionSelected: (Question) -> Unit,
    onRetry: () -> Unit,
    pagination: Pagination? = null,
    loadMoreState: UiRequestState = UiRequestState.Idle,
    onLoadMore: () -> Unit = {}
) {
    when (requestState) {
        UiRequestState.Idle, UiRequestState.Loading -> QuestionListStatus(
            message = stringResource(R.string.practice_questions_loading)
        )
        is UiRequestState.Error -> QuestionListStatus(
            message = stringResource(ErrorMessageProvider.get(requestState.exception)),
            onRetry = onRetry,
            isError = true
        )
        UiRequestState.Success -> if (questions.isEmpty()) {
            QuestionListStatus(
                message = stringResource(R.string.practice_questions_empty),
                onRetry = onRetry
            )
        } else {
            QuestionListContent(
                questions = questions,
                listState = listState,
                heading = heading,
                modifier = Modifier.fillMaxSize(),
                onQuestionSelected = onQuestionSelected,
                pagination = pagination,
                loadMoreState = loadMoreState,
                onLoadMore = onLoadMore
            )
        }
    }
}

@Composable
private fun QuestionListStatus(message: String, onRetry: (() -> Unit)? = null, isError: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        if (onRetry == null) CircularProgressIndicator()
        Text(
            text = message,
            textAlign = TextAlign.Center,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@Preview(name = "Question list - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Question list - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuestionBodyPreview() {
    val questions = listOf(
        "What do you enjoy most about your hometown?",
        "Has your hometown changed much in recent years?",
        "Would you recommend your hometown to someone who is planning a trip?"
    ).mapIndexed { index, content ->
        Question(
            id = "preview-${index + 1}",
            questionId = "preview-question-${index + 1}",
            content = content,
            part = 1,
            order = index + 1,
            prev = index,
            next = index + 2,
            category = null,
            bulletPoints = null,
            childPart3 = null,
            parent = null
        )
    }

    SpeproveTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ToolBarComponent(showBackButton = true, title = "Hometown") }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                QuestionBody(
                    requestState = UiRequestState.Success,
                    questions = questions,
                    listState = rememberLazyListState(),
                    heading = "Câu hỏi",
                    onQuestionSelected = {},
                    onRetry = {}
                )
            }
        }
    }
}

@Composable
internal fun QuestionListSheetContent(
    part: Int,
    questions: List<Question>,
    selectedQuestionId: String?,
    onQuestionSelected: (Question) -> Unit,
    onDismiss: () -> Unit,
    pagination: Pagination?,
    loadMoreState: UiRequestState,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = questions.indexOfFirst { it.id == selectedQuestionId }.coerceAtLeast(0)
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (part == 2) R.string.practice_part2_list_title else R.string.practice_question_list),
                    style = MaterialTheme.typography.titleLarge
                )
                if (part != 2) {
                    Text(
                        text = stringResource(R.string.practice_question_part, part),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.practice_close_question_list),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        QuestionListContent(
            questions = questions,
            selectedQuestionId = selectedQuestionId,
            listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex),
            modifier = Modifier.weight(1f),
            onQuestionSelected = onQuestionSelected,
            pagination = pagination,
            loadMoreState = loadMoreState,
            onLoadMore = onLoadMore
        )
    }
}

@Preview(name = "Question picker - Light", widthDp = 393, heightDp = 600)
@Preview(name = "Question picker - Dark", widthDp = 393, heightDp = 600, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuestionListSheetPreview() {
    val questions = listOf(
        "What do you enjoy most about your hometown?",
        "Has your hometown changed much in recent years?",
        "Would you recommend your hometown to someone who is planning a trip?"
    ).mapIndexed { index, content ->
        Question(
            id = "forecast-$index", questionId = "question-$index", content = content, part = 1,
            order = index, prev = index - 1, next = index + 1, category = null,
            bulletPoints = null, childPart3 = null, parent = null
        )
    }
    SpeproveTheme {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
            Surface(
                modifier = Modifier.heightIn(max = 360.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                QuestionListSheetContent(
                    part = 1,
                    questions = questions,
                    selectedQuestionId = questions.first().id,
                    onQuestionSelected = {},
                    onDismiss = {},
                    pagination = null,
                    loadMoreState = UiRequestState.Idle,
                    onLoadMore = {}
                )
            }
        }
    }
}

internal const val QUESTION_PREFETCH_DISTANCE = 5

@Composable
private fun QuestionListContent(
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

@Composable
private fun QuestionItem(
    number: Int,
    content: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics {
            role = Role.Button
            this.selected = selected
        },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = "$number.", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = content,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
