package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.screens.practice.PracticeQuestionListState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.flow.first

@Composable
internal fun QuestionBody(
    state: PracticeQuestionListState,
    listState: LazyListState,
    heading: String,
    onQuestionSelected: (Question) -> Unit,
    onRetry: () -> Unit,
    onCardExpandedChange: (Question, Boolean) -> Unit = { _, _ -> },
    onLoadMore: () -> Unit = {}
) {
    if (state.requestState != UiRequestState.Success || state.questions.isEmpty()) {
        QuestionListStatus(state.requestState, onRetry)
    } else {
        QuestionListContent(
            state = state,
            listState = listState,
            heading = heading,
            modifier = Modifier.fillMaxSize(),
            onQuestionSelected = onQuestionSelected,
            onCardExpandedChange = onCardExpandedChange,
            onLoadMore = onLoadMore
        )
    }
}

@Composable
internal fun QuestionListStatus(
    requestState: UiRequestState,
    onRetry: () -> Unit,
    loadingMessage: String = stringResource(R.string.practice_questions_loading)
) {
    val loading = requestState == UiRequestState.Idle || requestState == UiRequestState.Loading
    val message = when (requestState) {
        is UiRequestState.Error -> stringResource(ErrorMessageProvider.get(requestState.exception))
        UiRequestState.Success -> stringResource(R.string.practice_questions_empty)
        else -> loadingMessage
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        if (loading) CircularProgressIndicator()
        Text(
            text = message,
            textAlign = TextAlign.Center,
            color = if (requestState is UiRequestState.Error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!loading) {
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
            category = null,
            bulletPoints = null,
            childPart3 = null
        )
    }

    SpeproveTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ToolBarComponent(title = "Hometown", onBackPress = {}) }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                QuestionBody(
                    state = PracticeQuestionListState(questions = questions, requestState = UiRequestState.Success),
                    listState = rememberLazyListState(),
                    heading = "Câu hỏi",
                    onQuestionSelected = {},
                    onRetry = {}
                )
            }
        }
    }
}

@Preview(name = "Part 2 & 3 - Light", widthDp = 393, heightDp = 780)
@Preview(name = "Part 2 & 3 - Dark", widthDp = 393, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Part 2 & 3 - Narrow", widthDp = 320, heightDp = 680, fontScale = 1.2f)
@Composable
private fun Part2QuestionListPreview() {
    fun card(id: String, prompt: String, vararg followUps: String) = Question(
        id, id, prompt, 2, 1, "event", null,
        childPart3 = followUps.mapIndexed { index, text ->
            Question("$id-$index", "$id-$index", text, 3, index + 1, null, null)
        }
    )
    val questions = listOf(
        card(
            "trip", "Describe a journey you remember well.",
            "Why do some people prefer to travel alone?",
            "How has technology changed the way people plan their trips?"
        ),
        card(
            "festival", "Describe a festival you enjoyed.",
            "Why are traditional festivals important?",
            "How do celebrations differ between generations?",
            "What can visitors learn from local festivals?"
        ),
        card("concert", "Describe a concert you attended.")
    )
    var expanded by remember { mutableStateOf(mapOf("trip" to UiRequestState.Success)) }
    SpeproveTheme {
        Scaffold(topBar = { ToolBarComponent(title = "Events", onBackPress = {}) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                QuestionBody(
                    state = PracticeQuestionListState(
                        questions = questions, requestState = UiRequestState.Success, expandedCards = expanded
                    ),
                    listState = rememberLazyListState(),
                    heading = stringResource(R.string.practice_part2_list_title),
                    onQuestionSelected = {},
                    onRetry = {},
                    onCardExpandedChange = { card, open ->
                        expanded = if (open) expanded + (card.id to UiRequestState.Success) else expanded - card.id
                    }
                )
            }
        }
    }
}

@Composable
internal fun QuestionListSheetContent(
    part: Int,
    state: PracticeQuestionListState,
    selectedQuestionId: String?,
    onQuestionSelected: (Question) -> Unit,
    onDismiss: () -> Unit,
    onCardExpandedChange: (Question, Boolean) -> Unit = { _, _ -> },
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = state.questions.indexOfFirst { it.id == selectedQuestionId }.coerceAtLeast(0)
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
            state = state,
            selectedQuestionId = selectedQuestionId,
            listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex),
            modifier = Modifier.weight(1f),
            onQuestionSelected = onQuestionSelected,
            onCardExpandedChange = onCardExpandedChange,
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
            order = index, category = null,
            bulletPoints = null, childPart3 = null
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
                    state = PracticeQuestionListState(questions = questions, requestState = UiRequestState.Success),
                    selectedQuestionId = questions.first().id,
                    onQuestionSelected = {},
                    onDismiss = {},
                    onLoadMore = {}
                )
            }
        }
    }
}

internal const val QUESTION_PREFETCH_DISTANCE = 5

@Composable
private fun QuestionListContent(
    state: PracticeQuestionListState,
    onQuestionSelected: (Question) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    heading: String? = null,
    selectedQuestionId: String? = null,
    onCardExpandedChange: (Question, Boolean) -> Unit,
    onLoadMore: () -> Unit = {}
) {
    val questions = state.questions
    val pagination = state.pagination
    val loadMoreState = state.loadMoreState
    val loadMore by rememberUpdatedState(onLoadMore)
    val headingCount = if (heading == null) 0 else 1
    val prefetchIndex = (questions.lastIndex - QUESTION_PREFETCH_DISTANCE).coerceAtLeast(0) + headingCount
    LaunchedEffect(listState, pagination, loadMoreState, prefetchIndex) {
        if (pagination?.hasNext != true || loadMoreState != UiRequestState.Idle) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .first { index -> index != null && index >= prefetchIndex }
        loadMore()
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
                question = question,
                selected = question.id == selectedQuestionId,
                expansion = state.expandedCards[question.id],
                onExpandedChange = { onCardExpandedChange(question, it) },
                onQuestionSelected = onQuestionSelected
            )
        }
        loadMoreFooter(
            hasNext = false,
            isLoading = loadMoreState == UiRequestState.Loading,
            error = (loadMoreState as? UiRequestState.Error)?.exception,
            onLoadMore = onLoadMore
        )
    }
}

@Composable
private fun QuestionItem(
    number: Int,
    question: Question,
    selected: Boolean,
    expansion: UiRequestState?,
    onExpandedChange: (Boolean) -> Unit,
    onQuestionSelected: (Question) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = cardBorder()
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) { onQuestionSelected(question) }
                    .semantics { this.selected = selected }
                    .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "$number.", style = MaterialTheme.typography.bodyLarge)
                Text(question.content, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            if (question.part == 2) {
                Part3Section(question, expansion, onExpandedChange, onQuestionSelected)
            }
        }
    }
}
