package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.question.CueCardRef
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.onRoad
import com.example.speprove.presentation.common.components.valley
import com.example.speprove.presentation.common.recordingRejection
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.CreditCost
import com.example.speprove.presentation.common.components.PricingStatus
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.audio.AudioPlayButton
import com.example.speprove.presentation.common.config.MIN_RECORDING_SECONDS
import com.example.speprove.presentation.common.config.speakingTimeSeconds
import com.example.speprove.presentation.screens.practice.AudioState
import com.example.speprove.presentation.screens.practice.PracticeQuestionListState
import com.example.speprove.presentation.screens.practice.PracticeUiState
import com.example.speprove.presentation.ui.theme.BottomSheetShape
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun PracticeBody(
    state: PracticeUiState,
    cost: Int?,
    loadingPrice: Boolean = false,
    onRetryPricing: () -> Unit = {},
    questionList: PracticeQuestionListState,
    audioPlayerState: AudioPlayerState,
    onAudioClick: () -> Unit,
    onQuestionSelected: (Question) -> Unit,
    onToggleQuestionVisibility: () -> Unit,
    onSwitchPart: (Int) -> Unit,
    onNavigateQuestion: (String) -> Unit,
    onRetryQuestionList: () -> Unit = {},

    onRecordClick: () -> Unit,
    onMyAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    checkRecording: () -> Boolean,
    canChangeQuestion: () -> Boolean,
    onDeleteRecording: () -> Unit,
    onSubmitAudioClick: () -> Unit,

    onSuggestionClick: () -> Unit,

    onSubmissionHandled: () -> Unit = {},
    recordingEnabled: Boolean = true,
    onRecordingErrorAction: () -> Unit = onRecordClick,
    recordingErrorActionLabel: Int = R.string.retry,
    onHistoryClick: (String) -> Unit,
    onLeaderboardClick: (String) -> Unit,
    onLoadMoreQuestions: () -> Unit,
    onCardExpandedChange: (Question, Boolean) -> Unit = { _, _ -> },
    initiallyShowQuestionList: Boolean = false
){
    val detail = state.detail ?: return
    val currentQuestion = detail.question
    val gradingFee: @Composable () -> Unit = {
        if (cost != null) {
            CreditCost(cost, label = stringResource(R.string.practice_grading_fee))
        } else {
            PricingStatus(loadingPrice, onRetryPricing)
        }
    }
    val inPart3 = currentQuestion.part == 3
    val activeList = if (inPart3) {
        PracticeQuestionListState(questions = state.followUps.orEmpty(), requestState = state.followUpState)
    } else questionList
    val activeQuestions = activeList.questions
    val questionIndex = activeQuestions.indexOfFirst { it.id == currentQuestion.id }
    val pagination = activeList.pagination
    val loadMoreState = activeList.loadMoreState
    val totalQuestions = maxOf(activeQuestions.size, pagination?.total ?: 0)
    val isRecording = state.audioState == AudioState.RECORDING
    val canBrowse = !isRecording && !state.checkingBalance && state.recordedAudio == null
    val scrollState = rememberScrollState()
    val questionCardScrollState = rememberScrollState()

    LaunchedEffect(currentQuestion.id) {
        scrollState.scrollTo(0)
        questionCardScrollState.scrollTo(0)
    }
    LaunchedEffect(pagination, loadMoreState, questionIndex, activeQuestions.size) {
        if (pagination?.hasNext == true && loadMoreState == UiRequestState.Idle &&
            questionIndex >= 0 && activeQuestions.lastIndex - questionIndex <= QUESTION_PREFETCH_DISTANCE
        ) {
            onLoadMoreQuestions()
        }
    }

    var showQuestionList by remember {
        mutableStateOf(initiallyShowQuestionList)
    }
    LaunchedEffect(state.submitAudioState, state.submittedQuestionId) {
        if (state.submitAudioState is UiRequestState.Success) {
            val questionId = state.submittedQuestionId ?: return@LaunchedEffect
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
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (currentQuestion.part != 1) {
                    PillTabs(
                        labels = listOf(2, 3).map { stringResource(R.string.practice_question_part, it) },
                        selected = currentQuestion.part - 2,
                        onSelect = { onSwitchPart(it + 2) },
                        isEnabled = { index ->
                            !isRecording && when (index) {
                                0 -> !inPart3 || detail.parent?.id != null
                                else -> inPart3 || (state.followUps?.isEmpty() != true &&
                                    state.followUpState != UiRequestState.Loading)
                            }
                        }
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentQuestion.part == 1) {
                        Text(stringResource(R.string.practice_question_part, 1), style = MaterialTheme.typography.labelLarge)
                    }
                    if (state.followUpState == UiRequestState.Loading) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                    if (questionIndex >= 0) {
                        LinearProgressIndicator(
                            progress = { (questionIndex + 1f) / totalQuestions },
                            modifier = Modifier.weight(1f).height(8.dp).clearAndSetSemantics {},
                            trackColor = MaterialTheme.extendedColors.path.hillNear,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                        Text(
                            stringResource(R.string.practice_question_position, questionIndex + 1, totalQuestions),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (inPart3) {
                    Text(
                        text = detail.parent?.content.orEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.extendedColors.path.leaf
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp, max = 360.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = cardBorder()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .verticalScroll(questionCardScrollState)
                            .padding(CardPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    contentDescription = stringResource(
                                        if (state.isQuestionVisible) R.string.practice_hide_question
                                        else R.string.practice_show_question
                                    ),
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val loadingHints = state.vocabularySuggestionState == UiRequestState.Loading
                    PracticeTool(
                        Icons.Rounded.Lightbulb, R.string.practice_question_hints, onSuggestionClick,
                        enabled = canBrowse && !loadingHints, isLoading = loadingHints
                    )
                    PracticeTool(
                        Icons.Rounded.EmojiEvents, R.string.leaderboard_title,
                        { if (canChangeQuestion()) onLeaderboardClick(currentQuestion.questionId) }, canBrowse
                    )
                    PracticeTool(
                        Icons.Rounded.History, R.string.practice_question_history,
                        { if (canChangeQuestion()) onHistoryClick(currentQuestion.questionId) }, canBrowse
                    )
                }

                if (state.recordedAudio == null && submitErrorMessage != null) {
                    Text(submitErrorMessage, color = MaterialTheme.colorScheme.error)
                }

                when (val suggestionState = state.vocabularySuggestionState) {
                    UiRequestState.Loading -> Unit
                    is UiRequestState.Error -> PracticeRequestError(
                        message = stringResource(ErrorMessageProvider.get(suggestionState.exception)),
                        onRetry = onSuggestionClick,
                        actionEnabled = canBrowse
                    )
                    else -> Unit
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val balanceError = state.balanceCheckError?.takeUnless { it == AppException.InsufficientBalance }
                    val recordingError = state.recordingError ?: balanceError?.let { ErrorMessageProvider.get(it) }
                    if (recordingError != null) {
                        PracticeRequestError(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            message = stringResource(recordingError),
                            onRetry = onRecordingErrorAction,
                            actionLabel = recordingErrorActionLabel,
                            actionEnabled = recordingEnabled
                        )
                    }
                    val waitSeconds = MIN_RECORDING_SECONDS - state.recordingElapsedSeconds
                    Box(Modifier.fillMaxWidth().onRoad(), contentAlignment = Alignment.Center) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceBright) {
                            Box(Modifier.padding(5.dp).size(80.dp), contentAlignment = Alignment.Center) {
                                if (state.checkingBalance) CircularProgressIndicator()
                                else RecordingAudioButton(
                                    isRecording = isRecording,
                                    enabled = recordingEnabled && (!isRecording || waitSeconds <= 0),
                                    size = 80.dp,
                                    onClick = onRecordClick
                                )
                            }
                        }
                    }
                    val label = if (state.checkingBalance) {
                        stringResource(R.string.practice_checking_balance)
                    } else if (isRecording) {
                        val remaining = (speakingTimeSeconds(currentQuestion.part) - state.recordingElapsedSeconds)
                            .coerceAtLeast(0)
                        val action = if (waitSeconds > 0) {
                            stringResource(R.string.practice_stop_available_in, waitSeconds)
                        } else stringResource(R.string.practice_stop_recording)
                        stringResource(R.string.practice_recording_countdown, remaining / 60, remaining % 60, action)
                    } else stringResource(R.string.practice_start_recording)
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceBright,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Column(
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelLarge)
                            if (!isRecording && state.recordedAudio == null) gradingFee()
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = if (isRecording) 40.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isCueCard = currentQuestion.part == 2
                    QuestionButton(
                        stringResource(if (isCueCard) R.string.practice_previous_cue_card else R.string.practice_previous_question),
                        enabled = detail.prevId != null && !isRecording,
                        onClick = { detail.prevId?.let(onNavigateQuestion) },
                        before = Icons.AutoMirrored.Filled.KeyboardArrowLeft
                    )
                    QuestionButton(
                        stringResource(R.string.practice_part1_list_title),
                        enabled = canBrowse,
                        onClick = { if (canChangeQuestion()) showQuestionList = true },
                        before = Icons.AutoMirrored.Outlined.FormatListBulleted
                    )
                    QuestionButton(
                        stringResource(if (isCueCard) R.string.practice_next_cue_card else R.string.practice_next_question),
                        enabled = detail.nextId != null && !isRecording,
                        onClick = { detail.nextId?.let(onNavigateQuestion) },
                        after = Icons.AutoMirrored.Filled.KeyboardArrowRight
                    )
                }
            }
        }
        if (showQuestionList) {
            ModalBottomSheet(
                onDismissRequest = { showQuestionList = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
                shape = BottomSheetShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                if (activeQuestions.isEmpty()) {
                    QuestionListStatus(activeList.requestState, onRetryQuestionList)
                } else QuestionListSheetContent(
                    part = currentQuestion.part,
                    state = activeList,
                    selectedQuestionId = currentQuestion.id,
                    onQuestionSelected = { question ->
                        onQuestionSelected(question)
                        showQuestionList = false
                    },
                    onDismiss = { showQuestionList = false },
                    onCardExpandedChange = onCardExpandedChange,
                    onLoadMore = onLoadMoreQuestions,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        }
        if(state.recordedAudio != null){
            val recordedPlayer = audioPlayerState.takeIf { it.url == state.recordedAudio.absolutePath }
                ?: AudioPlayerState()
            val playbackErrorRes = state.recordedPlaybackError
                ?: R.string.practice_recording_playback_error.takeIf { recordedPlayer.error }
            RecordedAudioDialog(
                gradingFee = gradingFee,
                priceAvailable = cost != null,
                currentPosition = recordedPlayer.currentPosition,
                duration = recordedPlayer.duration,
                isPlaying = recordedPlayer.isPlaying,
                isLoading = recordedPlayer.isLoading,
                onPlayPause = onMyAudioClick,
                onSeekTo = onSeekTo,
                onDelete = onDeleteRecording,
                onSubmit = onSubmitAudioClick,
                onRecordAgain = state.submitAudioState.recordingRejection?.let {
                    {
                        onDeleteRecording()
                        onRecordClick()
                    }
                },
                isSubmitting = state.submitAudioState == UiRequestState.Loading,
                errorMessage = submitErrorMessage,
                canSubmit = state.submitValidationError == null && playbackErrorRes != R.string.practice_recording_unavailable,
                playbackErrorMessage = playbackErrorRes?.let { stringResource(it) },
                canRetryPlayback = playbackErrorRes != R.string.practice_recording_unavailable
            )
        }

    }
}

@Composable
private fun RowScope.PracticeTool(
    icon: ImageVector,
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(label)
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).semantics {
            role = Role.Button
            contentDescription = name
        },
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
        border = cardBorder()
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 10.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                when {
                    isLoading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    enabled -> NodeIcon(icon, 36.dp)
                    else -> NodeIcon(icon, 36.dp, colors.surfaceContainerHigh, colors.onSurface.copy(alpha = 0.38f))
                }
            }
            Text(name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RowScope.QuestionButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    before: ImageVector? = null,
    after: ImageVector? = null
) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        enabled = enabled,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.surfaceBright,
            contentColor = colors.onSurface,
            disabledContainerColor = colors.surfaceBright.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        if (before != null) Icon(before, null, Modifier.padding(end = 4.dp).size(18.dp))
        Text(label, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        if (after != null) Icon(after, null, Modifier.padding(start = 4.dp).size(18.dp))
    }
}

@Composable
private fun PracticeRequestError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: Int = R.string.retry,
    actionEnabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onRetry, enabled = actionEnabled) {
            Text(stringResource(actionLabel))
        }
    }
}

@Preview(name = "Part 1 practice - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Part 1 practice - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part1PracticePreview() {
    Part1PracticePreviewContent(showQuestionList = false)
}

@Preview(name = "Part 1 question list - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Part 1 question list - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part1QuestionListPreview() {
    Part1PracticePreviewContent(showQuestionList = true)
}

@Composable
internal fun Part1PracticePreviewContent(
    showQuestionList: Boolean,
    suggestions: List<VocabularySuggestion> = emptyList(),
    voiceLocale: String = "en-GB"
) {
    var showSuggestions by remember { mutableStateOf(suggestions.isNotEmpty()) }
    val questions = listOf(
        "What do you enjoy most about your hometown?",
        "Has your hometown changed much in recent years?",
        "Would you recommend your hometown to someone who is planning a trip?"
    ).mapIndexed { index, content ->
        Question(
            id = "preview-${index + 1}",
            questionId = "preview-question-${index + 1}",
            content = content,
            part = 1,
            order = index + 1,
            category = null,
            bulletPoints = null,
            childPart3 = null
        )
    }
    SpeproveTheme {
        Scaffold(
            modifier = Modifier.valley(),
            containerColor = Color.Transparent,
            topBar = { ToolBarComponent(title = "Hometown", onBackPress = {}, hasScenery = false) }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                PracticeBody(
                    cost = 8,
                    questionList = PracticeQuestionListState(questions = questions),
                    state = PracticeUiState(
                        detail = PracticeQuestionDetail(questions.first(), "preview", nextId = questions[1].id),
                        detailState = UiRequestState.Success,
                        isQuestionVisible = true,
                        questionAudioState = UiRequestState.Success
                    ),
                    audioPlayerState = AudioPlayerState(),
                    onAudioClick = {},
                    onQuestionSelected = {},
                    onToggleQuestionVisibility = {},
                    onSwitchPart = {},
                    onNavigateQuestion = {},
                    onRecordClick = {},
                    onMyAudioClick = {},
                    onSeekTo = {},
                    checkRecording = { true },
                    canChangeQuestion = { true },
                    onDeleteRecording = {},
                    onSubmitAudioClick = {},
                    onSuggestionClick = { showSuggestions = suggestions.isNotEmpty() },
                    onHistoryClick = {},
                    onLeaderboardClick = {},
                    onLoadMoreQuestions = {},
                    initiallyShowQuestionList = showQuestionList
                )
            }
        }
        if (showSuggestions) {
            SuggestionDialog(
                suggestions = suggestions,
                voiceLocale = voiceLocale,
                onDismiss = { showSuggestions = false },
                onPlayAudio = {},
                onStopAudio = {},
                onGetNextAudio = {}
            )
        }
    }
}

