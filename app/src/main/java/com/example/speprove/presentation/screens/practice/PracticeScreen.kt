package com.example.speprove.presentation.screens.practice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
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
import com.example.speprove.presentation.common.UiEvent
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.screens.practice.components.PracticeBody
import com.example.speprove.presentation.screens.practice.components.QuestionBody

@Composable
fun PracticeScreen(
    onBackClick: () -> Unit,
    onPaymentClick: () -> Unit = {},
    onHistoryClick: (String) -> Unit,
    practiceVM: PracticeVM = hiltViewModel(),
    forecastId: String,
    part1TopicId: String? = null,
    part2Category: String? = null,
    part: String? = "1",
    targetId: String? = null,
    topicName: String? = null
) {
    val uiState by practiceVM.uiState.collectAsStateWithLifecycle()
    val questionPager = practiceVM.questionPager
    val questionList by questionPager.state.collectAsStateWithLifecycle()
    val audioPlayerState by practiceVM.audioPlayerState.collectAsStateWithLifecycle()
    var showInsufficientBalance by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var pendingRecordingQuestionId by rememberSaveable { mutableStateOf<String?>(null) }
    var microphonePermissionResult by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var microphonePermissionBlocked by rememberSaveable { mutableStateOf(false) }
    val showMicrophoneSettingsAction = microphonePermissionBlocked &&
            uiState.recordingError == R.string.practice_microphone_permission_required
    val questionListState = rememberLazyListState()
    val closePractice: () -> Unit = {
        when {
            uiState.selectedQuestion == null -> onBackClick()
            pendingRecordingQuestionId != null -> Unit
            targetId == null -> practiceVM.closeQuestion()
            practiceVM.canChangeQuestion() -> onBackClick()
            else -> Unit
        }
    }
    BackHandler(enabled = uiState.selectedQuestion != null, onBack = closePractice)
    val recordingQuestionId = uiState.recordingQuestionId
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (pendingRecordingQuestionId != null) microphonePermissionResult = granted
    }
    LaunchedEffect(lifecycleOwner, practiceVM, pendingRecordingQuestionId, microphonePermissionResult) {
        val questionId = pendingRecordingQuestionId ?: return@LaunchedEffect
        val granted = microphonePermissionResult ?: return@LaunchedEffect
        lifecycleOwner.lifecycle.withResumed {
            pendingRecordingQuestionId = null
            microphonePermissionResult = null
            if (questionId != practiceVM.uiState.value.recordingQuestionId || !practiceVM.canStartRecording()) {
                return@withResumed
            }
            if (granted) {
                microphonePermissionBlocked = false
                practiceVM.onMicrophonePermissionGranted()
                practiceVM.startRecording(questionId)
            } else {
                microphonePermissionBlocked = context.findActivity()?.let {
                    !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
                } ?: false
                practiceVM.onMicrophonePermissionDenied()
            }
        }
    }
    val openMicrophoneSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    val requestRecording = {
        when {
            uiState.audioState == AudioState.RECORDING -> practiceVM.stopRecording()
            pendingRecordingQuestionId != null || !practiceVM.canStartRecording() -> Unit
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> {
                microphonePermissionBlocked = false
                practiceVM.onMicrophonePermissionGranted()
                practiceVM.startRecording(recordingQuestionId)
            }
            microphonePermissionBlocked -> openMicrophoneSettings()
            else -> {
                pendingRecordingQuestionId = recordingQuestionId
                microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    DisposableEffect(practiceVM, lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    practiceVM.onScreenStarted()
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        microphonePermissionBlocked = false
                        practiceVM.onMicrophonePermissionGranted()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    practiceVM.onScreenStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) practiceVM.onScreenStarted()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            practiceVM.onScreenStopped()
            questionPager.cancel()
        }
    }


    LaunchedEffect(practiceVM, forecastId, part1TopicId, part2Category, part, targetId) {
        questionPager.load(
            forecastId = forecastId,
            part = part?.toIntOrNull(),
            forecastTopicId = part1TopicId,
            category = part2Category,
            targetId = targetId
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val categoryName = Part2Category.entries.firstOrNull { it.value == part2Category }?.label
            ToolBarComponent(
                title = topicName?.takeIf { it.isNotBlank() } ?: categoryName ?: stringResource(R.string.practice_screen_title),
                onBackPress = closePractice,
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

            if (questionList.requestState != UiRequestState.Success || uiState.selectedQuestion == null) {
                QuestionBody(
                    requestState = questionList.requestState,
                    questions = questionList.questions,
                    listState = questionListState,
                    heading = stringResource(
                        if (part == "2") R.string.practice_part2_list_title else R.string.practice_part1_list_title
                    ),
                    onQuestionSelected = practiceVM::selectQuestion,
                    onRetry = questionPager::retry,
                    pagination = questionList.pagination,
                    loadMoreState = questionList.loadMoreState,
                    onLoadMore = questionPager::loadMore
                )
            } else {
                PracticeBody(
                    state = uiState,
                    questionList = questionList,
                    audioPlayerState = audioPlayerState,
                    onQuestionSelected = practiceVM::selectQuestion,
                    onAudioClick = practiceVM::playQuestion,
                    onToggleQuestionVisibility = practiceVM::toggleQuestionVisibility,
                    onRecordClick = requestRecording,
                    recordingEnabled = pendingRecordingQuestionId == null &&
                            (uiState.audioState == AudioState.RECORDING || practiceVM.canStartRecording()),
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
                    onSuggestionDismiss = practiceVM::dismissSuggestions,
                    onPlaySuggestionAudioClick = practiceVM::playSuggestionAudio,
                    onStopSuggestionAudio = practiceVM::stopSuggestionAudio,
                    onGetNextSuggestionAudio = practiceVM::getSuggestionAudio,
                    onHistoryClick = onHistoryClick,
                    onSwitchPart = practiceVM::switchPart,
                    onSwitchPart3Index = practiceVM::switchPart3Index,
                    onLoadMoreQuestions = questionPager::loadMore
                )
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

private val PracticeUiState.recordingQuestionId: String?
    get() = if (part == 3) {
        selectedQuestion?.childPart3?.getOrNull(selectedPart3Index)?.id
    } else selectedQuestion?.id

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
