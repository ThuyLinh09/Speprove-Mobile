package com.example.speprove.presentation.screens.practice.questionList

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.ui.theme.SpeproveTheme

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
