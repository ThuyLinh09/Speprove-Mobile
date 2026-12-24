package com.example.speprove.presentation.screens.mockTest

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.presentation.common.components.audio.AudioRipple
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.RecordingBars
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.valley
import com.example.speprove.presentation.common.config.MIN_RECORDING_SECONDS
import com.example.speprove.presentation.common.utils.hasMicrophonePermission
import com.example.speprove.presentation.common.utils.isMicrophoneBlockedAfterDenial
import com.example.speprove.presentation.common.utils.openMicrophoneSettings
import com.example.speprove.presentation.common.utils.rememberMicrophonePermissionLauncher
import com.example.speprove.presentation.screens.mockTest.components.MockTestLobby
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.recordingRejection
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun MockTestScreen(
    part: SpeakingSessionType,
    onBackClick: () -> Unit,
    onPaymentClick: () -> Unit = {},
    onViewResult: (String) -> Unit,
    sessionId: String? = null,
    mockTestVM: MockTestVM = hiltViewModel(),
    onGuestLogin: (() -> Unit)? = null
) {
    val uiState by mockTestVM.uiState.collectAsStateWithLifecycle()
    val lobbyUiState by mockTestVM.lobbyState.collectAsStateWithLifecycle()
    val pricing by mockTestVM.pricing.state.collectAsStateWithLifecycle()
    val cost = pricing.prices?.mock?.get(part)

    val audioPlayerState by mockTestVM.audioPlayerState.collectAsStateWithLifecycle()
    val micLevel by mockTestVM.micLevel.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var microphoneGranted by remember(context) { mutableStateOf(context.hasMicrophonePermission()) }
    var microphonePermissionRequested by rememberSaveable { mutableStateOf(false) }
    var microphonePermissionBlocked by rememberSaveable { mutableStateOf(false) }
    var retryRecordingAfterGrant by rememberSaveable { mutableStateOf(false) }
    val launchMicrophonePermission = rememberMicrophonePermissionLauncher { granted ->
        microphonePermissionRequested = false
        microphoneGranted = granted
        microphonePermissionBlocked = !granted && activity.isMicrophoneBlockedAfterDenial()
        if (!granted) retryRecordingAfterGrant = false
    }
    val requestMicrophone = {
        if (!microphonePermissionRequested) {
            microphoneGranted = context.hasMicrophonePermission()
            val isSpeaking = uiState.phase == MockTestPhase.USER_SPEAKING
            retryRecordingAfterGrant = !microphoneGranted && isSpeaking
            when {
                microphoneGranted -> {
                    microphonePermissionBlocked = false
                    if (isSpeaking) mockTestVM.retryRecording()
                }
                microphonePermissionBlocked -> context.openMicrophoneSettings()
                else -> {
                    microphonePermissionRequested = true
                    launchMicrophonePermission()
                }
            }
        }
    }
    val microphoneActionLabel = stringResource(
        if (microphonePermissionBlocked) R.string.mock_test_microphone_open_settings
        else R.string.mock_test_microphone_grant_permission
    )
    val retryRecordingLabel = if (microphoneGranted) stringResource(R.string.record_again) else microphoneActionLabel
    val recordAgain: () -> Unit = if (microphoneGranted) mockTestVM::recordAgain else requestMicrophone
    var recoverySessionId by rememberSaveable { mutableStateOf<String?>(null) }
    val sessionToResume = sessionId ?: recoverySessionId
    val enteringExistingSession = sessionToResume != null && uiState.phase == MockTestPhase.LOBBY
    val waitingForMicrophone = enteringExistingSession && !microphoneGranted
    val screenPhase = if (enteringExistingSession) MockTestPhase.FETCHING else uiState.phase
    if (screenPhase == MockTestPhase.LOBBY) {
        LifecycleStartEffect(mockTestVM, part) {
            mockTestVM.pricing.load()
            onStopOrDispose { }
        }
    }
    val isCreatingSession = uiState.createSessionState == UiRequestState.Loading
    val sessionCreationRecovery = uiState.sessionCreationRecovery
    val rejection = uiState.submitState.recordingRejection
    val canRecordAgain = rejection != null || (!uiState.answerExpired && uiState.question != null)
    val canSubmitRecording = rejection == null && uiState.recordingStatus.canSubmit
    val recordingStatusMessage = rejection?.let { stringResource(ErrorMessageProvider.get(it)) } ?: stringResource(
        when (uiState.recordingStatus) {
            MockTestRecordingStatus.UNAVAILABLE -> R.string.mock_test_answer_audio_unavailable
            MockTestRecordingStatus.TEMPORARY -> R.string.mock_test_answer_recording_temporary
            MockTestRecordingStatus.SAVED -> R.string.mock_test_answer_recording_saved
            MockTestRecordingStatus.UPLOADED_AND_SAVED -> R.string.mock_test_answer_upload_saved
            MockTestRecordingStatus.UPLOADED -> R.string.mock_test_answer_recording_uploaded
        }
    )
    val goBack = {
        if (mockTestVM.uiState.value.createSessionState != UiRequestState.Loading) onBackClick()
    }

    BackHandler(enabled = uiState.phase == MockTestPhase.LOBBY || isCreatingSession, onBack = goBack)
    LifecycleResumeEffect(mockTestVM) {
        mockTestVM.onScreenResumed()
        microphoneGranted = context.hasMicrophonePermission()
        if (microphoneGranted) microphonePermissionBlocked = false
        onPauseOrDispose { mockTestVM.onScreenPaused() }
    }
    DisposableEffect(mockTestVM, activity) {
        onDispose {
            mockTestVM.stopWork(isChangingConfigurations = activity?.isChangingConfigurations == true)
        }
    }

    val failed = uiState.phase == MockTestPhase.FAILED
    LaunchedEffect(lifecycleOwner, mockTestVM, uiState.sessionId, failed) {
        val id = uiState.sessionId ?: return@LaunchedEffect
        if (failed) {
            lifecycleOwner.lifecycle.withResumed { onViewResult(id) }
        } else {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                mockTestVM.observeSession(id)
            }
        }
    }
    LaunchedEffect(mockTestVM, sessionToResume, part) {
        if (sessionToResume == null) {
            mockTestVM.getVoices()
            if (onGuestLogin == null) mockTestVM.checkPendingSessionOnLobbyEntry(part)
        }
    }
    LaunchedEffect(mockTestVM, sessionToResume, part, microphoneGranted) {
        if (sessionToResume != null && microphoneGranted) mockTestVM.resumeSession(sessionToResume, part)
    }
    LaunchedEffect(lifecycleOwner, mockTestVM, microphoneGranted, retryRecordingAfterGrant) {
        if (microphoneGranted && retryRecordingAfterGrant) {
            lifecycleOwner.lifecycle.withResumed {
                retryRecordingAfterGrant = false
                mockTestVM.retryRecording()
            }
        }
    }

    val onLand = screenPhase != MockTestPhase.LOBBY
    Scaffold(
        modifier = if (onLand) Modifier.valley() else Modifier,
        containerColor = if (onLand) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            val showBackButton = waitingForMicrophone ||
                (screenPhase == MockTestPhase.LOBBY && !isCreatingSession) ||
                uiState.phase == MockTestPhase.DONE ||
                (uiState.phase == MockTestPhase.USER_SPEAKING &&
                    uiState.answerExpired && !canSubmitRecording) ||
                (uiState.phase == MockTestPhase.SUBMITTING &&
                    uiState.submitState != UiRequestState.Loading && !canSubmitRecording && !canRecordAgain) ||
                (uiState.phase == MockTestPhase.FETCHING &&
                    (uiState.questionState is UiRequestState.Error || uiState.questionState == UiRequestState.Idle))
            ToolBarComponent(
                title = when (screenPhase) {
                    MockTestPhase.LOBBY -> stringResource(R.string.mock_test_lobby_title)
                    MockTestPhase.DONE -> stringResource(R.string.mock_test_done_title)
                    else -> stringResource(R.string.mock_selection_title)
                },
                onBackPress = if (showBackButton) goBack else null,
                hasScenery = !onLand
            )
        }
    ) { padding ->
        when (screenPhase) {
            MockTestPhase.LOBBY -> MockTestLobby(
                uiState = lobbyUiState,
                cost = cost,
                loadingPrice = pricing.loading,
                onRetryPricing = mockTestVM.pricing::load,
                audioPlayerState = audioPlayerState,
                onMyAudioClick = mockTestVM :: toggleRecordedAudio,
                onSeekTo = mockTestVM :: seekRecordedAudio,
                type = part,
                onSelectedVoice = mockTestVM :: selectVoice,
                onGuestLogin = onGuestLogin,
                onCreateSession = {
                    mockTestVM.createNewSession(part)
                },
                onTestMicrophone = mockTestVM :: onTestMicrophone,
                onTestSpeaker = mockTestVM :: onTestSpeaker,
                micLevel = micLevel,
                isCreatingSession = isCreatingSession,
                isCheckingSession = isCreatingSession && sessionCreationRecovery != null,
                onRetryVoices = mockTestVM::getVoices,
                modifier = Modifier.padding(padding)
            )

            MockTestPhase.FETCHING -> {
                if ((enteringExistingSession && microphoneGranted) ||
                    uiState.questionState == UiRequestState.Loading || uiState.questionState == UiRequestState.Success
                ) {
                    AppLoadingOverlay(message = stringResource(R.string.mock_test_question_loading))
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (waitingForMicrophone) {
                            Text(
                                stringResource(R.string.mock_test_microphone_permission_required),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = requestMicrophone, enabled = !microphonePermissionRequested) {
                                Text(microphoneActionLabel)
                            }
                        } else {
                            Text(
                                uiState.errorMessage ?: stringResource(R.string.mock_test_session_paused),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = mockTestVM::fetchCurrentQuestion) {
                                Text(stringResource(
                                    if (uiState.questionState is UiRequestState.Error) R.string.retry
                                    else R.string.mock_test_history_resume
                                ))
                            }
                        }
                    }
                }
            }

            MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION -> {
                ExaminerContent(
                    state = uiState,
                    title = stringResource(R.string.mock_test_listening_instruction),
                    description = stringResource(R.string.mock_test_listen_carefully),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    animation = {
                        AudioRipple(
                            icon = Icons.Default.Description,
                            isAnimating = true
                        )
                    }
                )
            }

            MockTestPhase.EXAMINER_SPEAKING_QUESTION -> {
                ExaminerContent(
                    state = uiState,
                    title = stringResource(R.string.mock_test_examiner_speaking),
                    description = stringResource(R.string.mock_test_listen_carefully),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    animation = {
                        AudioRipple(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            isAnimating = true,
                            iconSize = 48.dp
                        )
                    }
                )
            }

            MockTestPhase.PREP, MockTestPhase.TRANSITION, MockTestPhase.USER_SPEAKING -> MockTestAnswerBody(
                state = uiState,
                contentPadding = padding,
                onNotesChange = mockTestVM::setNotes,
                onReplayQuestion = mockTestVM::replayQuestion,
                onRetryRecording = requestMicrophone,
                retryEnabled = !microphonePermissionRequested,
                retryLabel = retryRecordingLabel,
                onSubmit = mockTestVM::stopAndSubmit
            )

            MockTestPhase.SUBMITTING -> {
                if (uiState.submitState == UiRequestState.Loading) {
                    AppLoadingOverlay(message = stringResource(R.string.mock_test_answer_submitting))
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            recordingStatusMessage,
                            color = if (rejection != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (canSubmitRecording) {
                            TextButton(onClick = mockTestVM::resubmit) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                        if (canRecordAgain) {
                            TextButton(onClick = recordAgain, enabled = !microphonePermissionRequested) {
                                Text(retryRecordingLabel)
                            }
                        }
                    }
                }
            }

            MockTestPhase.FAILED -> AppLoadingOverlay(message = stringResource(R.string.mock_test_result_loading))

            MockTestPhase.DONE -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(76.dp)
                )
                Text(
                    stringResource(R.string.mock_test_done_heading),
                    modifier = Modifier.padding(top = 18.dp),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    stringResource(R.string.mock_test_answer_sent),
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
                uiState.sessionId?.let { id ->
                    AppButton(
                        title = stringResource(R.string.mock_test_view_result),
                        onClick = { onViewResult(id) },
                        enabled = true
                    )
                }
            }
        }
    }

    if (!isCreatingSession && !enteringExistingSession && sessionCreationRecovery != null) {
        val checkAgain = { mockTestVM.checkActiveSessionAfterCreationError(part) }
        val message = when (sessionCreationRecovery) {
            SessionCreationRecovery.CheckAgain -> R.string.mock_test_session_check_failed
            SessionCreationRecovery.NoMatchingSession -> R.string.mock_test_session_not_found_after_creation
            is SessionCreationRecovery.Resume -> R.string.mock_test_session_available_after_creation
        }
        AlertDialog(
            onDismissRequest = goBack,
            title = { Text(stringResource(R.string.mock_test_session_creation_uncertain)) },
            text = { Text(stringResource(message)) },
            confirmButton = {
                when (sessionCreationRecovery) {
                    is SessionCreationRecovery.Resume -> TextButton(
                        onClick = { recoverySessionId = sessionCreationRecovery.sessionId }
                    ) {
                        Text(stringResource(R.string.mock_selection_continue))
                    }
                    SessionCreationRecovery.CheckAgain,
                    SessionCreationRecovery.NoMatchingSession -> TextButton(onClick = checkAgain) {
                        Text(stringResource(R.string.mock_test_check_session_again))
                    }
                }
            },
            dismissButton = {
                if (sessionCreationRecovery == SessionCreationRecovery.NoMatchingSession && cost != null) {
                    TextButton(onClick = { mockTestVM.retryCreatingSession(part) }) {
                        Text(stringResource(R.string.mock_test_create_another_session))
                    }
                } else {
                    TextButton(onClick = goBack) {
                        Text(stringResource(R.string.mock_test_back_to_selection))
                    }
                }
            }
        )
    }

    if (uiState.insufficientBalance) {
        InsufficientBalanceDialog(
            message = stringResource(R.string.mock_test_insufficient_balance),
            onDismiss = mockTestVM::dismissInsufficientBalance,
            onPayment = {
                mockTestVM.dismissInsufficientBalance()
                onPaymentClick()
            }
        )
    }

    uiState.errorMessage?.takeIf { uiState.phase != MockTestPhase.FETCHING }?.let { message ->
        val recordingError = uiState.phase == MockTestPhase.USER_SPEAKING
        val recordingTimeEnded = recordingError && uiState.answerExpired
        AlertDialog(
            onDismissRequest = mockTestVM::dismissError,
            title = { Text(stringResource(R.string.mock_test_cannot_continue)) },
            text = {
                Text(
                    if (recordingError && !recordingTimeEnded && !microphoneGranted) {
                        stringResource(R.string.mock_test_microphone_permission_required)
                    } else message
                )
            },
            confirmButton = {
                if (recordingTimeEnded) {
                    if (canSubmitRecording) {
                        TextButton(onClick = mockTestVM::stopAndSubmit) {
                            Text(stringResource(R.string.mock_test_submit_previous_recording))
                        }
                    }
                } else {
                    TextButton(
                        onClick = if (recordingError) requestMicrophone else mockTestVM::retryCurrentAction,
                        enabled = !recordingError || !microphonePermissionRequested
                    ) {
                        Text(if (recordingError) retryRecordingLabel else stringResource(R.string.retry))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = mockTestVM::dismissError) { Text(stringResource(R.string.close)) }
            }
        )
    }
    uiState.submitError?.let { message ->
        val title = stringResource(R.string.mock_test_answer_submit_failed)
        val unknownError = stringResource(R.string.error_unknown)
        val detail = message.takeUnless { it == title || it == unknownError }
        AlertDialog(
            onDismissRequest = { if (!canRecordAgain) mockTestVM.dismissSubmitError() },
            title = { Text(title) },
            text = {
                Text(if (canSubmitRecording && detail != null) "$detail\n\n$recordingStatusMessage" else recordingStatusMessage)
            },
            confirmButton = {
                if (canSubmitRecording) {
                    TextButton(onClick = mockTestVM::resubmit) {
                        Text(stringResource(R.string.retry))
                    }
                }
            },
            dismissButton = {
                if (!canRecordAgain) {
                    TextButton(onClick = mockTestVM::dismissSubmitError) { Text(stringResource(R.string.close)) }
                } else {
                    TextButton(onClick = recordAgain, enabled = !microphonePermissionRequested) {
                        Text(retryRecordingLabel)
                    }
                }
            }
        )
    }
}

