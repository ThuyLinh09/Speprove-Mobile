package com.example.speprove.presentation.screens.mockTest

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.example.speprove.R
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.components.audio.AudioRipple
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.common.components.RecordingBars
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.screens.mockTest.components.MockTestLobby
import com.example.speprove.presentation.common.UiRequestState

@Composable
fun MockTestScreen(
    part: SpeakingSessionType,
    onBackClick: () -> Unit,
    onPaymentClick: () -> Unit = {},
    sessionId: String? = null,
    mockTestVM: MockTestVM = hiltViewModel()
) {
    val uiState by mockTestVM.uiState.collectAsStateWithLifecycle()
    val lobbyUiState by mockTestVM.lobbyState.collectAsStateWithLifecycle()

    val audioPlayerState by mockTestVM.audioPlayerState.collectAsStateWithLifecycle()
    val micLevel by mockTestVM.micLevel.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val microphonePermission = Manifest.permission.RECORD_AUDIO
    fun hasMicrophonePermission() =
        ContextCompat.checkSelfPermission(context, microphonePermission) == PackageManager.PERMISSION_GRANTED

    var microphoneGranted by remember(context) { mutableStateOf(hasMicrophonePermission()) }
    var microphonePermissionRequested by rememberSaveable { mutableStateOf(false) }
    var microphonePermissionBlocked by rememberSaveable { mutableStateOf(false) }
    var retryRecordingAfterGrant by rememberSaveable { mutableStateOf(false) }
    val microphoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        microphonePermissionRequested = false
        microphoneGranted = granted
        microphonePermissionBlocked = !granted && activity?.let {
            !ActivityCompat.shouldShowRequestPermissionRationale(it, microphonePermission)
        } == true
        if (!granted) retryRecordingAfterGrant = false
    }
    val requestMicrophone = {
        if (!microphonePermissionRequested) {
            microphoneGranted = hasMicrophonePermission()
            val isSpeaking = uiState.phase == MockTestPhase.USER_SPEAKING
            retryRecordingAfterGrant = !microphoneGranted && isSpeaking
            when {
                microphoneGranted -> {
                    microphonePermissionBlocked = false
                    if (isSpeaking) mockTestVM.retryRecording()
                }
                microphonePermissionBlocked -> context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                )
                else -> {
                    microphonePermissionRequested = true
                    microphoneLauncher.launch(microphonePermission)
                }
            }
        }
    }
    val microphoneActionLabel = stringResource(
        if (microphonePermissionBlocked) R.string.mock_test_microphone_open_settings
        else R.string.mock_test_microphone_grant_permission
    )
    var recoverySessionId by rememberSaveable { mutableStateOf<String?>(null) }
    val sessionToResume = sessionId ?: recoverySessionId
    val enteringExistingSession = sessionToResume != null && uiState.phase == MockTestPhase.LOBBY
    val waitingForMicrophone = enteringExistingSession && !microphoneGranted
    val screenPhase = if (enteringExistingSession) MockTestPhase.FETCHING else uiState.phase
    val isCreatingSession = uiState.createSessionState == UiRequestState.Loading
    val sessionCreationRecovery = uiState.sessionCreationRecovery
    val goBack = {
        if (mockTestVM.uiState.value.createSessionState != UiRequestState.Loading) onBackClick()
    }

    BackHandler(enabled = uiState.phase == MockTestPhase.LOBBY || isCreatingSession, onBack = goBack)
    LifecycleResumeEffect(mockTestVM) {
        mockTestVM.onScreenResumed()
        microphoneGranted = hasMicrophonePermission()
        if (microphoneGranted) microphonePermissionBlocked = false
        onPauseOrDispose { mockTestVM.onScreenPaused() }
    }
    DisposableEffect(mockTestVM, activity) {
        onDispose {
            mockTestVM.stopWork(isChangingConfigurations = activity?.isChangingConfigurations == true)
        }
    }

    LaunchedEffect(mockTestVM, sessionToResume, part) {
        if (sessionToResume == null) {
            mockTestVM.getVoices()
            mockTestVM.checkPendingSessionOnLobbyEntry(part)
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

    Scaffold(
        topBar = {
            ToolBarComponent(
                showBackButton = waitingForMicrophone ||
                        (screenPhase == MockTestPhase.LOBBY && !isCreatingSession) ||
                        uiState.phase == MockTestPhase.DONE ||
                        (uiState.phase == MockTestPhase.USER_SPEAKING &&
                                uiState.answerExpired && uiState.pendingAudio == null) ||
                        (uiState.phase == MockTestPhase.FETCHING &&
                                (uiState.questionState is UiRequestState.Error || uiState.questionState == UiRequestState.Idle)),
                title = when (screenPhase) {
                    MockTestPhase.LOBBY -> stringResource(R.string.mock_test_lobby_title)
                    MockTestPhase.DONE -> "Hoàn thành bài thi"
                    else -> "${getMockTestModeInfo(part).partLabel} · Đang thi"
                },
                onBackPress = goBack,
            )
        }
    ) { padding ->
        when (screenPhase) {
            MockTestPhase.LOBBY -> MockTestLobby(
                uiState = lobbyUiState,
                audioPlayerState = audioPlayerState,
                onMyAudioClick = mockTestVM :: toggleRecordedAudio,
                onSeekTo = mockTestVM :: seekRecordedAudio,
                type = part,
                onSelectedVoice = mockTestVM :: selectVoice,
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
                    AppLoadingOverlay(message = "Đang tải câu hỏi...")
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (waitingForMicrophone) {
                            Text(stringResource(R.string.mock_test_microphone_permission_required))
                            TextButton(onClick = requestMicrophone, enabled = !microphonePermissionRequested) {
                                Text(microphoneActionLabel)
                            }
                        } else {
                            Text(uiState.errorMessage ?: "Phiên thi đang tạm dừng. Bạn có thể tiếp tục tải câu hỏi.")
                            TextButton(onClick = mockTestVM::fetchCurrentQuestion) {
                                Text(if (uiState.questionState is UiRequestState.Error) "Thử lại" else "Tiếp tục")
                            }
                        }
                    }
                }
            }

            MockTestPhase.EXAMINER_SPEAKING_INSTRUCTION -> {
                AudioStatusContent(
                    title = "Listen to the instructions",
                    description = "Listen carefully to the examiner.",
                    icon = Icons.Default.Description,
                    iconTint = MaterialTheme.colorScheme.primary,
                    animation = {
                        AudioRipple(
                            icon = Icons.Default.Description,
                            isAnimating = true
                        )
                    }
                )
            }

            MockTestPhase.EXAMINER_SPEAKING_QUESTION -> {
                AudioStatusContent(
                    title = "Listen to the question",
                    description = "Pay attention to the question.",
                    icon = Icons.Default.VolumeUp,
                    iconTint = MaterialTheme.colorScheme.primary,
                    animation = {
                        AudioRipple(
                            icon = Icons.Default.VolumeUp,
                            isAnimating = true
                        )
                    }
                )
            }

            MockTestPhase.PREP -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Thời gian chuẩn bị", style = MaterialTheme.typography.titleLarge)
                Countdown(uiState.remainingSeconds)
                QuestionCard(
                    question = uiState.question?.content.orEmpty(),
                    bullets = uiState.question?.bulletPoints.orEmpty()
                )
                NotePanel(
                    value = uiState.notes,
                    onValueChange = mockTestVM::setNotes,
                    enabled = true
                )
            }

            MockTestPhase.TRANSITION -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Chuẩn bị trả lời",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Countdown(uiState.remainingSeconds)
                }
            }

            MockTestPhase.USER_SPEAKING ->{
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (uiState.answerExpired) stringResource(R.string.mock_test_answer_time_expired)
                        else "Đang ghi âm câu trả lời",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Countdown(uiState.remainingSeconds)

                    QuestionCard(
                        question = uiState.question?.content.orEmpty(),
                        bullets = uiState.question?.bulletPoints.orEmpty()
                    )
                    NotePanel(
                        value = uiState.notes,
                        onValueChange = mockTestVM::setNotes,
                        enabled = !uiState.answerExpired
                    )

                    if (uiState.isRecording) RecordingBars()
                    else if (!uiState.answerExpired) {
                        TextButton(onClick = requestMicrophone, enabled = !microphonePermissionRequested) {
                            Text(if (microphoneGranted) "Ghi âm lại" else microphoneActionLabel)
                        }
                    }

                    if (!uiState.answerExpired || uiState.pendingAudio == null) {
                        Text(
                            text = if (uiState.answerExpired) stringResource(R.string.mock_test_answer_audio_unavailable)
                            else stringResource(R.string.mock_test_answer_minimum_time, MIN_MOCK_TEST_RECORDING_SECONDS),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = mockTestVM::stopAndSubmit,
                        enabled = if (uiState.answerExpired) {
                            uiState.pendingAudio != null
                        } else {
                            uiState.isRecording && uiState.elapsedSeconds >= MIN_MOCK_TEST_RECORDING_SECONDS
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (uiState.answerExpired) stringResource(R.string.mock_test_answer_submit)
                            else "Dừng và nộp câu trả lời"
                        )
                    }
                }
            }

            MockTestPhase.SUBMITTING -> {
                if (uiState.submitState == UiRequestState.Loading) {
                    AppLoadingOverlay(message = "Đang nộp câu trả lời...")
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bản ghi âm đang được giữ để gửi lại.")
                        TextButton(onClick = mockTestVM::resubmit) { Text("Thử nộp lại") }
                        if (!uiState.answerExpired) {
                            TextButton(onClick = mockTestVM::recordAgain) { Text("Ghi âm lại") }
                        }
                    }
                }
            }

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
                    "Hoàn thành bài thi!",
                    modifier = Modifier.padding(top = 18.dp),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "Câu trả lời của bạn đã được gửi.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                )
