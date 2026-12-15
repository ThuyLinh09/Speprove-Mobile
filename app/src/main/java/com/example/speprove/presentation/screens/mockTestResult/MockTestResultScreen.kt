package com.example.speprove.presentation.screens.mockTestResult

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.mockTestResult.components.MockTestResultTopBar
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
    val wordAudioPlayerState by mockTestResultVM.wordAudioPlayerState.collectAsStateWithLifecycle()

    val reloadResult = { mockTestResultVM.load(speakingSessionId, refresh = true) }
    LaunchedEffect(mockTestResultVM, speakingSessionId) {
        mockTestResultVM.load(speakingSessionId)
    }
    LifecycleStartEffect(mockTestResultVM, speakingSessionId, state.gradedResult != null) {
        if (state.gradedResult != null) mockTestResultVM.markViewed(speakingSessionId)
        onStopOrDispose { mockTestResultVM.stopPlayback() }
    }
    var selectedPronunciation by remember(state.expandedId) {
        mutableStateOf<AttemptWordAssessment?>(null)
    }
    var selectedIssue by remember(state.expandedId) {
        mutableStateOf<AssessmentIssue?>(null)
    }
    val panelOpen = selectedPronunciation != null || selectedIssue != null
    val dismissPanel = {
        selectedPronunciation = null
        selectedIssue = null
        mockTestResultVM.stopWordAudio()
    }
    BackHandler(enabled = panelOpen, onBack = dismissPanel)
    Scaffold(
        topBar = { MockTestResultTopBar(if (panelOpen) dismissPanel else onBack) }
    ) { padding ->
        when (val request = state.resultState) {
            UiRequestState.Idle,
            UiRequestState.Loading -> {
                AppLoadingOverlay(
                    modifier = Modifier.fillMaxSize(),
                    message = stringResource(R.string.mock_test_result_loading)
                )
            }

            is UiRequestState.Error -> {
                ResultError(
                    message = stringResource(ErrorMessageProvider.get(request.exception)),
                    onRetry = reloadResult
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
                            val attemptId = state.selectedAttempt?.id ?: return@MockTestResultBody
                            selectedPronunciation = assessment
                            selectedIssue = null
                            mockTestResultVM.getWordAudio(attemptId, assessment.wordIndex)
                        },
                        onIssueClick = { issue ->
                            selectedIssue = issue
                            selectedPronunciation = null
                            mockTestResultVM.stopWordAudio()
                        },
                        onAudioClick = mockTestResultVM::toggleRecordedAudio,
                        onSeekTo = mockTestResultVM::seekRecordedAudio,
                        onReloadResult = reloadResult,
                        onRetryAttempt = mockTestResultVM::getAttemptDetail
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
                                onDismiss = dismissPanel,
                                canPlaySpokenAudio = !state.selectedAttempt?.audioUrl.isNullOrBlank(),
                                onPlayExpectedAudio =
                                    mockTestResultVM::playExpectedAudio,
                                onPlaySpokenAudio =
                                    mockTestResultVM::playSpokenAudio,
                                expectedAudioState = state.expectedAudioState,
                                spokenAudioState = state.spokenAudioState,
                                expectedAudioUrl = state.expectedAudioUrl,
                                audioPlayerState = wordAudioPlayerState,
                                onRetryExpectedAudio = mockTestResultVM::retryExpectedAudio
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
                                onDismiss = dismissPanel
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
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            textAlign = TextAlign.Center
        )

        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}
