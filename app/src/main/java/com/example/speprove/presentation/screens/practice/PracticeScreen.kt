package com.example.speprove.presentation.screens.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.practice.components.PracticeBody

@Composable
fun PracticeScreen(
    practiceVM: PracticeVM = hiltViewModel(),
    forecastId: String,
    forecastTopicId: String,
) {
    LaunchedEffect(forecastId, forecastTopicId) {
        practiceVM.getListQuestion(forecastId, forecastTopicId)
    }
    val uiState by practiceVM.uiState.collectAsStateWithLifecycle()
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
                onQuestionSelected = {question ->
                    practiceVM.selectQuestion(question)
                },
                onAudioClick = {
                    practiceVM.playQuestion()
                },
                onToggleQuestionVisibility = {
                    practiceVM.toggleQuestionVisibility()
                },
                onRecordClick = {
                    if(uiState.audioState != AudioState.RECORDING){
                        practiceVM.startRecording()
                    }else{
                        practiceVM.stopRecording()
                    }

                },
                onMyAudioClick = {
                    practiceVM.toggleRecordedAudio()
                },
                onSeekTo = { position ->
                    practiceVM.seekRecordedAudio(position)
                },
                checkRecording = {
                    practiceVM.checkRecording()
                },
                onDeleteRecording = {
                    practiceVM.deleteRecording()
                },
                onSubmitAudioClick = {
                    practiceVM.submitAudio()
                },
                onSuggestionClick = {
                    practiceVM.getListSuggestion()
                },
                onPlaySuggestionAudioClick = { suggestion ->
                    practiceVM.playSuggestionAudio(suggestion)
                },
                onGetNextSuggestionAudio = { nextIndex ->
                    practiceVM.getSuggestionAudio(nextIndex)
                }

            )
            if(uiState.practiceState == UiRequestState.Loading){
                AppLoadingOverlay()
            }

        }
    }
}