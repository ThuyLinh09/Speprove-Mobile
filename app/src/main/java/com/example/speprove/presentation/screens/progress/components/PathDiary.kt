package com.example.speprove.presentation.screens.progress.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.Criterion
import com.example.speprove.domain.models.learningPath.PathHistoryWeek
import com.example.speprove.domain.models.learningPath.PathSession
import com.example.speprove.domain.models.learningPath.PathSessionState
import com.example.speprove.domain.models.learningPath.PathTask
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.utils.toShortDate
import com.example.speprove.presentation.common.utils.weekdayName
import com.example.speprove.presentation.screens.learningPath.components.PathCard
import com.example.speprove.presentation.screens.learningPath.components.TaskRow
import com.example.speprove.presentation.screens.learningPath.components.inSentenceRes
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
internal fun PathDiary(
    state: PagedListState<PathHistoryWeek, Unit>,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenTask: (PathTask) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.items, key = { it.id }) { week ->
            WeekSection(week, isFirst = week.id == state.items.first().id, onOpenTask)
        }
        item {
            when {
                state.error != null || state.loadMoreError != null -> ListStateMessage(
                    stringResource(R.string.diary_load_failed),
                    stringResource(R.string.retry),
                    if (state.error != null) onRetry else onLoadMore,
                    isError = true
                )
                state.isLoading || state.hasNext -> {
                    ListStateMessage("…")
                    LaunchedEffect(state.items.size) { onLoadMore() }
                }
                state.hasLoaded && state.items.isEmpty() -> ListStateMessage(stringResource(R.string.diary_empty))
            }
        }
    }
}

@Composable
private fun WeekSection(week: PathHistoryWeek, isFirst: Boolean, onOpenTask: (PathTask) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(isFirst) }
    val done = week.sessions.count { it.state == PathSessionState.DONE }
    PathCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(
                        R.string.diary_week_dates,
                        week.number?.let { stringResource(R.string.progress_week, it) }
                            ?: stringResource(R.string.diary_starter_week),
                        week.startDate.toShortDate(),
                        week.endDate.toShortDate()
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    week.focus?.let {
                        stringResource(R.string.diary_week_focus, done, week.sessions.size, stringResource(it.inSentenceRes()))
                    } ?: stringResource(R.string.diary_week_count, done, week.sessions.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                stringResource(if (expanded) R.string.path_tasks_hide else R.string.path_tasks_show)
            )
        }
        if (expanded) week.sessions.forEach { DiarySession(it, week.focus, onOpenTask) }
    }
}

@Composable
private fun DiarySession(session: PathSession, focus: Criterion?, onOpenTask: (PathTask) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.extendedColors
    val state = session.state ?: PathSessionState.OPEN
    val (label, background, foreground) = when (state) {
        PathSessionState.DONE -> Triple(R.string.diary_done, colors.primaryContainer, colors.onPrimaryContainer)
        PathSessionState.STARTED -> Triple(R.string.diary_started, palette.path.notice, palette.path.onNotice)
        PathSessionState.MISSED -> Triple(R.string.diary_missed, colors.surfaceContainer, colors.onSurface)
        PathSessionState.OPEN -> Triple(R.string.diary_open, colors.surfaceContainer, colors.onSurface)
    }
    HorizontalDivider(color = colors.surfaceContainerHighest)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(session.date.weekdayName(LocalResources.current), style = MaterialTheme.typography.labelMedium)
            Text(
                when (state) {
                    PathSessionState.MISSED -> stringResource(R.string.diary_missed_note)
                    PathSessionState.OPEN ->
                        stringResource(R.string.diary_open_note, session.tasks.size, session.minutes)
                    else ->
                        stringResource(R.string.diary_done_note, session.tasks.count { it.done }, session.tasks.size)
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        Surface(shape = MaterialTheme.shapes.small, color = background, contentColor = foreground) {
            Text(
                stringResource(label),
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
    if (state == PathSessionState.DONE || state == PathSessionState.STARTED) {
        session.tasks.forEachIndexed { index, task ->
            TaskRow(task, index + 1, session, focus) {
                if (task.result != null && (task.mockTestId != null || task.question != null)) {
                    TextButton({ onOpenTask(task) }) { Text(stringResource(R.string.diary_view_answer)) }
                }
            }
        }
    }
}
