package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.LoadMoreFooter
import com.example.speprove.presentation.common.components.audio.AudioPlayButton
import com.example.speprove.presentation.screens.practice.AudioState
import com.example.speprove.presentation.screens.practice.PracticeUiState
import com.example.speprove.presentation.screens.practice.questionList.QUESTION_PREFETCH_DISTANCE
import com.example.speprove.presentation.screens.practice.questionList.QuestionListPopup
import com.example.speprove.presentation.screens.practice.recording.RecordedAudioDialog
import com.example.speprove.presentation.screens.practice.suggestion.SuggestionDialog

@Composable
fun PracticeBody(
    state: PracticeUiState,
    audioPlayerState: AudioPlayerState,
    onAudioClick: () -> Unit,
    onQuestionSelected: (Question) -> Unit,
    onToggleQuestionVisibility: () -> Unit,
    onSwitchPart: (Int) -> Unit,
    onSwitchPart3Index: (Int) -> Unit,

    onRecordClick: () -> Unit,
    onMyAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    checkRecording: () -> Boolean,
    canChangeQuestion: () -> Boolean,
    onDeleteRecording: () -> Unit,
    onSubmitAudioClick: () -> Unit,

    onSuggestionClick: () -> Unit,
    onPlaySuggestionAudioClick: (VocabularySuggestion) -> Unit,
    onGetNextSuggestionAudio: (Int) -> Unit,

    onSubmissionHandled: () -> Unit = {},
    recordingEnabled: Boolean = true,
    onRecordingErrorAction: () -> Unit = onRecordClick,
    recordingErrorActionLabel: Int = R.string.retry,
    onHistoryClick: (String) -> Unit,
    onLoadMoreQuestions: () -> Unit
){
    val selectedQuestion = state.selectedQuestion ?: return
    val inPart3 = state.part == 3
    val activeQuestions = if (inPart3) selectedQuestion.childPart3.orEmpty() else state.questions
    val currentQuestion = if (inPart3) {
        activeQuestions.getOrNull(state.selectedPart3Index) ?: return
    } else selectedQuestion
    val questionIndex = activeQuestions.indexOfFirst { it.id == currentQuestion.id }
    val pagination = state.questionPagination.takeUnless { inPart3 }
    val loadMoreState = if (inPart3) UiRequestState.Idle else state.loadMoreQuestionsState
    val totalQuestions = maxOf(activeQuestions.size, pagination?.total ?: 0)
    val isRecording = state.audioState == AudioState.RECORDING
    val scrollState = rememberScrollState()

    fun selectFromActiveQuestions(index: Int) {
        val question = activeQuestions.getOrNull(index) ?: return
        if (inPart3) onSwitchPart3Index(index) else onQuestionSelected(question)
    }

    LaunchedEffect(currentQuestion.id) { scrollState.scrollTo(0) }
    LaunchedEffect(pagination, loadMoreState, questionIndex, activeQuestions.size) {
        if (pagination?.hasNext == true && loadMoreState == UiRequestState.Idle &&
            questionIndex >= 0 && activeQuestions.lastIndex - questionIndex <= QUESTION_PREFETCH_DISTANCE
        ) {
            onLoadMoreQuestions()
        }
    }

    var showQuestionList by remember {
        mutableStateOf(false)
    }
    var showSuggestionDialog by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(currentQuestion.id) {
        showSuggestionDialog = false
    }
    LaunchedEffect(state.vocabularySuggestionState) {
        if (state.vocabularySuggestionState is UiRequestState.Success) {
            showSuggestionDialog = true
        }
    }

    LaunchedEffect(state.submitAudioState, state.submittedQuestionId) {
        if (state.submitAudioState is UiRequestState.Success) {
            val questionId = state.submittedQuestionId ?: return@LaunchedEffect
            showSuggestionDialog = false
            onSubmissionHandled()
            onHistoryClick(questionId)
        }
    }
    val submitError = state.submitAudioState as? UiRequestState.Error
    val submitErrorMessage = when {
        submitError == null || submitError.exception == AppException.InsufficientBalance -> null
        state.submitValidationError != null -> stringResource(state.submitValidationError)
        else -> stringResource(ErrorMessageProvider.get(submitError.exception))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.practice_question_part, currentQuestion.part),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.practice_question_position, questionIndex + 1, totalQuestions),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ){
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        if (state.questionAudioState == UiRequestState.Loading ||
                            (state.audioState == AudioState.PLAYING_QUESTION && audioPlayerState.isLoading)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            AudioPlayButton(
                                isPlaying = (state.audioState == AudioState.PLAYING_QUESTION && audioPlayerState.isPlaying),
                                onClick = {
                                    if (checkRecording()) {
                                        onAudioClick()
                                    }
                                }
                            )
                        }

                        IconButton(
                            onClick = onToggleQuestionVisibility
                        ) {
                            Icon(
                                imageVector = if (state.isQuestionVisible) {
                                    Icons.Outlined.Visibility
                                } else {
                                    Icons.Outlined.VisibilityOff
                                },
                                contentDescription = if (state.isQuestionVisible) {
                                    "Hide question"
                                } else {
                                    "Show question"
                                },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }


                    val questionAudioError = state.questionAudioState as? UiRequestState.Error
                    val questionPlaybackFailed = state.audioState == AudioState.PLAYING_QUESTION && audioPlayerState.error
                    if (questionAudioError != null || questionPlaybackFailed) {
                        PracticeRequestError(
                            message = if (questionAudioError != null) {
                                stringResource(ErrorMessageProvider.get(questionAudioError.exception))
                            } else {
                                stringResource(R.string.practice_audio_playback_error)
                            },
                            onRetry = {
                                if (checkRecording()) onAudioClick()
                            }
                        )
                    }

                    QuestionContent(
                        content = currentQuestion.content,
                        bulletPoints = currentQuestion.bulletPoints.takeIf { currentQuestion.part == 2 },
                        isVisible = state.isQuestionVisible
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { selectFromActiveQuestions(questionIndex - 1) },
                    enabled = questionIndex > 0 && !isRecording,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.practice_previous_question)) }
                OutlinedButton(
                    onClick = { selectFromActiveQuestions(questionIndex + 1) },
                    enabled = questionIndex in 0 until activeQuestions.lastIndex && !isRecording,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.practice_next_question)) }
            }

            if (pagination?.hasNext == true && questionIndex == activeQuestions.lastIndex) {
                val loadMoreError = (loadMoreState as? UiRequestState.Error)?.let {
                    stringResource(ErrorMessageProvider.get(it.exception))
                }
                LoadMoreFooter(
                    hasNext = false,
                    onLoadMore = onLoadMoreQuestions,
                    isLoading = loadMoreState == UiRequestState.Loading,
                    errorMessage = loadMoreError
                )
            }

            if (inPart3 || (currentQuestion.part == 2 && !selectedQuestion.childPart3.isNullOrEmpty())) {
                FilledTonalButton(
                    onClick = { onSwitchPart(if (inPart3) 2 else 3) },
                    enabled = !isRecording
                ) {
                    Text(stringResource(if (inPart3) R.string.practice_part2_action else R.string.practice_part3_action))
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecordingAudioButton(isRecording, enabled = recordingEnabled, onClick = onRecordClick)
                Text(
                    text = stringResource(if (isRecording) R.string.practice_stop_recording else R.string.practice_start_recording),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            state.recordingError?.let { messageRes ->
                Text(stringResource(messageRes), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRecordingErrorAction, enabled = recordingEnabled) {
                    Text(stringResource(recordingErrorActionLabel))
                }
            }
            if (state.recordedAudio == null && submitErrorMessage != null) {
                Text(submitErrorMessage, color = MaterialTheme.colorScheme.error)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = { if (canChangeQuestion()) showQuestionList = true },
                    enabled = !isRecording
                ) { Text(stringResource(R.string.practice_question_list)) }
                TextButton(
                    onClick = {
                        if (state.vocabularySuggestionState == UiRequestState.Success) {
                            showSuggestionDialog = true
                        } else {
                            onSuggestionClick()
                        }
                    },
                    enabled = !isRecording && state.vocabularySuggestionState != UiRequestState.Loading
                ) { Text(stringResource(R.string.practice_question_hints)) }
                TextButton(
                    onClick = { if (canChangeQuestion()) onHistoryClick(currentQuestion.id) },
                    enabled = !isRecording
                ) { Text(stringResource(R.string.practice_question_history)) }
            }
            when (val suggestionState = state.vocabularySuggestionState) {
                UiRequestState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
                is UiRequestState.Error -> PracticeRequestError(
                    message = stringResource(ErrorMessageProvider.get(suggestionState.exception)),
                    onRetry = onSuggestionClick
                )
                else -> Unit
            }
        }
        if(state.recordedAudio != null){
            val recordedPlayer = audioPlayerState.takeIf { it.url == state.recordedAudio.absolutePath }
                ?: AudioPlayerState()
            val playbackErrorRes = state.recordedPlaybackError
                ?: R.string.practice_recording_playback_error.takeIf { recordedPlayer.error }
            RecordedAudioDialog(
                currentPosition = recordedPlayer.currentPosition,
                duration = recordedPlayer.duration,
                isPlaying = recordedPlayer.isPlaying,
                isLoading = recordedPlayer.isLoading,
                onPlayPause = onMyAudioClick,
                onSeekTo = onSeekTo,
                onDelete = onDeleteRecording,
                onSubmit = onSubmitAudioClick,
                isSubmitting = state.submitAudioState == UiRequestState.Loading,
                errorMessage = submitErrorMessage,
                canSubmit = state.submitValidationError == null && playbackErrorRes != R.string.practice_recording_unavailable,
                playbackErrorMessage = playbackErrorRes?.let { stringResource(it) },
                canRetryPlayback = playbackErrorRes != R.string.practice_recording_unavailable
            )
        }

        if (showQuestionList) {
            QuestionListPopup(
                questions = activeQuestions,
                selectedQuestionId = currentQuestion.id,
                onQuestionSelected = { question ->
                    selectFromActiveQuestions(activeQuestions.indexOfFirst { it.id == question.id })
                    showQuestionList = false
                },
                onDismiss = {
                    showQuestionList = false
                },
                pagination = pagination,
                loadMoreState = loadMoreState,
                onLoadMore = onLoadMoreQuestions
            )
        }


        if (showSuggestionDialog) {
            SuggestionDialog(
                suggestions = state.vocabularySuggestions,
                onDismiss = {
                    showSuggestionDialog = false
                },
                onPlayAudio = { suggestion ->
                    onPlaySuggestionAudioClick(suggestion)
                },
                onGetNextAudio = onGetNextSuggestionAudio,
                audioStates = state.suggestionAudioStates,
                audioPlayerState = audioPlayerState
            )
        }
    }
}

@Composable
private fun PracticeRequestError(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}
