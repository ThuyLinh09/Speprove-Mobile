package com.example.speprove.presentation.screens.practice.questionList

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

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
