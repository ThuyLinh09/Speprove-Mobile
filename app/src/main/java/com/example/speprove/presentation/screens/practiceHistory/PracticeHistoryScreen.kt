package com.example.speprove.presentation.screens.practiceHistory

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AssessmentStage
import com.example.speprove.domain.models.attempt.StageStatus
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.SimpleCriterionEvaluation
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.attempt.AttemptAudioState
import com.example.speprove.presentation.common.components.attempt.AttemptDetailState
import com.example.speprove.presentation.common.components.attempt.IssueDetailPanel
import com.example.speprove.presentation.screens.practiceHistory.components.PracticeHistoryBody
import com.example.speprove.presentation.screens.practiceHistory.components.ShareAttemptDialog
import com.example.speprove.presentation.common.components.attempt.PronunciationDetailPanel
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun PracticeHistoryScreen(
    questionId: String,
    onBackClick: () -> Unit,
    practiceHistoryVM: PracticeHistoryVM = hiltViewModel()
) {
    val detailState by practiceHistoryVM.detail.state.collectAsStateWithLifecycle()
    val history by practiceHistoryVM.history.collectAsStateWithLifecycle()
    val shareDialog by practiceHistoryVM.shareDialog.collectAsStateWithLifecycle()
    shareDialog?.let {
        ShareAttemptDialog(it, practiceHistoryVM::confirmShare, practiceHistoryVM::dismissShare)
    }
    val audio = practiceHistoryVM.audio
    val audioState by audio.state.collectAsStateWithLifecycle()
    val wordAudioPlayerState by audio.wordAudioPlayerState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, practiceHistoryVM) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                audio.stopPlayback()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audio.reset()
        }
    }
    LaunchedEffect(questionId, lifecycleOwner, practiceHistoryVM) {
        practiceHistoryVM.loadHistory(questionId)
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            practiceHistoryVM.observePendingAttempts()
        }
    }

    var selectedPronunciation by remember {
        mutableStateOf<AttemptWordAssessment?>(null)
    }

    var selectedIssue by remember {
        mutableStateOf<AssessmentIssue?>(null)
    }
    LaunchedEffect(detailState.expandedId) {
        selectedPronunciation = null
        selectedIssue = null
    }
    PracticeHistoryScaffold(onBackClick = onBackClick) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ){

            PracticeHistoryBody(
                detailState = detailState,
                audioState = audioState,
                history = history,
                onAttemptItemClick = practiceHistoryVM::expandItem,
                onShareClick = practiceHistoryVM::requestShare,
                onWordClick = { assessment ->
                    val attemptId = detailState.selectedAttempt?.id ?: return@PracticeHistoryBody
                    selectedPronunciation = assessment
                    selectedIssue = null
                    audio.getWordAudio(attemptId, assessment.wordIndex)
                },
                onIssueClick = {issue ->
                    selectedIssue = issue
                    selectedPronunciation = null
                    audio.stopWordAudio()
                },
                onAudioClick = audio::toggleRecordedAudio,
                onSeekTo = audio::seekRecordedAudio,
                onRefresh = practiceHistoryVM::refreshHistory,
                onLoadMore = practiceHistoryVM::loadMoreHistory,
                onRetryAttempt = practiceHistoryVM.detail::retry,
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
                            audio.stopWordAudio()
                        },
                        onPlayExpectedAudio = audio::playExpectedAudio,
                        onPlaySpokenAudio = audio::playSpokenAudio,
                        expectedAudioState = audioState.expectedAudioState,
                        spokenAudioState = audioState.spokenAudioState,
                        expectedAudioUrl = audioState.expectedAudioUrl,
                        audioPlayerState = wordAudioPlayerState,
                        onRetryExpectedAudio = audio::retryExpectedAudio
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

@Composable
private fun PracticeHistoryScaffold(
    onBackClick: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            ToolBarComponent(
                title = stringResource(R.string.practice_history_title),
                onBackPress = onBackClick
            )
        },
        content = content
    )
}

