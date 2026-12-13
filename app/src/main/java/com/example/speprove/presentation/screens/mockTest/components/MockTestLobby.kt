package com.example.speprove.presentation.screens.mockTest.components

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.audio.AudioPlayback
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.models.MockTestModeInfo
import com.example.speprove.presentation.screens.mockTest.LobbyDeviceAction
import com.example.speprove.presentation.screens.mockTest.MOCK_TEST_MIC_TEST_SECONDS
import com.example.speprove.presentation.screens.mockTest.MockTestLobbyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import java.io.File

private enum class MicrophonePermissionAction {
    TEST_MICROPHONE,
    START_TEST
}

@Composable
fun MockTestLobby(
    uiState: MockTestLobbyUiState,
    audioPlayerState: AudioPlayerState,
    onMyAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    type: SpeakingSessionType,
    onSelectedVoice: (String) -> Unit,
    onCreateSession: () -> Unit,
    onTestSpeaker: (String) -> Unit = {},
    onTestMicrophone: () -> Unit = {},
    micLevel: Float,
    isCreatingSession: Boolean = false,
    isCheckingSession: Boolean = false,
    onRetryVoices: () -> Unit = {},
    modifier: Modifier = Modifier
) {

    val modeInfo = getMockTestModeInfo(type)
    val colorScheme = MaterialTheme.colorScheme
    val sampleUrl = uiState.voices.firstOrNull { it.id == uiState.selectedVoiceId }
        ?.sampleAudioUrl?.takeIf { it.isNotBlank() }
    val context = LocalContext.current
    var pendingPermissionAction by rememberSaveable {
        mutableStateOf<MicrophonePermissionAction?>(null)
    }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    fun runMicrophoneAction(action: MicrophonePermissionAction) {
        when (action) {
            MicrophonePermissionAction.TEST_MICROPHONE -> onTestMicrophone()
            MicrophonePermissionAction.START_TEST -> onCreateSession()
        }
    }

    val microphonePermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            val action = pendingPermissionAction ?: return@rememberLauncherForActivityResult
            pendingPermissionAction = null
            permissionDenied = !granted
            if (granted) runMicrophoneAction(action)
        }

    fun requestMicrophonePermission(action: MicrophonePermissionAction) {
        if (pendingPermissionAction != null) return
        permissionDenied = false
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            runMicrophoneAction(action)
        } else {
            pendingPermissionAction = action
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val requestMicrophoneTest = { requestMicrophonePermission(MicrophonePermissionAction.TEST_MICROPHONE) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SelectedModeCard(modeInfo = modeInfo)

        DeviceSetupCard(
            audioPlayerState = audioPlayerState,
            voices = uiState.voices,
            isLoadingVoices = uiState.isLoadingVoices,
            selectedVoiceId = uiState.selectedVoiceId,
            sampleUrl = sampleUrl,
            onVoiceSelected = onSelectedVoice,
            onTestSpeaker = onTestSpeaker,
            enabled = !isCreatingSession,
            isMicTesting = uiState.isMicTesting,
            micLevel = micLevel,
            onTestMicrophone = requestMicrophoneTest,
            recordingPath = uiState.recordedAudio?.absolutePath,
            onMyAudioClick = onMyAudioClick,
            onSeekTo = onSeekTo
        )

        if (permissionDenied) {
            Text(stringResource(R.string.error_permission_denied), color = colorScheme.error)
        }
        val deviceError = uiState.deviceError
        (deviceError?.message ?: uiState.voiceLoadingError)?.let { message ->
            Text(message, color = colorScheme.error)
            val retry: (() -> Unit)? = when (deviceError?.retryAction) {
                null -> onRetryVoices
                LobbyDeviceAction.TEST_MICROPHONE -> requestMicrophoneTest
                LobbyDeviceAction.PLAY_VOICE_SAMPLE ->
                    sampleUrl?.let { url -> { onTestSpeaker(url) } }
                LobbyDeviceAction.PLAY_RECORDING -> onMyAudioClick
            }
            if (retry != null) {
                TextButton(onClick = retry, enabled = !isCreatingSession && !uiState.isMicTesting) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
        GeneralExamGuidelines()

        if (isCreatingSession) CircularProgressIndicator(modifier = Modifier.size(24.dp))
        AppButton(
            title = when {
                isCheckingSession -> stringResource(R.string.mock_test_checking_session)
                isCreatingSession -> "Đang tạo phiên thi..."
                else -> "Bắt Đầu Thi"
            },
            onClick = { requestMicrophonePermission(MicrophonePermissionAction.START_TEST) },
            onEnabled = !isCreatingSession && !uiState.isMicTesting
        )
    }
}

@Composable
private fun SelectedModeCard(modeInfo: MockTestModeInfo) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceBright,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = modeInfo.partLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary
            )
            Text(text = modeInfo.title, style = MaterialTheme.typography.titleMedium)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModeDetail(
                    icon = Icons.Default.AccessTime,
                    text = stringResource(R.string.mock_selection_duration, modeInfo.durationMinutes)
                )
                ModeDetail(
                    icon = Icons.Default.Description,
                    text = stringResource(R.string.mock_selection_questions, modeInfo.questionCount)
                )
            }
        }
    }
}