private const val PREVIEW_QUESTION_ID = "preview-question-1"

@Preview(name = "Practice suggestions - Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Practice suggestions - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PracticeSuggestionsPreview() {
    PracticeSuggestionsPreviewContent(voiceLocale = "en-GB")
}

@Composable
internal fun PracticeSuggestionsPreviewContent(voiceLocale: String) {
    Part1PracticePreviewContent(
        showQuestionList = false,
        voiceLocale = voiceLocale,
        suggestions = listOf(
            VocabularySuggestion(
                id = "hometown-1",
                questionId = PREVIEW_QUESTION_ID,
                text = "Close-knit community",
                type = VocabularySuggestionKind.PHRASE,
                meaning = "Cộng đồng gắn bó",
                example = "What I enjoy most is the close-knit community in my hometown.",
                level = VocabularySuggestionLevel.INTERMEDIATE,
                ipaUs = "/ˌkloʊsˈnɪt kəˈmjuː.nə.t̬i/",
                ipaUk = "/ˌkləʊsˈnɪt kəˈmjuː.nə.ti/",
                cefr = "B2"
            ),
            VocabularySuggestion(
                id = "hometown-2",
                questionId = PREVIEW_QUESTION_ID,
                text = "A slower pace of life",
                type = VocabularySuggestionKind.PHRASE,
                meaning = "Nhịp sống chậm rãi hơn",
                example = "I appreciate the slower pace of life and the quiet evenings.",
                level = VocabularySuggestionLevel.INTERMEDIATE,
                ipaUs = "/ə ˈsloʊ.ɚ peɪs əv laɪf/"
            ),
            VocabularySuggestion(
                id = "hometown-3",
                questionId = PREVIEW_QUESTION_ID,
                text = "Sense of belonging",
                type = VocabularySuggestionKind.PHRASE,
                meaning = "Cảm giác thân thuộc",
                example = "My hometown gives me a strong sense of belonging.",
                level = VocabularySuggestionLevel.ADVANCED
            )
        )
    )
}

