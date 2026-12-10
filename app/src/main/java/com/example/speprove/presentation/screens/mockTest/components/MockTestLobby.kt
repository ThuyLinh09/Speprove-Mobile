package com.example.speprove.presentation.screens.mockTest.components

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.speprove.presentation.screens.mockTest.AudioState
import com.example.speprove.presentation.screens.mockTest.MockTestLobbyUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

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
    onRetryVoices: () -> Unit = {}
) {

    val modeInfo = getMockTestModeInfo(type)
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var pendingStart by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val microphonePermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                if (pendingStart) onCreateSession() else onTestMicrophone()
            }
            permissionDenied = !granted
            pendingStart = false
        }

    val requestMicrophoneTest = {
        pendingStart = false
        permissionDenied = false
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            onTestMicrophone()
        } else {
            microphonePermissionLauncher.launch(
                Manifest.permission.RECORD_AUDIO
            )
        }
    }
    val requestStart = {
        permissionDenied = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onCreateSession()
        } else {
            pendingStart = true
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    Scaffold(
        topBar = {
            ToolBarComponent(title = "Sảnh thi thử")
        },
        containerColor = colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectedModeCard(
                modeInfo = modeInfo,
            )

            GeneralExamGuidelines()

            DeviceSetupCard(
                audioPlayerState = audioPlayerState,
                voices = uiState.voices,
                isLoadingVoices = uiState.isLoadingVoices || isCreatingSession,
                selectedVoiceId = uiState.selectedVoiceId,
                onVoiceSelected = onSelectedVoice,
                onTestSpeaker = onTestSpeaker,
                isMicTesting = uiState.audioState == AudioState.PLAYING_MIC_TEST,
                micLevel = micLevel,
                onTestMicrophone = requestMicrophoneTest,
                hasRecording = uiState.recordedAudio != null,
                onMyAudioClick = onMyAudioClick,
                onSeekTo = onSeekTo
            )

            if (permissionDenied) {
                Text(stringResource(R.string.error_permission_denied), color = colorScheme.error)
            }
            uiState.errorMessage?.let { message ->
                Text(message, color = colorScheme.error)
                if (uiState.voices.isEmpty() && !uiState.isLoadingVoices) {
                    TextButton(onClick = onRetryVoices) { Text(stringResource(R.string.retry)) }
                }
            }
            if (isCreatingSession) CircularProgressIndicator(modifier = Modifier.size(24.dp))
            AppButton(
                title = if (isCreatingSession) "Đang tạo phiên thi..." else "Bắt Đầu Thi",
                onClick = requestStart,
                onEnabled = !isCreatingSession && uiState.audioState != AudioState.PLAYING_MIC_TEST
            )
        }
    }
}

@Composable
private fun SelectedModeCard(
    modeInfo: MockTestModeInfo,
) {
    val colors = MaterialTheme.colorScheme

    val cardColor = colors.primaryContainer

    val contentColor = colors.onPrimaryContainer


    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = modeInfo.title,
                    color = contentColor,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            colors.primary.copy(
                                alpha = 0.12f
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Text(
                text = stringResource(modeInfo.descriptionRes),
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider(
                color = contentColor.copy(alpha = 0.16f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeInfoChip(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    text = modeInfo.duration,
                    contentColor = contentColor,
                    backgroundColor = contentColor.copy(alpha = 0.07f),
                    modifier = Modifier.weight(1f)
                )

                ModeInfoChip(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    text = modeInfo.questionInfo,
                    contentColor = contentColor,
                    backgroundColor = contentColor.copy(alpha = 0.07f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModeInfoChip(
    icon: @Composable () -> Unit,
    text: String,
    contentColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()

        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.bodySmall
        )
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
fun DeviceSetupCard(
    audioPlayerState: AudioPlayerState,
    voices: List<Voice>,
    isLoadingVoices: Boolean = false,
    selectedVoiceId: String?,
    onVoiceSelected: (String) -> Unit,
    onTestSpeaker: (String) -> Unit,

    isMicTesting: Boolean,
    micLevel: Float,
    onTestMicrophone: () -> Unit,

    hasRecording: Boolean,
    onMyAudioClick: () -> Unit,
    onSeekTo:(Int) -> Unit,

    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.mock_test_device_setup_title),
                color = colors.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.7f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val selectedVoice = voices.firstOrNull {
                    it.id == selectedVoiceId
                }
                DeviceActionButton(
                    icon = {
                        if (audioPlayerState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    },
                    onClick = {
                        selectedVoice
                            ?.sampleAudioUrl
                            ?.takeIf { it.isNotBlank() }
                            ?.let(onTestSpeaker)
                    }
                )

                VoiceDropdown(
                    voices = voices,
                    selectedVoiceId = selectedVoiceId,
                    isLoading = isLoadingVoices,
                    onVoiceSelected = onVoiceSelected,
                    modifier = Modifier.width(155.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DeviceActionButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (isMicTesting) {
                                Color(0xFFC58B70)
                            } else {
                                colors.primary
                            },
                            modifier = Modifier.size(30.dp)
                        )
                    },
                    onClick = onTestMicrophone
                )

                MicLevelMeter(
                    level = micLevel,
                    isActive = isMicTesting,
                    modifier = Modifier.weight(1f)
                )
            }

            if (hasRecording) {
                HorizontalDivider(
                    color = colors.outlineVariant.copy(alpha = 0.6f)
                )

                AudioPlayback(
                    currentPosition = audioPlayerState.currentPosition,
                    duration = audioPlayerState.duration,
                    isPlaying = audioPlayerState.isPlaying,
                    isLoading = audioPlayerState.isLoading,
                    onAudioClick = onMyAudioClick,
                    onSeekTo = onSeekTo
                )
            }
        }
    }
}

@Composable
private fun DeviceActionButton(
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.size(50.dp),
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = colors.primary.copy(alpha = 0.09f),
        contentColor = colors.primary
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}
@Composable
private fun VoiceDropdown(
    voices: List<Voice>,
    selectedVoiceId: String?,
    isLoading: Boolean,
    onVoiceSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    val selectedVoice = voices.firstOrNull {
        it.id == selectedVoiceId
    }

    val selectedLabel = selectedVoice?.displayName?: "Chọn giọng đọc"

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) { expanded = true },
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
                    .height(42.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isLoading) "Đang tải giọng đọc..." else selectedLabel,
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
                        contentDescription = "Chọn giọng đọc",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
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
                                contentDescription = "Đang chọn",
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
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val normalizedLevel = if (isActive) {
        level.coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedLevel by animateFloatAsState(
        targetValue = normalizedLevel,
        animationSpec = tween(durationMillis = 100),
        label = "mic-level"
    )

    val targetColor = when {
        !isActive ->
            Color(0xFFB8B8B8)

        normalizedLevel >= 0.9f ->
            Color(0xFFD87568)

        normalizedLevel >= 0.65f ->
            Color(0xFFD9A441)

        else ->
            Color(0xFFC58B70)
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
                MaterialTheme.colorScheme.surfaceContainerHighest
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MockTestLobbyPreview() {
    SpeproveTheme(darkTheme = false) {
//        MockTestLobby(
//            state = ,
//            type = SpeakingSessionType.FULL_TEST,
//            onCreateSession = {},
//            onTestSpeaker = {},
//            onTestMicrophone = {}
//        )
    }
}
