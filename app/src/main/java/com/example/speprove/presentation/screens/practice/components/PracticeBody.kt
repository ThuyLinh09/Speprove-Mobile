package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.audio.AudioPlayButton
import com.example.speprove.presentation.screens.practice.AudioState
import com.example.speprove.presentation.screens.practice.PracticeUiState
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
    onDeleteRecording: () -> Unit,
    onSubmitAudioClick: () -> Unit,

    onSuggestionClick: () -> Unit,
    onPlaySuggestionAudioClick: (VocabularySuggestion) -> Unit,
    onGetNextSuggestionAudio: (Int) -> Unit,

    onSubmissionHandled: () -> Unit = {},
    recordingEnabled: Boolean = true,
    onRecordingErrorAction: () -> Unit = onRecordClick,
    recordingErrorActionLabel: Int = R.string.retry,
    onHistoryClick: (String) -> Unit
){
    var showQuestionList by remember {
        mutableStateOf(false)
    }
    var showSuggestionDialog by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(state.selectedQuestion?.id, state.part, state.selectedPart3Index) {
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable {
                            if (checkRecording()) {
                                showQuestionList = !showQuestionList
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatListBulleted,
                        contentDescription = "Question list",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(
                        12.dp,
                        Alignment.End
                    ),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (state.vocabularySuggestionState == UiRequestState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_hint),
                            contentDescription = "Hint",
                            modifier = Modifier.size(30.dp)
                                .clickable {
                                    if (state.vocabularySuggestionState == UiRequestState.Success) {
                                        showSuggestionDialog = true
                                    } else {
                                        onSuggestionClick()
                                    }
                                }
                        )
                    }

                    Icon(
                        modifier = Modifier.size(30.dp)
                            .clickable{
                                val question = state.selectedQuestion
                                if(state.part != 3 && question != null){
                                    onHistoryClick(question.id)
                                }
                                if(state.part == 3){
                                    question?.childPart3?.getOrNull(state.selectedPart3Index)?.let {
                                        onHistoryClick(it.id)
                                    }
                                }
                            },
                        imageVector = Icons.Filled.History,
                        contentDescription = "History",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val suggestionError = state.vocabularySuggestionState as? UiRequestState.Error
            if (suggestionError != null) {
                PracticeRequestError(
                    message = stringResource(ErrorMessageProvider.get(suggestionError.exception)),
                    onRetry = onSuggestionClick
                )
            }

            if(state.part == 1){
                Spacer(Modifier.height(60.dp))
            }else{
                Spacer(Modifier.height(20.dp))
                Part23TabSelector(
                    selectedPart = state.part?:2,
                    onPartSelected = { onSwitchPart(it) }
                )
                Spacer(Modifier.height(20.dp))
            }

            if(state.part == 3 && !state.selectedQuestion?.childPart3.isNullOrEmpty()){

                Part3QuestionSelector(
                    questionCount = state.selectedQuestion.childPart3.size,
                    selectedIndex = state.selectedPart3Index,
                    onQuestionSelected = { index ->
                        onSwitchPart3Index(index)
                    }
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth(),
                border = BorderStroke(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ),
                colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primaryContainer.copy(0.01f))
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

                    when (state.part) {
                        1-> {
                            state.selectedQuestion?.let {
                                QuestionContent(
                                    content = it.content,
                                    isVisible = state.isQuestionVisible
                                )
                            }
                        }
                        2 -> {
                            state.selectedQuestion?.let {
                                QuestionContent(
                                    content = it.content,
                                    bulletPoints = it.bulletPoints,
                                    isVisible = state.isQuestionVisible
                                )
                            }
                        }

                        3 -> {
                            state.selectedQuestion?.childPart3?.getOrNull(state.selectedPart3Index)?.let { question ->
                                QuestionContent(
                                    content = question.content,
                                    isVisible = state.isQuestionVisible
                                )
                            }
                        }
                    }

                }
            }
            Spacer(Modifier.height(20.dp))

            RecordingAudioButton(
                state.audioState == AudioState.RECORDING,
                enabled = recordingEnabled,
                onClick = onRecordClick
            )
            state.recordingError?.let { messageRes ->
                Text(stringResource(messageRes), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRecordingErrorAction, enabled = recordingEnabled) {
                    Text(stringResource(recordingErrorActionLabel))
                }
            }
            if (state.recordedAudio == null && submitErrorMessage != null) {
                Text(submitErrorMessage, color = MaterialTheme.colorScheme.error)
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
                questions = state.questions,
                onQuestionSelected = { question ->
                    onQuestionSelected(question)
                    showQuestionList = false
                },
                onDismiss = {
                    showQuestionList = false
                }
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

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun PracticeBodyPreview(){
//    val fakeQuestionsPart1 = listOf(
//        Question(
//            id = "question-1",
//            questionId = "question-1",
//            content = "Where is your hometown?",
//            part = 1,
//            order = 1,
//            prev = 1,
//            next = 3
//        ),
//        Question(
//            id = "question-2",
//            questionId = "question-2",
//            content = "Do you like your hometown?",
//            part = 1,
//            order = 1,
//            prev = 1,
//            next = 3
//        ),
//        Question(
//            id = "question-3",
//            questionId = "question-3",
//            content = "What do you like most about your hometown?",
//            part = 1,
//            order = 1,
//            prev = 1,
//            next = 3
//        ),
//        Question(
//            id = "question-4",
//            questionId = "question-4",
//            content = "Would you like to live in your hometown in the future?",
//            part = 1,
//            order = 1,
//            prev = 1,
//            next = 3
//        ),
//        Question(
//            id = "question-5",
//            questionId = "question-5",
//            content = "How has your hometown changed in recent years?",
//            part = 1,
//            order = 1,
//            prev = 1,
//            next = 3
//        )
//    )
//    SpeproveTheme() {
//        PracticeBody(
//            state = PracticeUiState(
//                questions = fakeQuestionsPart1,
//                selectedQuestion = fakeQuestionsPart1[1],
//
//            ),
//            onAudioClick = {},
//            onQuestionSelected = {},
//            onToggleQuestionVisibility = {},
//            onRecordClick = {},
//            onMyAudioClick = {},
//            onSeekTo = {},
//            checkRecording = {true},
//            onDeleteRecording = {},
//            onSubmitAudioClick = {},
//            onSuggestionClick = {},
//            onPlaySuggestionAudioClick = {},
//            onGetNextSuggestionAudio = {},
//            onHistoryClick = {}
//        )
//    }
}