@Preview(name = "Part 2 practice - Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Part 2 practice - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part2PracticePreview() {
    Part23PracticePreview(part = 2)
}

@Preview(name = "Part 3 recording - Light", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Part 3 recording - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun Part3PracticePreview() {
    Part23PracticePreview(part = 3, recording = true)
}

@Composable
private fun Part23PracticePreview(part: Int, recording: Boolean = false) {
    var selectedPart by remember(part) { mutableStateOf(part) }
    var isRecording by remember(recording) { mutableStateOf(recording) }
    val followUpQuestions = listOf(
        "Why do people enjoy visiting new places?",
        "How has travel changed in recent years?"
    ).mapIndexed { index, content ->
        Question(
            id = "part3-$index", questionId = "question-part3-$index",
            content = content, part = 3, order = index,
            category = null, bulletPoints = null, childPart3 = null
        )
    }
    val cueCard = Question(
        id = "part2", questionId = "question-part2",
        content = "Describe a place you would like to visit.", part = 2, order = 0,
        category = null,
        bulletPoints = listOf("Where it is", "How you learned about it", "What you would do there", "Why you want to visit it"),
        childPart3 = followUpQuestions
    )
    SpeproveTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ToolBarComponent(title = "Places", onBackPress = {}) }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                PracticeBody(
                    cost = 18,
                    questionList = PracticeQuestionListState(questions = listOf(cueCard)),
                    state = PracticeUiState(
                        detail = if (selectedPart == 2) {
                            PracticeQuestionDetail(cueCard, "preview")
                        } else {
                            PracticeQuestionDetail(
                                followUpQuestions.first(), "preview",
                                parent = CueCardRef(cueCard.id, cueCard.questionId, cueCard.content),
                                nextId = followUpQuestions[1].id
                            )
                        },
                        detailState = UiRequestState.Success,
                        followUps = followUpQuestions,
                        audioState = if (isRecording) AudioState.RECORDING else AudioState.IDLE,
                        recordingElapsedSeconds = if (isRecording) 15 else 0,
                        isQuestionVisible = true, questionAudioState = UiRequestState.Success
                    ),
                    audioPlayerState = AudioPlayerState(),
                    onAudioClick = {}, onQuestionSelected = {}, onToggleQuestionVisibility = {},
                    onSwitchPart = { selectedPart = it }, onNavigateQuestion = {},
                    onRecordClick = { isRecording = !isRecording },
                    onMyAudioClick = {}, onSeekTo = {}, checkRecording = { true },
                    canChangeQuestion = { true }, onDeleteRecording = {}, onSubmitAudioClick = {},
                    onSuggestionClick = {},
                    onLeaderboardClick = {},
                    onHistoryClick = {}, onLoadMoreQuestions = {}
                )
            }
        }
    }
}
