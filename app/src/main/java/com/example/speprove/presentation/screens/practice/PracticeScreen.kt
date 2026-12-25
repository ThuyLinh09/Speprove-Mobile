package com.example.speprove.presentation.screens.practice

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.forecast.Part2Category
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.common.components.valley
import com.example.speprove.presentation.common.utils.hasMicrophonePermission
import com.example.speprove.presentation.common.utils.isMicrophoneBlockedAfterDenial
import com.example.speprove.presentation.common.utils.openMicrophoneSettings
import com.example.speprove.presentation.common.utils.rememberMicrophonePermissionLauncher
import com.example.speprove.presentation.screens.practice.components.PracticeBody
import com.example.speprove.presentation.screens.practice.components.QuestionBody
import com.example.speprove.presentation.screens.practice.components.QuestionListStatus
import com.example.speprove.presentation.screens.practice.components.SuggestionDialog
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(
    onBackClick: () -> Unit,
    onPaymentClick: () -> Unit = {},
    onHistoryClick: (String) -> Unit,
    onLeaderboardClick: (String) -> Unit,
    practiceVM: PracticeVM = hiltViewModel(),
    forecastId: String,
    part1TopicId: String? = null,
    part2Category: String? = null,
    part: String? = "1",
    targetId: String? = null,
    topicName: String? = null,
    showWords: Boolean = false,
    remembersQuestion: Boolean = true,
    onGuestLogin: (() -> Unit)? = null
) {
    val uiState by practiceVM.uiState.collectAsStateWithLifecycle()
    val pricing by practiceVM.pricing.state.collectAsStateWithLifecycle()
    val cost = uiState.selectedQuestion?.let { pricing.prices?.practice?.get(it.part) }
    val questionPager = practiceVM.questionPager
    val questionList by questionPager.state.collectAsStateWithLifecycle()
    val audioPlayerState by practiceVM.audioPlayerState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val promptLogin = {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.guest_practice_login),
                actionLabel = resources.getString(R.string.guest_login),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) onGuestLogin?.invoke()
        }
    }
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var pendingRecordingQuestionId by rememberSaveable { mutableStateOf<String?>(null) }
    var microphonePermissionResult by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var microphonePermissionBlocked by rememberSaveable { mutableStateOf(false) }
    val showMicrophoneSettingsAction = microphonePermissionBlocked &&
            uiState.recordingError == R.string.practice_microphone_permission_required
    val questionListState = rememberLazyListState()
    val closePractice: () -> Unit = {
        when {
            uiState.detailState == UiRequestState.Idle -> onBackClick()
            pendingRecordingQuestionId != null -> Unit
            targetId.isNullOrBlank() -> practiceVM.closeQuestion()
            practiceVM.canChangeQuestion() -> onBackClick()
            else -> Unit
        }
    }
    BackHandler(enabled = uiState.detailState != UiRequestState.Idle, onBack = closePractice)
    val recordingQuestionId = uiState.selectedQuestion?.id
    val launchMicrophonePermission = rememberMicrophonePermissionLauncher { granted ->
        if (pendingRecordingQuestionId != null) microphonePermissionResult = granted
    }
    val isGuest = onGuestLogin != null
    LaunchedEffect(lifecycleOwner, practiceVM, pendingRecordingQuestionId, microphonePermissionResult, isGuest) {
        if (isGuest) return@LaunchedEffect
        val questionId = pendingRecordingQuestionId ?: return@LaunchedEffect
        val granted = microphonePermissionResult ?: return@LaunchedEffect
        lifecycleOwner.lifecycle.withResumed {
            pendingRecordingQuestionId = null
            microphonePermissionResult = null
            if (questionId != practiceVM.uiState.value.selectedQuestion?.id || !practiceVM.canStartRecording()) {
                return@withResumed
            }
            if (granted) {
                microphonePermissionBlocked = false
                practiceVM.onMicrophonePermissionGranted()
                practiceVM.startRecording(questionId)
            } else {
                microphonePermissionBlocked = activity.isMicrophoneBlockedAfterDenial()
                practiceVM.onMicrophonePermissionDenied()
            }
        }
    }
    val openMicrophoneSettings = { context.openMicrophoneSettings(newTask = true) }
    val requestRecording: () -> Unit = {
        when {
            onGuestLogin != null -> promptLogin()
            uiState.audioState == AudioState.RECORDING -> practiceVM.stopRecording()
            pendingRecordingQuestionId != null || !practiceVM.canStartRecording() -> Unit
            context.hasMicrophonePermission() -> {
                microphonePermissionBlocked = false
                practiceVM.onMicrophonePermissionGranted()
                practiceVM.startRecording(recordingQuestionId)
            }
            microphonePermissionBlocked -> openMicrophoneSettings()
            else -> {
                pendingRecordingQuestionId = recordingQuestionId
                launchMicrophonePermission()
            }
        }
    }
    DisposableEffect(practiceVM, lifecycleOwner, context, isGuest) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    practiceVM.onScreenStarted(isGuest)
                    if (context.hasMicrophonePermission()) {
                        microphonePermissionBlocked = false
                        practiceVM.onMicrophonePermissionGranted()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> practiceVM.cancelBalanceCheck()
                Lifecycle.Event.ON_STOP -> {
                    practiceVM.onScreenStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            practiceVM.onScreenStopped()
        }
    }


    LaunchedEffect(practiceVM, forecastId, part1TopicId, part2Category, part, targetId) {
        practiceVM.remembersQuestion = remembersQuestion
        questionPager.load(
            forecastId = forecastId,
            part = part?.toIntOrNull(),
            forecastTopicId = part1TopicId,
            category = part2Category,
            targetId = targetId
        )
    }
    var wordsShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(practiceVM, showWords, uiState.detailState) {
        if (showWords && !wordsShown && uiState.detailState == UiRequestState.Success) {
            wordsShown = true
            practiceVM.openSuggestions()
        }
    }
    LaunchedEffect(uiState.followUpState) {
        if (uiState.selectedQuestion?.part != 2) return@LaunchedEffect
        val failure = uiState.followUpState as? UiRequestState.Error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(ErrorMessageProvider.get(failure.exception)))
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

    val isPicking = uiState.detailState == UiRequestState.Idle
    Scaffold(
        modifier = Modifier.fillMaxSize().then(if (isPicking) Modifier else Modifier.valley()),
        containerColor = if (isPicking) MaterialTheme.colorScheme.background else Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            val categoryName = Part2Category.entries.firstOrNull { it.value == part2Category }?.label
            ToolBarComponent(
                title = topicName?.takeIf { it.isNotBlank() } ?: categoryName ?: stringResource(R.string.practice_screen_title),
                onBackPress = closePractice,
                hasScenery = isPicking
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

            if (isPicking) {
                QuestionBody(
                    state = questionList,
                    listState = questionListState,
                    heading = stringResource(
                        if (part == "2") R.string.practice_part2_list_title else R.string.practice_part1_list_title
                    ),
                    onQuestionSelected = practiceVM::selectQuestion,
                    onRetry = questionPager::retry,
                    onCardExpandedChange = questionPager::setCardExpanded,
                    onLoadMore = questionPager::loadMore
                )
            } else if (uiState.detailState != UiRequestState.Success) {
                QuestionListStatus(
                    requestState = uiState.detailState,
                    onRetry = practiceVM::retryQuestion,
                    loadingMessage = stringResource(R.string.practice_question_loading)
                )
            } else {
                PracticeBody(
                    state = uiState,
                    cost = cost,
                    loadingPrice = pricing.loading,
                    onRetryPricing = practiceVM.pricing::load,
                    questionList = questionList,
                    audioPlayerState = audioPlayerState,
                    onQuestionSelected = practiceVM::selectQuestion,
                    onAudioClick = practiceVM::playQuestion,
                    onToggleQuestionVisibility = practiceVM::toggleQuestionVisibility,
                    onRecordClick = requestRecording,
                    recordingEnabled = pendingRecordingQuestionId == null &&
                            (uiState.audioState == AudioState.RECORDING ||
                                ((isGuest || cost != null) && practiceVM.canStartRecording())),
                    onRecordingErrorAction = if (showMicrophoneSettingsAction) openMicrophoneSettings else requestRecording,
                    recordingErrorActionLabel = if (showMicrophoneSettingsAction) R.string.practice_microphone_settings else R.string.retry,
                    onMyAudioClick = practiceVM::toggleRecordedAudio,
                    onSeekTo = practiceVM::seekRecordedAudio,
                    checkRecording = practiceVM::checkRecording,
                    canChangeQuestion = practiceVM::canChangeQuestion,
                    onDeleteRecording = practiceVM::deleteRecording,
                    onSubmitAudioClick = practiceVM::submitAudio,
                    onSubmissionHandled = practiceVM::onSubmissionHandled,
                    onSuggestionClick = practiceVM::openSuggestions,
                    onHistoryClick = { questionId ->
                        if (onGuestLogin != null) promptLogin() else onHistoryClick(questionId)
                    },
                    onLeaderboardClick = onLeaderboardClick,
                    onSwitchPart = practiceVM::switchPart,
                    onNavigateQuestion = practiceVM::openQuestion,
                    onRetryQuestionList = practiceVM::retryQuestionList,
                    onCardExpandedChange = questionPager::setCardExpanded,
                    onLoadMoreQuestions = questionPager::loadMore
                )
            }
        }
    }
    if (uiState.showSuggestionDialog) {
        SuggestionDialog(
            suggestions = uiState.vocabularySuggestions,
            voiceLocale = uiState.suggestionVoiceLocale,
            onDismiss = practiceVM::dismissSuggestions,
            onPlayAudio = practiceVM::playSuggestionAudio,
            onStopAudio = practiceVM::stopSuggestionAudio,
            onGetNextAudio = practiceVM::getSuggestionAudio,
            audioStates = uiState.suggestionAudioStates,
            audioPlayerState = audioPlayerState
        )
    }
    val insufficientBeforeRecording = uiState.balanceCheckError == AppException.InsufficientBalance
    val submitError = (uiState.submitAudioState as? UiRequestState.Error)?.exception
    if (insufficientBeforeRecording || submitError == AppException.InsufficientBalance) {
        val question = uiState.selectedQuestion
        InsufficientBalanceDialog(
            message = if (insufficientBeforeRecording && question != null && cost != null) {
                stringResource(R.string.practice_insufficient_balance, question.part, cost)
            } else stringResource(R.string.insufficient_balance_message),
            onDismiss = practiceVM::dismissInsufficientBalance,
            onPayment = {
                practiceVM.dismissInsufficientBalance()
                onPaymentClick()
            }
        )
    }
}
