package com.example.speprove.presentation.screens.mockTest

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.components.audio.AudioRipple
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.common.components.RecordingBars
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.InsufficientBalanceDialog
import com.example.speprove.presentation.screens.mockTest.components.MockTestLobby
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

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
    DisposableEffect(Unit) {
        onDispose { mockTestVM.stopWork() }
    }

    LaunchedEffect(sessionId) {
        if (sessionId != null) mockTestVM.resumeSession(sessionId)
        else mockTestVM.getVoices()
    }

    Scaffold(
        topBar = {
            Column {
                ToolBarComponent(
                    showBackButton = uiState.phase == MockTestPhase.LOBBY ||
                            uiState.phase == MockTestPhase.DONE ||
                            (uiState.phase == MockTestPhase.FETCHING &&
                                    (uiState.questionState is UiRequestState.Error || uiState.questionState == UiRequestState.Idle)),
                    title = when (uiState.phase) {
                        MockTestPhase.LOBBY -> "Sảnh Thi Thử · ${getMockTestModeInfo(part).partLabel}"
                        MockTestPhase.DONE -> "Hoàn thành bài thi"
                        else -> "${getMockTestModeInfo(part).partLabel} · Đang thi"
                    },
                    onBackPress = onBackClick,
                )
//                state.response?.takeIf { !it.isFinished && it.totalQuestions > 0 }?.let { response ->
//                    Text(
//                        "Câu ${response.questionIndex} / ${response.totalQuestions}",
//                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
//                        textAlign = TextAlign.End,
//                        style = MaterialTheme.typography.labelMedium
//                    )
//                    LinearProgressIndicator(
//                        progress = {
//                            (response.questionIndex.toFloat() / response.totalQuestions)
//                                .coerceIn(0f, 1f)
//                        },
//                        modifier = Modifier.fillMaxWidth()
//                    )
//                }
            }
        }
    ) { padding ->
        when (uiState.phase) {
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
                isCreatingSession = uiState.createSessionState == UiRequestState.Loading,
                onRetryVoices = mockTestVM::getVoices
            )

            MockTestPhase.FETCHING -> {
                if (uiState.questionState == UiRequestState.Loading || uiState.questionState == UiRequestState.Success) {
                    AppLoadingOverlay(message = "Đang tải câu hỏi...")
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(uiState.errorMessage ?: "Phiên thi đang tạm dừng. Bạn có thể tiếp tục tải câu hỏi.")
                        TextButton(onClick = mockTestVM::fetchCurrentQuestion) {
                            Text(if (uiState.questionState is UiRequestState.Error) "Thử lại" else "Tiếp tục")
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
                        text = "Đang ghi âm câu trả lời",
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
                        enabled = true
                    )

                    if (uiState.isRecording) RecordingBars()
                    else TextButton(onClick = mockTestVM::retryRecording) { Text("Ghi âm lại") }

                    Text(
                        text = "Thời gian tối thiểu: 10 giây",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            mockTestVM.stopAndSubmit()
                        },
                        enabled = uiState.isRecording &&
                                uiState.elapsedSeconds >= 10,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Dừng và nộp câu trả lời")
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
                        TextButton(onClick = mockTestVM::recordAgain) { Text("Ghi âm lại") }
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
        AlertDialog(
            onDismissRequest = mockTestVM::dismissError,
            title = { Text("Không thể tiếp tục") },
            text = { Text(message) },
            confirmButton = {
                TextButton(
                    onClick = mockTestVM::retryCurrentAction
                ) {
                    Text(
                        if (uiState.phase == MockTestPhase.USER_SPEAKING) "Ghi âm lại"
                        else "Thử lại"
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
            onDismissRequest = {},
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
                TextButton(onClick = mockTestVM::recordAgain) { Text("Ghi âm lại") }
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

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun MockTestScreenPreview() {
    SpeproveTheme() {
//        AudioWaveIndicator()
    }
}
