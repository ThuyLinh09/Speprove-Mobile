package com.example.speprove.presentation.screens.voiceRoomDetail.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomAudioClip
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState
import com.example.speprove.presentation.ui.theme.DialogShape
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.CancellationException

internal data class RoomStudyQuestion(
    val questionId: String,
    val content: String,
    val part: Int,
    val bulletPoints: List<String>,
    val cueCard: Question? = null,
    val pinnedContext: List<String>? = null
) {
    constructor(question: Question) : this(
        question.questionId, question.content, question.part, question.bulletPoints.orEmpty(),
        cueCard = question.takeIf { it.part == 2 }
    )

    constructor(question: PinnedQuestion) : this(
        question.questionId, question.content, question.part, question.bulletPoints,
        pinnedContext = listOfNotNull(question.topicName, question.category, question.parentContent)
    )
}

@Composable
internal fun VoiceRoomQuestionDialog(
    question: RoomStudyQuestion,
    room: VoiceRoomDetailUiState,
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    onVocabulary: (String?) -> Unit,
    onLoadFollowUps: suspend (Question) -> Question,
    onPin: (String) -> Unit,
    onUnpin: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        VoiceRoomQuestionContent(question, room, study, onAudio, onVocabulary, onLoadFollowUps, onPin, onUnpin, onDismiss)
    }
}

@Composable
private fun VoiceRoomQuestionContent(
    question: RoomStudyQuestion,
    room: VoiceRoomDetailUiState,
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    onVocabulary: (String?) -> Unit,
    onLoadFollowUps: suspend (Question) -> Question,
    onPin: (String) -> Unit,
    onUnpin: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val card = question.cueCard
    var children by remember(question.questionId) { mutableStateOf(card?.childPart3) }
    var failure by remember(question.questionId) { mutableStateOf<AppException?>(null) }
    val error = failure
    if (card != null && children == null && error == null) {
        LaunchedEffect(card.id) {
            try {
                children = onLoadFollowUps(card).childPart3.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = e as? AppException ?: AppException.Unknow
            }
        }
    }
    val sections = remember(question, children) {
        listOf(question) + children.orEmpty().map { RoomStudyQuestion(it) }
    }
    LaunchedEffect(study.vocabularyQuestionId, study.vocabularyRequest) {
        val index = sections.indexOfFirst { it.questionId == study.vocabularyQuestionId }
        if (index >= 0) listState.scrollToItem(index)
    }
    Surface(modifier = VoiceRoomDialogModifier, shape = DialogShape, color = colors.surfaceBright, contentColor = colors.onSurface) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (question.pinnedContext == null) R.string.voice_room_question_detail
                        else R.string.voice_room_question_pinned),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.voice_room_question_close))
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sections.forEachIndexed { index, section ->
                    item(key = "question:${section.questionId}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (index > 0) HorizontalDivider()
                            section.pinnedContext.orEmpty().forEach {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            if (index == 0 && !room.canPinQuestions && section.pinnedContext == null) {
                                Text(stringResource(R.string.voice_room_question_host_only),
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            RoomQuestionSection(section, room, study, onAudio, onVocabulary, onPin, onUnpin)
                        }
                    }
                    if (study.vocabularyQuestionId == section.questionId) {
                        roomVocabularyItems(section.questionId, study, { onVocabulary(section.questionId) }, onAudio)
                    }
                }
                if (card != null && children == null) item {
                    if (error == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else ListStateMessage(
                        stringResource(ErrorMessageProvider.get(error)),
                        stringResource(R.string.retry), { failure = null }, isError = true
                    )
                }
            }
            room.pinErrorRes?.let { Text(stringResource(it), color = colors.error) }
        }
    }
}

@Composable
private fun RoomQuestionSection(
    question: RoomStudyQuestion,
    room: VoiceRoomDetailUiState,
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    onVocabulary: (String?) -> Unit,
    onPin: (String) -> Unit,
    onUnpin: () -> Unit
) {
    val clip = RoomAudioClip(question.questionId)
    val pinned = room.room?.pinnedQuestion?.questionId == question.questionId
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.practice_question_part, question.part),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        if (room.canPinQuestions) {
            TextButton(
                onClick = { if (pinned) onUnpin() else onPin(question.questionId) },
                enabled = room.pinState != UiRequestState.Loading && question.questionId.isNotBlank()
            ) {
                Text(stringResource(when {
                    room.pinState == UiRequestState.Loading -> R.string.voice_room_question_updating
                    pinned -> R.string.voice_room_question_unpin
                    else -> R.string.voice_room_question_pin
                }))
            }
        }
        RoomStudyAudioButton(clip, study, onAudio)
    }
    Text(question.content, style = MaterialTheme.typography.bodyLarge)
    question.bulletPoints.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
    RoomStudyAudioError(clip, study)
    val expanded = study.vocabularyQuestionId == question.questionId
    RoomVocabularyToggle(expanded) { onVocabulary(if (expanded) null else question.questionId) }
}

@Preview(name = "Room vocabulary - Light", widthDp = 393, heightDp = 780)
@Preview(name = "Room vocabulary - Dark", widthDp = 393, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RoomVocabularyPreview() {
    val question = RoomStudyQuestion("q", "What do you like about your hometown?", 1, emptyList())
    val word = VocabularySuggestion("w", "q", "close-knit", VocabularySuggestionKind.ADJECTIVE,
        "Gắn bó, thân thiết", "We live in a close-knit community.", VocabularySuggestionLevel.INTERMEDIATE,
        ipaUs = "/ˌkloʊsˈnɪt/", ipaUk = "/ˌkləʊsˈnɪt/", cefr = "B2")
    var expanded by remember { mutableStateOf<String?>("q") }
    SpeproveTheme {
        VoiceRoomQuestionContent(
            question, VoiceRoomDetailUiState(),
            RoomStudyState(expanded, listOf(word), UiRequestState.Success, "en-GB"),
            onAudio = {}, onVocabulary = { expanded = it }, onLoadFollowUps = { it },
            onPin = {}, onUnpin = {}, onDismiss = {}
        )
    }
}
