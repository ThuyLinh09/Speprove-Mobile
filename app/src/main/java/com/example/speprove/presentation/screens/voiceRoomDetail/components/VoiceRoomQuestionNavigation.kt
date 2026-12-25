package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.pagination.PagedListState
import kotlinx.coroutines.CancellationException

@Composable
internal fun RoomPinnedNavigation(
    pinned: PinnedQuestion,
    currentId: String,
    onLoad: suspend (PinnedQuestion) -> List<Question>,
    onSelect: (RoomStudyQuestion) -> Unit
) {
    var group by remember(pinned) { mutableStateOf<List<RoomStudyQuestion>?>(null) }
    var failure by remember(pinned) { mutableStateOf<AppException?>(null) }
    val questions = group
    val error = failure
    when {
        error != null -> ListStateMessage(
            stringResource(ErrorMessageProvider.get(error)),
            stringResource(R.string.retry), { failure = null }, isError = true
        )
        questions == null -> {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            LaunchedEffect(pinned) {
                try {
                    group = pinned.toStudyGroup(onLoad(pinned))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failure = e as? AppException ?: AppException.Unknow
                }
            }
        }
        else -> {
            val index = questions.indexOfFirst { it.questionId == currentId }
            if (index >= 0) RoomQuestionNavigation(index, questions.size) { onSelect(questions[it]) }
        }
    }
}

private fun PinnedQuestion.toStudyGroup(items: List<Question>): List<RoomStudyQuestion> {
    val source = RoomStudyQuestion(this)
    val questions = items.map {
        if (it.questionId == questionId) source else RoomStudyQuestion(it, includeFollowUps = false)
    }
    return if (part == 2) listOf(source) + questions else questions
}

@Composable
internal fun RoomPart1Navigation(
    questionId: String,
    page: PagedListState<Question, *>,
    onLoadMore: () -> Unit,
    onSelect: (Question) -> Unit
) {
    val index = page.items.indexOfFirst { it.questionId == questionId }
    if (index < 0) return

    val needsPage = index == page.items.lastIndex && page.hasNext
    if (needsPage && page.loadMoreError == null && !page.isLoadingMore) {
        LaunchedEffect(page.page) { onLoadMore() }
    }
    RoomQuestionNavigation(
        index = index,
        total = if (page.hasNext) page.total else page.items.size,
        loading = needsPage && page.loadMoreError == null,
        onRetry = if (needsPage && page.loadMoreError != null) onLoadMore else null,
        onSelect = { page.items.getOrNull(it)?.let(onSelect) }
    )
}

@Composable
internal fun RoomQuestionNavigation(
    index: Int,
    total: Int,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null,
    onSelect: (Int) -> Unit
) {
    if (total <= 1) return
    HorizontalDivider(Modifier.padding(top = 8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = { onSelect(index - 1) },
            modifier = Modifier.weight(1f),
            enabled = index > 0
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, Modifier.size(18.dp))
            Text(stringResource(R.string.practice_previous_question))
        }
        Text(
            stringResource(R.string.practice_question_position, index + 1, total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = onRetry ?: { onSelect(index + 1) },
            modifier = Modifier.weight(1f),
            enabled = !loading && index + 1 < total
        ) {
            Text(stringResource(if (onRetry == null) R.string.practice_next_question else R.string.retry))
            if (loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
            }
        }
    }
}
