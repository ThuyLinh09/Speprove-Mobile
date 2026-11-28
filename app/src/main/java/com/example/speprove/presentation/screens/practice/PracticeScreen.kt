package com.example.speprove.presentation.screens.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.speprove.domain.exception.AppException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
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
        onDispose { practiceVM.cancelSubmission() }
    }


    LaunchedEffect(forecastId, part1TopicId, part2Category, part) {
        if (uiState.practiceState == UiRequestState.Idle) {
            if(part == "1" && part1TopicId != null){
                practiceVM.getListPart1Question(forecastId, part1TopicId)
            }
            if(part == "2" && part2Category != null){
                practiceVM.getListPart2Question(forecastId, part2Category)
            }
        }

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

            PracticeBody(
                state = uiState,
                audioPlayerState = audioPlayerState,
                onQuestionSelected = practiceVM :: selectQuestion,
                onAudioClick = practiceVM :: playQuestion,
                onToggleQuestionVisibility = practiceVM ::toggleQuestionVisibility,
                onRecordClick = practiceVM :: toggleRecording,
                onMyAudioClick = practiceVM :: toggleRecordedAudio,
                onSeekTo = practiceVM :: seekRecordedAudio,
                checkRecording = practiceVM :: checkRecording,
                onDeleteRecording = practiceVM :: deleteRecording,
                onSubmitAudioClick = practiceVM :: submitAudio,
                onSubmissionHandled = practiceVM::onSubmissionHandled,
                onSuggestionClick = practiceVM :: getListSuggestion,
                onPlaySuggestionAudioClick = practiceVM :: playSuggestionAudio,
                onGetNextSuggestionAudio = practiceVM :: getSuggestionAudio,
                onHistoryClick = onHistoryClick,
                onSwitchPart = practiceVM :: switchPart,
                onSwitchPart3Index = practiceVM :: switchPart3Index

            )
            if (uiState.practiceState == UiRequestState.Loading) {
                AppLoadingOverlay()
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
