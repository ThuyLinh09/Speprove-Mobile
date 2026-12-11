package com.example.speprove.presentation.screens.practice.questionList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.speprove.R
import com.example.speprove.domain.models.pagination.Pagination
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.UiRequestState

@Composable
internal fun QuestionListPopup(
    questions: List<Question>,
    selectedQuestionId: String?,
    onQuestionSelected: (Question) -> Unit,
    onDismiss: () -> Unit,
    pagination: Pagination?,
    loadMoreState: UiRequestState,
    onLoadMore: () -> Unit
) {
    val selectedIndex = questions.indexOfFirst { it.id == selectedQuestionId }.coerceAtLeast(0)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.72f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.practice_question_list),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.practice_close_question_list)) }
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
    }
}
