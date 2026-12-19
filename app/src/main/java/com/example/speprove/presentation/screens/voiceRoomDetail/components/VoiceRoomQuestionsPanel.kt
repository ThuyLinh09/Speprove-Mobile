package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalFocusManager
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
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import kotlinx.coroutines.CancellationException
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppSearchField
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.screens.forecastTopic.components.Part2CategoryItems
import com.example.speprove.presentation.screens.forecastTopic.components.TopicChoiceCard
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomQuestionsUiState
import com.example.speprove.presentation.ui.theme.CardPadding

@Composable
fun VoiceRoomQuestionsPanel(
    state: VoiceRoomQuestionsUiState,
    roomState: VoiceRoomDetailUiState,
    onSearch: (String) -> Unit,
    onSelectPart: (Int) -> Unit,
    onSelectTopic: (ForecastTopic) -> Unit,
    onSelectCategory: (Part2Category) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onPin: (String) -> Unit,
    onUnpin: () -> Unit,
    onRetryRoomSync: () -> Unit,
    onLoadFollowUps: suspend (Question) -> Question = { it },
    modifier: Modifier = Modifier
) {
    val selection = state.selection
    var selectedQuestion by remember { mutableStateOf<Question?>(null) }
    if (selection.forecast == null) {
        when (val request = state.forecastState) {
            UiRequestState.Success -> ListStateMessage(stringResource(R.string.forecast_empty),
                stringResource(R.string.refresh), onRetry)
            is UiRequestState.Error -> ListStateMessage(stringResource(ErrorMessageProvider.get(request.exception)),
                stringResource(R.string.retry), onRetry, isError = true)
            else -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(12.dp))
        }
        return
    }
    val focus = LocalFocusManager.current
    val back = {
        focus.clearFocus()
        onBack()
    }
    BackHandler(enabled = selection.showingQuestions, onBack = back)
    val listState = key(selection) { rememberLazyListState() }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            if (selection.showingQuestions) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.voice_room_question_back_topics))
                    }
                    Text(selection.topic?.topic?.name ?: selection.category?.label.orEmpty(),
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } else {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(R.string.forecast_topics_part1, R.string.forecast_topics_part23).forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selection.part == index + 1,
                            onClick = {
                                focus.clearFocus()
                                onSelectPart(index + 1)
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            icon = {}
                        ) { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
        if (selection.part == 1 || selection.showingQuestions) {
            item {
                AppSearchField(
                    query = if (selection.showingQuestions) state.questions.search else state.topics.search,
                    onQueryChange = onSearch,
                    placeholder = stringResource(if (selection.showingQuestions) R.string.voice_room_question_search
                        else R.string.forecast_topic_search)
                )
            }
        }
        if (roomState.realtimeState is UiRequestState.Error || roomState.roomUpdateState is UiRequestState.Error) {
            item {
                ListStateMessage(stringResource(R.string.voice_room_sync_offline),
                    stringResource(R.string.retry), onRetryRoomSync, isError = true)
            }
        }
        if (roomState.pinErrorRes != null) item {
            Text(stringResource(roomState.pinErrorRes), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
        }
        when {
            selection.showingQuestions -> pickerItems(state.questions, { it.id }, onRetry, onLoadMore,
                R.string.voice_room_question_empty) { question ->
                val pinnedId = roomState.room?.pinnedQuestion?.questionId
                val pinned = question.questionId == pinnedId ||
                    question.childPart3.orEmpty().any { it.questionId == pinnedId }
                Surface(onClick = { focus.clearFocus(); selectedQuestion = question },
                    shape = MaterialTheme.shapes.large,
                    color = if (pinned) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceBright) {
                    Row(Modifier.fillMaxWidth().padding(CardPadding), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(question.content, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                            maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (pinned) Icon(Icons.Default.PushPin, stringResource(R.string.voice_room_question_pinned),
                            tint = MaterialTheme.colorScheme.primary)
                        else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            selection.part == 1 -> pickerItems(state.topics, { it.id }, onRetry, onLoadMore,
                if (state.topics.search.isBlank()) R.string.forecast_topic_empty else R.string.forecast_topic_search_empty) { topic ->
                TopicChoiceCard(topic.topic.name, onClick = { focus.clearFocus(); onSelectTopic(topic) },
                    modifier = Modifier.fillMaxWidth(), horizontalPadding = 12.dp)
            }
            else -> item {
                Part2CategoryItems { value -> onSelectCategory(Part2Category.entries.first { it.value == value }) }
            }
        }
    }
    selectedQuestion?.let { question ->
        var request by remember(question.id) { mutableStateOf<UiRequestState>(UiRequestState.Idle) }
        if (question.part == 2 && question.childPart3 == null && request == UiRequestState.Idle) {
            LaunchedEffect(question.id) {
                try {
                    selectedQuestion = onLoadFollowUps(question)
                    request = UiRequestState.Success
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    request = UiRequestState.Error(error as? AppException ?: AppException.Unknow)
                }
            }
        }
        AlertDialog(onDismissRequest = { selectedQuestion = null },
            modifier = VoiceRoomDialogModifier,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            title = { Text(stringResource(R.string.voice_room_question_detail)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!roomState.canPinQuestions) Text(stringResource(R.string.voice_room_question_host_only),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    QuestionPinChoice(question, roomState, onPin, onUnpin)
                    if (question.part == 2 && question.childPart3 == null) {
                        val error = request as? UiRequestState.Error
                        if (error != null) {
                            ListStateMessage(stringResource(ErrorMessageProvider.get(error.exception)),
                                stringResource(R.string.retry), { request = UiRequestState.Idle }, isError = true)
                        } else if (request == UiRequestState.Idle) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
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
    Text(stringResource(R.string.practice_question_part, question.part), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Text(question.content, style = MaterialTheme.typography.bodyLarge)
    question.bulletPoints.orEmpty().forEach { Text("• $it") }
    if (!state.canPinQuestions) return
    TextButton(onClick = { if (pinned) onUnpin() else onPin(question.questionId) },
        enabled = state.pinState != UiRequestState.Loading && question.questionId.isNotBlank()) {
        Text(stringResource(when {
            state.pinState == UiRequestState.Loading -> R.string.voice_room_question_updating
            pinned -> R.string.voice_room_question_unpin
            else -> R.string.voice_room_question_pin
        }))
    }
}

private fun <T, F> LazyListScope.pickerItems(
    page: PagedListState<T, F>, key: (T) -> Any, onRetry: () -> Unit, onLoadMore: () -> Unit,
    emptyMessage: Int, content: @Composable (T) -> Unit
) {
    when {
        page.isLoading || !page.hasLoaded && page.error == null -> item {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        page.error != null -> item {
            ListStateMessage(stringResource(ErrorMessageProvider.get(page.error)),
                stringResource(R.string.retry), onRetry, isError = true)
        }
        page.items.isEmpty() -> item { ListStateMessage(stringResource(emptyMessage), stringResource(R.string.refresh), onRetry) }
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
