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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.common.components.TILES_PER_ROW
import com.example.speprove.presentation.common.components.TileRow
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.screens.forecastTopic.components.TopicTile
import com.example.speprove.presentation.screens.forecastTopic.components.icon
import com.example.speprove.presentation.screens.forecastTopic.components.rememberTopicIcon
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomAudioClip
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Part2Category
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppSearchField
import com.example.speprove.presentation.common.components.ListStateMessage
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
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    onOpenQuestion: (Question) -> Unit,
    onOpenPinnedQuestion: () -> Unit,
    onRetryRoomSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selection = state.selection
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
        roomState.room?.pinnedQuestion?.let { pinned ->
            item(key = "pinned-question") {
                PinnedQuestionCard(pinned, study, onAudio, onOpenPinnedQuestion)
            }
        }
        if (selection.forecast == null) {
            item {
                when (val request = state.forecastState) {
                    UiRequestState.Success -> ListStateMessage(stringResource(R.string.forecast_empty),
                        stringResource(R.string.refresh), onRetry)
                    is UiRequestState.Error -> ListStateMessage(stringResource(ErrorMessageProvider.get(request.exception)),
                        stringResource(R.string.retry), onRetry, isError = true)
                    else -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(12.dp))
                }
            }
            return@LazyColumn
        }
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
                PillTabs(
                    labels = listOf(stringResource(R.string.forecast_topics_part1), stringResource(R.string.forecast_topics_part23)),
                    selected = selection.part - 1,
                    onSelect = { index ->
                        focus.clearFocus()
                        onSelectPart(index + 1)
                    }
                )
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
                if (question.questionId == pinnedId) return@pickerItems
                val pinned = question.childPart3.orEmpty().any { it.questionId == pinnedId }
                val clip = RoomAudioClip(question.questionId)
                Surface(onClick = { focus.clearFocus(); onOpenQuestion(question) },
                    shape = MaterialTheme.shapes.large,
                    color = if (pinned) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceBright,
                    border = cardBorder()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = CardPadding, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(question.content, style = MaterialTheme.typography.bodyLarge,
                                maxLines = 3, overflow = TextOverflow.Ellipsis)
                            RoomStudyAudioError(clip, study)
                        }
                        RoomStudyAudioButton(clip, study, onAudio)
                        if (pinned) Icon(Icons.Default.PushPin, stringResource(R.string.voice_room_question_pinned),
                            tint = MaterialTheme.colorScheme.primary)
                        else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            selection.part == 1 -> pickerItems(state.topics, { it.id }, onRetry, onLoadMore,
                if (state.topics.search.isBlank()) R.string.forecast_topic_empty else R.string.forecast_topic_search_empty) { topic ->
                TopicTile(topic.topic.name, rememberTopicIcon(topic.topic.name),
                    { focus.clearFocus(); onSelectTopic(topic) }, Modifier.fillMaxWidth())
            }
            else -> items(Part2Category.entries.chunked(TILES_PER_ROW), key = { it.first().value }) { row ->
                TileRow(row) { category, tile ->
                    TopicTile(category.label, category.icon, { onSelectCategory(category) }, tile)
                }
            }
        }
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