@Composable
private fun ModeDetail(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GeneralExamGuidelines() {
    val colors = MaterialTheme.colorScheme
    val mockTestGuidelines = listOf(
        stringResource(R.string.mock_test_guideline_1),
        stringResource(R.string.mock_test_guideline_2),
        stringResource(R.string.mock_test_guideline_3),
        stringResource(R.string.mock_test_guideline_4),
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = colors.outlineVariant.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(21.dp)
                )

                Text(
                    text = stringResource(R.string.mock_test_guidelines_title),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            mockTestGuidelines.forEachIndexed { index, guideline ->
                GuidelineRow(
                    number = "%02d".format(index + 1),
                    text = guideline
                )
            }
        }
    }


}

@Composable
private fun GuidelineRow(
    number: String,
    text: String
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = number,
            color = colors.primary,
            style = MaterialTheme.typography.labelSmall,
        )

        Text(
            text = text,
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun DeviceSetupCard(
    audioPlayerState: AudioPlayerState,
    voices: List<Voice>,
    isLoadingVoices: Boolean,
    selectedVoiceId: String?,
    sampleUrl: String?,
    onVoiceSelected: (String) -> Unit,
    onTestSpeaker: (String) -> Unit,
    enabled: Boolean,
    isMicTesting: Boolean,
    micLevel: Float,
    onTestMicrophone: () -> Unit,
    recordingPath: String?,
    onMyAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isLoadingSample = sampleUrl != null && audioPlayerState.url == sampleUrl && audioPlayerState.isLoading
    val controlsEnabled = enabled && !isMicTesting

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = colors.outlineVariant.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.mock_test_device_setup_title),
                color = colors.onSurface,
                style = MaterialTheme.typography.titleMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mock_test_examiner_voice),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(
                        onClick = { sampleUrl?.let(onTestSpeaker) },
                        enabled = controlsEnabled && sampleUrl != null && !isLoadingSample
                    ) {
                        if (isLoadingSample) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.mock_test_listen_sample),
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                VoiceDropdown(
                    voices = voices,
                    selectedVoiceId = selectedVoiceId,
                    isLoading = isLoadingVoices,
                    enabled = controlsEnabled && voices.isNotEmpty(),
                    onVoiceSelected = onVoiceSelected,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mock_test_microphone),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = onTestMicrophone, enabled = controlsEnabled) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.mock_test_check_microphone),
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                if (isMicTesting) {
                    Text(
                        text = stringResource(R.string.mock_test_microphone_recording, MOCK_TEST_MIC_TEST_SECONDS),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    MicLevelMeter(level = micLevel, modifier = Modifier.fillMaxWidth())
                } else if (recordingPath != null) {
                    val recordingPlayer = audioPlayerState.takeIf { it.url == recordingPath }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceContainerHighest
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.mock_test_microphone_recording_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            AudioPlayback(
                                currentPosition = recordingPlayer?.currentPosition ?: 0,
                                duration = recordingPlayer?.duration ?: 0,
                                isPlaying = recordingPlayer?.isPlaying == true,
                                isLoading = recordingPlayer?.isLoading == true,
                                enabled = enabled,
                                onAudioClick = onMyAudioClick,
                                onSeekTo = onSeekTo
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceDropdown(
    voices: List<Voice>,
    selectedVoiceId: String?,
    isLoading: Boolean,
    enabled: Boolean,
    onVoiceSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    val selectedVoice = voices.firstOrNull {
        it.id == selectedVoiceId
    }

    val selectedLabel = selectedVoice?.displayName ?: stringResource(
        if (voices.isEmpty()) R.string.voice_empty else R.string.voice_selection_title
    )

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled && !isLoading) { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(
                1.dp,
                colors.outlineVariant.copy(alpha = 0.8f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isLoading) stringResource(R.string.mock_test_loading_voices) else selectedLabel,
                    modifier = Modifier.weight(1f),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded && enabled && !isLoading,
            onDismissRequest = { expanded = false }
        ) {
            voices.forEach { voice ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = voice.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        onVoiceSelected(voice.id)
                        expanded = false
                    },
                    trailingIcon = {
                        if (selectedVoiceId == voice.id) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.mock_test_voice_selected),
                                tint = colors.primary
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MicLevelMeter(
    level: Float,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val normalizedLevel = level.coerceIn(0f, 1f)

    val animatedLevel by animateFloatAsState(
        targetValue = normalizedLevel,
        animationSpec = tween(durationMillis = 100),
        label = "mic-level"
    )

    val targetColor = when {
        normalizedLevel >= 0.9f -> colors.error
        normalizedLevel >= 0.65f -> colors.tertiary
        else -> colors.primary
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 120),
        label = "mic-meter-color"
    )

    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(
                colors.surfaceContainerHighest
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedLevel)
                .clip(RoundedCornerShape(50))
                .background(animatedColor)
        )
    }
}

@Preview(name = "Mock test lobby - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(
    name = "Mock test lobby - Dark",
    widthDp = 393,
    heightDp = 780,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun MockTestLobbyPreview() {
    MockTestLobbyPreviewContent(isMicTesting = false)
}

@Preview(name = "Mock test lobby - Microphone check", widthDp = 393, heightDp = 780, showSystemUi = true)
@Composable
private fun MockTestLobbyMicCheckPreview() {
    MockTestLobbyPreviewContent(isMicTesting = true)
}

@Composable
private fun MockTestLobbyPreviewContent(isMicTesting: Boolean) {
    val voice = Voice(
        id = "preview-voice",
        name = "Emma",
        voiceCode = "preview",
        gender = 0,
        locale = "en-GB",
        sampleAudioUrl = "https://example.com/voice.mp3",
        isDefault = true
    )
    val recording = if (isMicTesting) null else File("/preview-recording.m4a")
    SpeproveTheme {
        Scaffold(
            topBar = {
                ToolBarComponent(
                    showBackButton = true,
                    title = stringResource(R.string.mock_test_lobby_title)
                )
            }
        ) { padding ->
            MockTestLobby(
                uiState = MockTestLobbyUiState(
                    voices = listOf(voice),
                    selectedVoiceId = voice.id,
                    isMicTesting = isMicTesting,
                    recordedAudio = recording
                ),
                audioPlayerState = AudioPlayerState(url = recording?.absolutePath, duration = 5_000),
                onMyAudioClick = {},
                onSeekTo = {},
                type = SpeakingSessionType.MOCK_PART_1,
                onSelectedVoice = {},
                onCreateSession = {},
                micLevel = if (isMicTesting) 0.5f else 0f,
                modifier = Modifier.padding(padding)
            )
        }
    }
}
