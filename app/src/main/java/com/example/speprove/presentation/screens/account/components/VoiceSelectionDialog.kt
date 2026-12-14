package com.example.speprove.presentation.screens.account.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.audio.AudioPlayButton
import com.example.speprove.presentation.screens.account.AccountUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

@Composable
internal fun VoiceSelectionDialog(
    state: AccountUiState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    loadSample: suspend (String) -> String
) {
    var voiceDraft by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedId = voiceDraft ?: state.selectedVoiceId
    val saving = state.voiceUpdateState == UiRequestState.Loading
    val player = remember { AudioPlayer() }
    val audio by player.state.collectAsStateWithLifecycle()
    var playbackFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var sampleJob by remember { mutableStateOf<Job?>(null) }
    var sampleId by remember { mutableStateOf<String?>(null) }
    var fetching by remember { mutableStateOf(false) }

    fun stopSample() {
        sampleJob?.cancel()
        sampleId = null
        fetching = false
        player.release()
    }

    fun playSample(voice: Voice) {
        if (saving) return
        stopSample()
        playbackFailed = false
        sampleId = voice.id
        fetching = true
        sampleJob = scope.launch {
            try {
                val url = voice.sampleAudioUrl.ifBlank { loadSample(voice.id) }
                ensureActive()
                fetching = false
                player.play(url)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                ensureActive()
                fetching = false
                player.release()
                playbackFailed = true
            }
        }
    }

    LifecycleStartEffect(player) {
        onStopOrDispose { stopSample() }
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !saving,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = stringResource(R.string.voice_selection_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider( color = MaterialTheme.colorScheme.outlineVariant )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.voice_selection_description),
                    style = MaterialTheme.typography.bodyMedium
                )
                when (val voiceState = state.voiceState) {
                    UiRequestState.Loading, UiRequestState.Idle -> {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                        }
                    }
                    is UiRequestState.Error -> {
                        Text(
                            stringResource(ErrorMessageProvider.get(voiceState.exception)),
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                    UiRequestState.Success -> {
                        if (state.voices.isEmpty()) Text(stringResource(R.string.voice_empty))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                                .heightIn(max = 360.dp).selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.voices, key = { it.id }) { voice ->
                                val active = sampleId == voice.id
                                val selected = selectedId == voice.id

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .selectable(
                                            selected = selected,
                                            enabled = !saving,
                                            role = Role.RadioButton,
                                            onClick = {
                                                voiceDraft = voice.id
                                                playSample(voice)
                                            }
                                        )
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = null
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = voice.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )

                                        Text(
                                            text = "${voice.locale} · ${
                                                stringResource(
                                                    if (voice.gender == 1) R.string.voice_gender_female
                                                    else R.string.voice_gender_male
                                                )
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (active && (fetching || audio.isLoading)) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        AudioPlayButton(
                                            isPlaying = active && audio.isPlaying,
                                            onClick = { playSample(voice) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (playbackFailed || audio.error) {
                    Text(stringResource(R.string.voice_playback_error), color = MaterialTheme.colorScheme.error)
                }
                val requestError = state.voiceUpdateState as? UiRequestState.Error
                if (requestError != null) {
                    Text(
                        text = stringResource(ErrorMessageProvider.get(requestError.exception)),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !saving,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Button(
                        enabled = !saving && state.voiceState == UiRequestState.Success &&
                            state.voices.any { it.id == selectedId },
                        onClick = {
                            stopSample()
                            onConfirm(selectedId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (saving) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (saving) stringResource(R.string.saving) else stringResource(R.string.save),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun VoiceSelectionPreview() {
    SpeproveTheme {
        VoiceSelectionDialog(
            state = AccountUiState(),
            onRetry = {},
            onDismiss = {},
            onConfirm = {},
            loadSample = { "" }
        )
    }
}
