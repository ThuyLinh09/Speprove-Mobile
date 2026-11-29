package com.example.speprove.presentation.screens.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.screens.practice.components.PracticeBody

@Composable
fun PracticeScreen(
    onBackClick: () -> Unit,
    onPaymentClick: () -> Unit = {},
    onHistoryClick: (String) -> Unit,
    practiceVM: PracticeVM = hiltViewModel(),
    forecastId: String,
    part1TopicId: String? = null,
    part2Category: String? = null,
    part: String? = "1"
) {
    val uiState by practiceVM.uiState.collectAsStateWithLifecycle()
    val audioPlayerState by practiceVM.audioPlayerState.collectAsStateWithLifecycle()
    var showInsufficientBalance by remember { mutableStateOf(false) }
    DisposableEffect(practiceVM) {
        onDispose {
            practiceVM.cancelSubmission()
            practiceVM.cancelQuestionLoading()
        }
    }


    LaunchedEffect(practiceVM, forecastId, part1TopicId, part2Category, part) {
        practiceVM.loadQuestions(
            forecastId = forecastId,
            part = part?.toIntOrNull(),
            forecastTopicId = part1TopicId,
            category = part2Category
        )
    }
    LaunchedEffect(uiState.submitAudioState) {
        showInsufficientBalance =
            (uiState.submitAudioState as? UiRequestState.Error)?.exception == AppException.InsufficientBalance
    }
    val snackbarHostState = remember {
        SnackbarHostState()
    }
    LaunchedEffect(Unit) {
        practiceVM.uiEvent.collect { event ->

            when (event) {

                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message
                    )
                }
            }
        }
    }



    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            ToolBarComponent(
                showBackButton = true,
                title = if (part == "1") {
                    "Luyện tập · Part 1"
                } else {
                    "Luyện tập"
                },
                onBackPress = onBackClick,
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState
            )
        }

    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            when (val request = uiState.practiceState) {
                UiRequestState.Idle, UiRequestState.Loading -> QuestionListStatus(
                    message = stringResource(R.string.practice_questions_loading)
                )
                is UiRequestState.Error -> QuestionListStatus(
                    message = stringResource(ErrorMessageProvider.get(request.exception)),
                    onRetry = practiceVM::retryQuestionList,
                    isError = true
                )
                UiRequestState.Success -> {
                    if (uiState.questions.isEmpty()) {
                        QuestionListStatus(
                            message = stringResource(R.string.practice_questions_empty),
                            onRetry = practiceVM::retryQuestionList
                        )
                    } else PracticeBody(
                        state = uiState,
                        audioPlayerState = audioPlayerState,
                        onQuestionSelected = practiceVM::selectQuestion,
                        onAudioClick = practiceVM::playQuestion,
                        onToggleQuestionVisibility = practiceVM::toggleQuestionVisibility,
                        onRecordClick = practiceVM::toggleRecording,
                        onMyAudioClick = practiceVM::toggleRecordedAudio,
                        onSeekTo = practiceVM::seekRecordedAudio,
                        checkRecording = practiceVM::checkRecording,
                        onDeleteRecording = practiceVM::deleteRecording,
                        onSubmitAudioClick = practiceVM::submitAudio,
                        onSubmissionHandled = practiceVM::onSubmissionHandled,
                        onSuggestionClick = practiceVM::getListSuggestion,
                        onPlaySuggestionAudioClick = practiceVM::playSuggestionAudio,
                        onGetNextSuggestionAudio = practiceVM::getSuggestionAudio,
                        onHistoryClick = onHistoryClick,
                        onSwitchPart = practiceVM::switchPart,
                        onSwitchPart3Index = practiceVM::switchPart3Index
                    )
                }
            }

        }
    }
    if (showInsufficientBalance) {
        InsufficientBalanceDialog(
            onDismiss = {
                showInsufficientBalance = false
                practiceVM.dismissSubmitError()
            },
            onPayment = {
                showInsufficientBalance = false
                practiceVM.dismissSubmitError()
                onPaymentClick()
            }
        )
    }
}

@Composable
private fun QuestionListStatus(message: String, onRetry: (() -> Unit)? = null, isError: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        if (onRetry == null) CircularProgressIndicator()
        Text(
            text = message,
            textAlign = TextAlign.Center,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}