@Composable
private fun MockTestAnswerBody(
    state: MockTestUiState,
    contentPadding: PaddingValues,
    onNotesChange: (String) -> Unit,
    onReplayQuestion: () -> Unit,
    onRetryRecording: () -> Unit,
    retryEnabled: Boolean,
    retryLabel: String,
    onSubmit: () -> Unit
) {
    val isAnswering = state.phase == MockTestPhase.USER_SPEAKING
    val isPart2 = state.question?.part == 2
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding).imePadding().padding(horizontal = ScreenHorizontalPadding)
    ) {
        ExamProgress(state)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            val viewportHeight = maxHeight
            val sectionSpacing = if (isPart2) 8.dp else 16.dp
            var contentHeight by remember { mutableStateOf(0.dp) }
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                verticalArrangement = if (isPart2) Arrangement.spacedBy(sectionSpacing)
                else Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.onSizeChanged { contentHeight = with(density) { it.height.toDp() } },
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(vertical = if (isPart2) 4.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when {
                                state.phase == MockTestPhase.PREP -> stringResource(R.string.mock_test_preparation_time)
                                state.phase == MockTestPhase.TRANSITION -> stringResource(R.string.mock_test_ready_to_answer)
                                state.answerExpired -> stringResource(R.string.mock_test_answer_time_expired)
                                state.isRecording -> stringResource(R.string.mock_test_recording_answer)
                                else -> stringResource(R.string.mock_test_recording_paused)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Countdown(state.remainingSeconds, compact = isPart2)
                        if (state.showReplay) {
                            ReplayQuestionButton(state, onReplayQuestion)
                        }
                        if (isAnswering && state.isRecording) {
                            RecordingBars()
                        }
                        if (isAnswering && !state.isRecording && !state.answerExpired) {
                            TextButton(onClick = onRetryRecording, enabled = retryEnabled) { Text(retryLabel) }
                        }
                    }

                    if (isPart2) {
                        QuestionCard(question = state.question.content, bullets = state.question.bulletPoints)
                    }
                }
                if (isPart2) {
                    NotePanel(
                        value = state.notes,
                        onValueChange = onNotesChange,
                        readOnly = state.answerExpired,
                        modifier = Modifier.heightIn(min = (viewportHeight - contentHeight - sectionSpacing).coerceAtLeast(0.dp))
                    )
                }
            }
        }

        if (isAnswering) {
            val canSubmitPrevious = !state.answerExpired && !state.isRecording && state.recordingStatus.canSubmit
            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)) {
                if (state.answerExpired && !state.recordingStatus.canSubmit) {
                    Text(
                        text = stringResource(R.string.mock_test_answer_audio_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (!state.answerExpired && state.isRecording &&
                        state.elapsedSeconds < MIN_RECORDING_SECONDS
                    ) {
                        Text(
                            text = stringResource(R.string.mock_test_answer_minimum_time, MIN_RECORDING_SECONDS),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppButton(
                        title = when {
                            state.answerExpired -> stringResource(R.string.mock_test_answer_submit)
                            canSubmitPrevious -> stringResource(R.string.mock_test_submit_previous_recording)
                            else -> stringResource(R.string.mock_test_stop_and_submit)
                        },
                        onClick = onSubmit,
                        enabled = state.answerExpired || canSubmitPrevious ||
                            (state.isRecording && state.elapsedSeconds >= MIN_RECORDING_SECONDS)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamProgress(state: MockTestUiState) {
    val response = state.response ?: return
    val index = response.questionIndex ?: return
    val total = response.totalQuestions ?: return
    if (index !in 0 until total) return

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            response.question?.part?.let { part ->
                Text(
                    text = stringResource(R.string.practice_question_part, part),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.mock_test_question_progress, index + 1, total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            trackColor = MaterialTheme.extendedColors.path.hillNear,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun ExaminerContent(
    state: MockTestUiState,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    animation: @Composable () -> Unit
) {
    Column(modifier = modifier.padding(horizontal = ScreenHorizontalPadding)) {
        ExamProgress(state)
        AudioStatusContent(
            title = title,
            description = description,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            animation = animation
        )
    }
}

@Composable
private fun ReplayQuestionButton(state: MockTestUiState, onReplay: () -> Unit) {
    val playing = state.replay == QuestionReplay.PLAYING
    OutlinedButton(
        onClick = onReplay,
        enabled = state.canReplay,
        modifier = Modifier.padding(top = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
    ) {
        if (playing) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Text(
            text = stringResource(if (playing) R.string.mock_test_replaying_question else R.string.mock_test_replay_question),
            modifier = Modifier.padding(start = 8.dp)
        )
    }
    if (state.replay == QuestionReplay.FAILED) {
        Text(
            text = stringResource(R.string.mock_test_replay_failed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Countdown(seconds: Int, compact: Boolean = false) {
    Text(
        text = "%02d:%02d".format(seconds / 60, seconds % 60),
        modifier = Modifier
            .padding(vertical = if (compact) 4.dp else 8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .border(cardBorder(), CircleShape)
            .padding(horizontal = 28.dp, vertical = if (compact) 8.dp else 16.dp),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun QuestionCard(question: String, bullets: List<String>) {
    val scrollState = rememberScrollState()
    val scrollbarColor = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceBright,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = cardBorder()
    ) {
        Box(modifier = Modifier.drawWithContent {
            drawContent()
            if (scrollState.maxValue > 0 && scrollState.viewportSize > 0) {
                val inset = 6.dp.toPx()
                val width = 3.dp.toPx()
                val trackHeight = (size.height - 2 * inset).coerceAtLeast(0f)
                val totalHeight = scrollState.viewportSize.toFloat() + scrollState.maxValue
                val thumbHeight = (trackHeight * scrollState.viewportSize / totalHeight)
                    .coerceIn(minOf(24.dp.toPx(), trackHeight), trackHeight)
                val thumbOffset = (trackHeight - thumbHeight) * scrollState.value / scrollState.maxValue
                drawRoundRect(
                    color = scrollbarColor.copy(alpha = 0.6f),
                    topLeft = Offset(size.width - inset - width, inset + thumbOffset),
                    size = Size(width, thumbHeight),
                    cornerRadius = CornerRadius(width / 2)
                )
            }
        }) {
            Column(
                modifier = Modifier.verticalScroll(scrollState)
                    .padding(start = 12.dp, top = 12.dp, end = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Cue card", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(question, style = MaterialTheme.typography.titleMedium)
                bullets.forEach { point -> Text("• $point", style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun NotePanel(
    value: String,
    onValueChange: (String) -> Unit,
    readOnly: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceBright
        ),
        label = { Text(stringResource(R.string.mock_test_notes)) },
        placeholder = { Text(stringResource(R.string.mock_test_notes_placeholder)) },
        minLines = 3
    )
}


@Composable
private fun AudioStatusContent(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    animation: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.extendedColors.path.leaf,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        animation()
    }
}

@Preview(name = "Replay question · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Replay question · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestReplayPreview() {
    MockTestAnswerPreview(part = 1, phase = MockTestPhase.TRANSITION)
}

@Preview(name = "Part 1 speaking · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Part 1 speaking · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestPart1Preview() {
    MockTestAnswerPreview(part = 1)
}

@Preview(name = "Part 2 preparation · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Part 2 preparation · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestPart2Preview() {
    MockTestAnswerPreview(part = 2, phase = MockTestPhase.PREP)
}

@Preview(name = "Part 2 long cue card · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Part 2 long cue card · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestPart2LongCueCardPreview() {
    MockTestAnswerPreview(part = 2, phase = MockTestPhase.PREP, longCueCard = true)
}

@Preview(name = "Part 2 speaking · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Part 2 speaking · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestPart2SpeakingPreview() {
    MockTestAnswerPreview(part = 2)
}

@Preview(name = "Part 3 speaking · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Part 3 speaking · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestPart3Preview() {
    MockTestAnswerPreview(part = 3)
}

@Preview(name = "Listening · Light", group = "Mock test", showSystemUi = true)
@Preview(name = "Listening · Dark", group = "Mock test", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestListeningPreview() {
    val dark = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    SpeproveTheme(darkTheme = dark) {
        Scaffold(
            modifier = Modifier.valley(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = { ToolBarComponent(stringResource(R.string.mock_selection_title), hasScenery = false) }
        ) { padding ->
            ExaminerContent(
                state = MockTestUiState(response = SpeakingSessionQuestion(false, null, 1, 12,
                    MockTestQuestion("preview", 1, "", emptyList(), null))),
                title = stringResource(R.string.mock_test_examiner_speaking),
                description = stringResource(R.string.mock_test_listen_carefully),
                modifier = Modifier.fillMaxSize().padding(padding),
                animation = { AudioRipple(icon = Icons.AutoMirrored.Filled.VolumeUp, isAnimating = true, iconSize = 48.dp) }
            )
        }
    }
}

@Composable
private fun MockTestAnswerPreview(
    part: Int,
    phase: MockTestPhase = MockTestPhase.USER_SPEAKING,
    longCueCard: Boolean = false
) {
    val dark = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val question = MockTestQuestion(
        id = "preview",
        part = part,
        content = if (part == 2) "Describe a place you enjoy visiting." else "What do you enjoy most about your hometown?",
        bulletPoints = if (part != 2) emptyList() else if (longCueCard) listOf(
            "Where this place is and how you first discovered it",
            "How often you visit and who you usually go with",
            "What you like to do when you spend time there",
            "Why this place is especially meaningful to you"
        ) else listOf("Where it is", "How often you go there", "Why you enjoy visiting it"),
        audioUrl = "preview"
    )
    SpeproveTheme(darkTheme = dark) {
        Scaffold(
            modifier = Modifier.valley(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = { ToolBarComponent(stringResource(R.string.mock_selection_title), hasScenery = false) }
        ) { padding ->
            MockTestAnswerBody(
                state = MockTestUiState(
                    phase = phase,
                    question = question,
                    response = SpeakingSessionQuestion(false, null, 1, 12, question),
                    remainingSeconds = when (phase) {
                        MockTestPhase.PREP -> 48
                        MockTestPhase.TRANSITION -> 3
                        else -> 24
                    },
                    elapsedSeconds = if (phase == MockTestPhase.USER_SPEAKING) 12 else 0,
                    isRecording = phase == MockTestPhase.USER_SPEAKING
                ),
                contentPadding = padding,
                onNotesChange = {},
                onReplayQuestion = {},
                onRetryRecording = {},
                retryEnabled = true,
                retryLabel = "Ghi âm lại",
                onSubmit = {}
            )
        }
    }
}