@Preview(name = "Practice history - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Practice history - Narrow", widthDp = 320, heightDp = 740, fontScale = 1.2f)
@Preview(
    name = "Practice history - Dark",
    widthDp = 393,
    heightDp = 780,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PracticeHistoryScreenPreview() {
    val recordingUrl = "https://example.com/recording.mp3"
    val transcript = "I enjoy the quiet mornings in my hometown. I usually go for a walk by the river."
    val completed = Attempt(
        id = "attempt-2",
        part = 1,
        order = 1,
        audioUrl = recordingUrl,
        status = AttemptStatus.DONE,
        summary = AttemptSummary(
            overall = 6.5, fluency = 6.5, pronunciation = 6.5, lexical = 6.0, grammar = 6.5,
            transcriptPreview = transcript, estimated = true
        ),
        createdAt = "2026-12-12T09:15:00Z",
        updatedAt = "2026-12-12T09:16:00Z",
        transcript = transcript,
        evaluation = Evaluation(
            fluency = SimpleCriterionEvaluation(
                band = 6.5,
                strengths = listOf("Trình bày ý theo trình tự rõ ràng."),
                limitations = listOf("Còn ngập ngừng ở một số đoạn."),
                confidence = null
            ),
            pronunciation = null,
            lexical = null,
            grammar = null,
            overall = 6.5,
            confidence = null,
            alignmentConfidence = null
        ),
        fluencyMetrics = null,
        wordAssessments = null
    )
    val processing = completed.copy(
        id = "attempt-3",
        status = AttemptStatus.SCORING,
        stages = mapOf(
            AssessmentStage.ASR to StageStatus.DONE,
            AssessmentStage.PRONUNCIATION to StageStatus.DONE,
            AssessmentStage.FEATURES to StageStatus.RUNNING,
            AssessmentStage.JUDGE to StageStatus.PENDING
        ),
        summary = null,
        createdAt = "2026-12-12T09:20:00Z",
        updatedAt = "2026-12-12T09:20:00Z",
        transcript = null,
        evaluation = null
    )
    val attempts = listOf(
        completed.copy(
            id = "attempt-4",
            createdAt = "2026-12-12T09:30:00Z",
            summary = completed.summary?.copy(estimated = false),
            isPublic = true
        ),
        completed,
        processing,
        processing.copy(
            id = "attempt-1", status = AttemptStatus.FAILED, createdAt = "2026-12-12T09:00:00Z",
            failureCode = "STAGE_TIMEOUT", refundedAt = "2026-12-12T09:01:00Z", stages = emptyMap()
        ),
        processing.copy(id = "attempt-0", status = AttemptStatus.PENDING, createdAt = "2026-12-12T08:55:00Z", stages = emptyMap())
    )
    PracticeHistoryPreviewContent(
        attempts = attempts,
        detailState = AttemptDetailState(
            selectedAttempt = processing,
            expandedId = processing.id,
            request = UiRequestState.Success
        ),
        audioState = AttemptAudioState(recording = AudioPlayerState(url = recordingUrl))
    )
}

@Preview(name = "Empty practice history - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(
    name = "Empty practice history - Dark",
    widthDp = 393,
    heightDp = 780,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun EmptyPracticeHistoryScreenPreview() {
    PracticeHistoryPreviewContent(attempts = emptyList(), detailState = AttemptDetailState())
}

@Composable
private fun PracticeHistoryPreviewContent(
    attempts: List<Attempt>,
    detailState: AttemptDetailState,
    audioState: AttemptAudioState = AttemptAudioState()
) {
    SpeproveTheme {
        PracticeHistoryScaffold(onBackClick = {}) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                PracticeHistoryBody(
                    onShareClick = {},
                    detailState = detailState,
                    audioState = audioState,
                    history = PagedListState(
                        items = attempts,
                        filter = "preview-question",
                        page = 1,
                        total = attempts.size,
                        hasLoaded = true
                    ),
                    onAttemptItemClick = {},
                    onWordClick = {},
                    onIssueClick = {},
                    onAudioClick = {},
                    onSeekTo = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onRetryAttempt = {}
                )
            }
        }
    }
}
