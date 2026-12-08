package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SearchFilterBar
import com.example.speprove.presentation.common.components.FilterOption
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomQuestionsUiState

@Composable
fun VoiceRoomQuestionsPanel(
    state: VoiceRoomQuestionsUiState,
    roomState: VoiceRoomDetailUiState,
    onSearch: (String) -> Unit,
    onSelectForecast: (Forecast) -> Unit,
    onSelectPart: (Int) -> Unit,
    onSelectTopic: (ForecastTopic) -> Unit,
    onSelectCategory: (Part2Category) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onPin: (String) -> Unit,
    onUnpin: () -> Unit,
    onRetryRoomSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selection = state.selection
    var selectedQuestion by remember { mutableStateOf<Question?>(null) }
    BackHandler(enabled = selection.forecast != null) { onBack() }
    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selection.forecast != null) {
                TextButton(onClick = onBack) {
                    Text(stringResource(if (selection.showingQuestions) R.string.voice_room_question_back_topics
                        else R.string.voice_room_question_change_forecast))
                }
                Text(selection.forecast.name, style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (selection.showingQuestions) {
                    Text(selection.topic?.topic?.name ?: selection.category?.label.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selection.part == 1, onClick = { onSelectPart(1) },
                            label = { Text("Part 1") })
                        FilterChip(selected = selection.part == 2, onClick = { onSelectPart(2) },
                            label = { Text("Part 2 & 3") })
                    }
                }
            } else Text(stringResource(R.string.voice_room_question_select_forecast),
                style = MaterialTheme.typography.titleSmall)
            if (selection.forecast == null || selection.part == 1 || selection.showingQuestions) {
                val query = when {
                    selection.showingQuestions -> state.questions.search
                    selection.forecast == null -> state.forecasts.search
                    else -> state.topics.search
                }
                SearchFilterBar(query = query, onQueryChange = onSearch,
                    options = emptyList<FilterOption<Unit>>(), selectedFilter = Unit, onFilterChange = {},
                    placeholder = stringResource(when {
                        selection.showingQuestions -> R.string.voice_room_question_search
                        selection.forecast == null -> R.string.forecast_search
                        else -> R.string.forecast_topic_search
                    }))
            }
            if (roomState.realtimeState is UiRequestState.Error || roomState.roomUpdateState is UiRequestState.Error) {
                Text(stringResource(R.string.voice_room_sync_offline), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetryRoomSync) { Text(stringResource(R.string.retry)) }
            }
            if (!roomState.canPinQuestions) Text(stringResource(R.string.voice_room_question_host_only),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (roomState.pinErrorRes != null) Text(stringResource(roomState.pinErrorRes),
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        when {
            selection.showingQuestions -> QuestionPickerList(state.questions, { it.id }, onRetry, onLoadMore,
                stringResource(R.string.voice_room_question_empty), Modifier.weight(1f)) { question ->
                PickerRow("Part ${question.part}", question.content,
                    pinned = roomState.room?.pinnedQuestion?.questionId == question.questionId,
                    onClick = { selectedQuestion = question })
            }
            selection.forecast == null -> QuestionPickerList(state.forecasts, { it.id }, onRetry, onLoadMore,
                stringResource(R.string.forecast_empty), Modifier.weight(1f)) { forecast ->
                PickerRow(forecast.name, onClick = { onSelectForecast(forecast) })
            }
            selection.part == 1 -> QuestionPickerList(state.topics, { it.id }, onRetry, onLoadMore,
                stringResource(R.string.forecast_topic_empty), Modifier.weight(1f)) { topic ->
                PickerRow(topic.topic.name, onClick = { onSelectTopic(topic) })
            }
            else -> LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Part2Category.entries) { category ->
                    PickerRow(category.label, onClick = { onSelectCategory(category) })
                }
            }
        }
    }
    selectedQuestion?.let { question ->
        AlertDialog(onDismissRequest = { selectedQuestion = null },
            title = { Text(stringResource(R.string.voice_room_question_detail)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuestionPinChoice(question, roomState, onPin, onUnpin)
                    question.childPart3.orEmpty().forEach { followUp ->
                        HorizontalDivider()
                        QuestionPinChoice(followUp, roomState, onPin, onUnpin)
                    }
                    roomState.pinErrorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = { selectedQuestion = null }) { Text(stringResource(R.string.close)) } })
    }
}

@Composable
private fun QuestionPinChoice(question: Question, state: VoiceRoomDetailUiState,
    onPin: (String) -> Unit, onUnpin: () -> Unit) {
    val pinned = state.room?.pinnedQuestion?.questionId == question.questionId
    Text("Part ${question.part}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Text(question.content, style = MaterialTheme.typography.bodyLarge)
    question.bulletPoints.orEmpty().forEach { Text("• $it") }
    TextButton(onClick = { if (pinned) onUnpin() else onPin(question.questionId) },
        enabled = state.canPinQuestions && state.pinState != UiRequestState.Loading && question.questionId.isNotBlank()) {
        Text(stringResource(when {
            state.pinState == UiRequestState.Loading -> R.string.voice_room_question_updating
            pinned -> R.string.voice_room_question_unpin
            else -> R.string.voice_room_question_pin
        }))
    }
}

@Composable
private fun PickerRow(title: String, subtitle: String? = null, pinned: Boolean = false, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (pinned) Text(stringResource(R.string.voice_room_question_pinned),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun <T, F> QuestionPickerList(
    page: PagedListState<T, F>, key: (T) -> Any, onRetry: () -> Unit, onLoadMore: () -> Unit,
    emptyMessage: String, modifier: Modifier = Modifier, content: @Composable (T) -> Unit
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            page.isLoading || !page.hasLoaded && page.error == null -> item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            page.error != null -> item {
                ListStateMessage(stringResource(ErrorMessageProvider.get(page.error)),
                    stringResource(R.string.retry), onRetry, isError = true)
            }
            page.items.isEmpty() -> item { ListStateMessage(emptyMessage, stringResource(R.string.refresh), onRetry) }
            else -> {
                items(page.items, key = key) { content(it) }
                item {
                    when {
                        page.isLoadingMore -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        page.loadMoreError != null -> ListStateMessage(
                            stringResource(ErrorMessageProvider.get(page.loadMoreError)),
                            stringResource(R.string.retry), onLoadMore, isError = true)
                        page.hasNext -> TextButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.load_more))
                        }
                    }
                }
            }
        }
    }
}
