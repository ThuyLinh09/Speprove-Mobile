package com.example.speprove.presentation.screens.account.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.utils.playVoiceSample
import com.example.speprove.presentation.screens.account.AccountUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun VoiceSelectionDialog(
    state: AccountUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onConfirm: (String) -> Unit,
    loadSample: suspend (String) -> String
) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedId = draft?.takeIf { id -> state.voices.any { it.id == id } } ?: state.selectedVoiceId
    val saving = state.voiceUpdateState == UiRequestState.Loading
    val player = remember { AudioPlayer() }
    var playing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var sampleJob by remember { mutableStateOf<Job?>(null) }
    var sampleId by remember { mutableStateOf<String?>(null) }
    var failedId by remember { mutableStateOf<String?>(null) }

    fun stopSample() {
        sampleJob?.cancel()
        playing = false
        sampleId = null
        player.release()
    }

    fun toggleSample(id: String) {
        val stop = sampleId == id
        stopSample()
        failedId = null
        if (stop) return
        sampleId = id
        sampleJob = scope.launch {
            val success = player.playVoiceSample({ loadSample(id) }) { playing = true }
            if (!success) failedId = id
            sampleId = null
            playing = false
            player.release()
        }
    }

    LifecycleResumeEffect(player) {
        onPauseOrDispose { stopSample() }
    }

    AccountFormDialog(saving, onDismiss) {
        VoiceSelectionBody(
            state = state,
            selectedId = selectedId,
            sampleId = sampleId,
            playing = playing,
            failedId = failedId,
            onRetry = onRetry,
            onSelect = { id ->
                if (sampleId != id) stopSample()
                failedId = null
                draft = id
                onClearError()
            },
            onSample = ::toggleSample,
            onDismiss = onDismiss,
            onSave = {
                stopSample()
                onConfirm(selectedId)
            }
        )
    }
}

@Composable
private fun VoiceSelectionBody(
    state: AccountUiState,
    selectedId: String,
    sampleId: String?,
    playing: Boolean,
    failedId: String?,
    onRetry: () -> Unit,
    onSelect: (String) -> Unit,
    onSample: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val saving = state.voiceUpdateState == UiRequestState.Loading
    val voiceState = state.voiceState
    val colors = MaterialTheme.colorScheme
    AccountFormBody(
        title = stringResource(R.string.voice_selection_title),
        saving = saving,
        canSave = voiceState == UiRequestState.Success && selectedId != state.account?.selectedVoiceId &&
            state.voices.any { it.id == selectedId },
        error = (state.voiceUpdateState as? UiRequestState.Error)?.exception,
        onDismiss = onDismiss,
        onSave = onSave
    ) {
        when {
            voiceState == UiRequestState.Loading -> Box(Modifier.fillMaxWidth(), Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
            voiceState is UiRequestState.Error || state.voices.isEmpty() -> {
                Text(
                    if (voiceState is UiRequestState.Error) stringResource(ErrorMessageProvider.get(voiceState.exception))
                    else stringResource(R.string.voice_empty),
                    color = if (voiceState is UiRequestState.Error) colors.error else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            else -> {
                Text(
                    stringResource(R.string.voice_selection_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.voices.forEach { voice ->
                        val selected = voice.id == selectedId
                        val active = voice.id == sampleId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .selectable(selected, !saving, Role.RadioButton) { onSelect(voice.id) }
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = selected, onClick = null, enabled = !saving)
                                Column(Modifier.weight(1f)) {
                                    Text(voice.name, style = MaterialTheme.typography.titleMedium)
                                    val gender = if (voice.gender == 1) R.string.voice_gender_female else R.string.voice_gender_male
                                    Text(
                                        listOf(voice.locale, stringResource(gender)).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onSample(voice.id) }, enabled = !saving) {
                                    if (active && !playing) {
                                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            if (active) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            stringResource(if (active) R.string.voice_stop_sample else R.string.voice_play_sample, voice.name),
                                            tint = colors.primary
                                        )
                                    }
                                }
                            }
                        }
                        if (voice.id == failedId) {
                            Text(stringResource(R.string.voice_playback_error), color = colors.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Voice selection - Light", showBackground = true, widthDp = 336)
@Preview(name = "Voice selection - Dark", showBackground = true, widthDp = 336, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoiceSelectionPreview() {
    SpeproveTheme {
        VoiceSelectionBody(
            state = AccountUiState(
                voices = listOf(
                    Voice("1", "Emma", 1, "en-US", true),
                    Voice("2", "James", 0, "en-GB", false),
                    Voice("3", "Olivia", 1, "en-AU", false)
                ),
                voiceState = UiRequestState.Success
            ),
            selectedId = "2",
            sampleId = "1",
            playing = true,
            failedId = null,
            onRetry = {},
            onSelect = {},
            onSample = {},
            onDismiss = {},
            onSave = {}
        )
    }
}
