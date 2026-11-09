package com.example.speprove.presentation.screens.mockTestResult

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.mockTestResult.components.MockTestResultBody
import com.example.speprove.presentation.common.components.attempt.IssueDetailPanel
import com.example.speprove.presentation.common.components.attempt.PronunciationDetailPanel

@Composable
fun MockTestResultScreen(
    speakingSessionId: String,
    onBack: () -> Unit,
    mockTestResultVM: MockTestResultVM = hiltViewModel()
) {
    val state by mockTestResultVM.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(speakingSessionId) {
        mockTestResultVM.load(speakingSessionId)
    }
    DisposableEffect(Unit) {
        onDispose { mockTestResultVM.stopAllAudio() }
    }
    var selectedPronunciation by remember {
        mutableStateOf<AttemptWordAssessment?>(null)
    }
    var selectedIssue by remember {
        mutableStateOf<AssessmentIssue?>(null)
    }
    LaunchedEffect(selectedPronunciation?.wordIndex, state.selectedAttempt?.id) {
        val assessment = selectedPronunciation
        val attemptId = state.selectedAttempt?.id
        if (assessment != null && attemptId != null) {
            mockTestResultVM.getWordAudio(attemptId, assessment.wordIndex)
        }
    }
    Scaffold(
        topBar = {
            ToolBarComponent(
                title = "Kết quả thi thử",
                showBackButton = true,
                onBackPress = onBack
            )
        }
    ) { padding ->
        when (val request = state.resultState) {
            UiRequestState.Idle,
            UiRequestState.Loading -> {
                AppLoadingOverlay(
                    modifier = Modifier.fillMaxSize(),
                    message = "Đang tải kết quả..."
                )
            }

            is UiRequestState.Error -> {
                ResultError(
                    message = request.exception.message
                        ?: "Không thể tải kết quả",
                    onRetry = {
                        mockTestResultVM.load(speakingSessionId)
                    }
                )
            }

            UiRequestState.Success -> {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .padding(padding)
                ) {
                    MockTestResultBody(
                        state = state,
                        onAttemptItemClick = mockTestResultVM::expandItem,
                        onWordClick = { assessment ->
                            selectedPronunciation = assessment
                            selectedIssue = null
                        },
                        onIssueClick = { issue ->
                            selectedIssue = issue
                            selectedPronunciation = null
                        },
                        onAudioClick = mockTestResultVM::toggleRecordedAudio,
                        onSeekTo = mockTestResultVM::seekRecordedAudio
                    )

                    AnimatedVisibility(
                        visible = selectedPronunciation != null,
                        enter = slideInVertically(
                            initialOffsetY = { it }
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it }
                        ) + fadeOut()
                    ) {
                        selectedPronunciation?.let { assessment ->
                            PronunciationDetailPanel(
                                assessment = assessment,
                                onDismiss = {
                                    selectedPronunciation = null
                                    mockTestResultVM.stopWordAudio()
                                },
                                onPlayExpectedAudio =
                                    mockTestResultVM::playExpectedAudio,
                                onPlaySpokenAudio =
                                    mockTestResultVM::playSpokenAudio
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedIssue != null,
                        enter = slideInVertically(
                            initialOffsetY = { it }
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it }
                        ) + fadeOut()
                    ) {
                        selectedIssue?.let { issue ->
                            IssueDetailPanel(
                                issue = issue,
                                onDismiss = {
                                    selectedIssue = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultError(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            textAlign = TextAlign.Center
        )

        TextButton(onClick = onRetry) {
            Text("Thử lại")
        }
    }
}