//                Button(onClick = onShowResult, modifier = Modifier.fillMaxWidth()) {
//                    Text("Xem kết quả")
//                }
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
                if (sessionCreationRecovery == SessionCreationRecovery.NoMatchingSession) {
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
            onDismiss = mockTestVM::dismissInsufficientBalance,
            onPayment = {
                mockTestVM.dismissInsufficientBalance()
                onPaymentClick()
            }
        )
    }

    uiState.errorMessage?.takeIf { uiState.phase != MockTestPhase.FETCHING }?.let { message ->
        val recordingError = uiState.phase == MockTestPhase.USER_SPEAKING
        AlertDialog(
            onDismissRequest = mockTestVM::dismissError,
            title = { Text("Không thể tiếp tục") },
            text = {
                Text(
                    if (recordingError && !microphoneGranted) {
                        stringResource(R.string.mock_test_microphone_permission_required)
                    } else message
                )
            },
            confirmButton = {
                TextButton(
                    onClick = if (recordingError) requestMicrophone else mockTestVM::retryCurrentAction,
                    enabled = !recordingError || !microphonePermissionRequested
                ) {
                    Text(
                        when {
                            !recordingError -> "Thử lại"
                            microphoneGranted -> "Ghi âm lại"
                            else -> microphoneActionLabel
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = mockTestVM::dismissError) { Text("Đóng") }
            }
        )
    }
    uiState.submitError?.let { message ->
        AlertDialog(
            onDismissRequest = { if (uiState.answerExpired) mockTestVM.dismissSubmitError() },
            title = { Text("Nộp câu trả lời thất bại") },
            text = { Text("$message\n\nBản ghi âm vẫn được giữ trên thiết bị.") },
            confirmButton = {
                TextButton(onClick = {
                    mockTestVM.resubmit()
                }) {
                    Text("Thử nộp lại")
                }
            },
            dismissButton = {
                if (uiState.answerExpired) {
                    TextButton(onClick = mockTestVM::dismissSubmitError) { Text("Đóng") }
                } else {
                    TextButton(onClick = mockTestVM::recordAgain) { Text("Ghi âm lại") }
                }
            }
        )
    }
}

@Composable
private fun Countdown(seconds: Int) {
    Text(
        text = "%02d:%02d".format(seconds / 60, seconds % 60),
        modifier = Modifier
            .padding(vertical = 8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 28.dp, vertical = 16.dp),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun QuestionCard(question: String, bullets: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("CUE CARD", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(question, style = MaterialTheme.typography.titleMedium)
            bullets.forEach { point -> Text("• $point", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun NotePanel(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Ghi chú") },
        placeholder = { Text("Ghi từ khóa và ý tưởng tại đây...") },
        minLines = 4
    )
}


@Composable
fun AudioStatusContent(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    animation: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (animation != null) {
            animation()
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.height(64.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
