package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.vocabulary.SuggestionLabels
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun SuggestionCard(
    suggestion: VocabularySuggestion,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier,
    voiceLocale: String? = null,
    audioRequestState: UiRequestState = UiRequestState.Idle,
    audioPlayerState: AudioPlayerState = AudioPlayerState(),
    onRetryAudio: () -> Unit = {}
) {
    val scrollState = key(suggestion.id) { rememberScrollState() }
    val isCurrentAudio = !suggestion.audioUrl.isNullOrBlank() && suggestion.audioUrl == audioPlayerState.url
    val isAudioLoading = audioRequestState == UiRequestState.Loading || (isCurrentAudio && audioPlayerState.isLoading)
    val requestError = audioRequestState as? UiRequestState.Error
    val playbackFailed = isCurrentAudio && audioPlayerState.error
    val hasAudioError = requestError != null || playbackFailed
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        contentColor = colors.onSurface,
        border = cardBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.padding(bottom = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = suggestion.text,
                        modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (isAudioLoading) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    } else {
                        FilledIconButton(
                            onClick = if (hasAudioError && suggestion.audioUrl.isNullOrBlank()) onRetryAudio else onPlayAudio,
                            enabled = hasAudioError || (!suggestion.audioUrl.isNullOrBlank() && !(isCurrentAudio && audioPlayerState.isPlaying)),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = if (hasAudioError) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(if (hasAudioError) R.string.retry else R.string.pronunciation)
                            )
                        }
                    }
                }
                if (hasAudioError) {
                    Text(
                        text = if (requestError != null) {
                            stringResource(ErrorMessageProvider.get(requestError.exception))
                        } else {
                            stringResource(R.string.practice_audio_playback_error)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
                SuggestionLabels(suggestion, voiceLocale)
                Text(suggestion.meaning, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.bodyLarge)
            }
            if (suggestion.example.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = colors.secondaryContainer,
                    contentColor = colors.onSurface
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            stringResource(R.string.practice_suggestion_example),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            highlightWord(suggestion.example, suggestion.text, colors.primary),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

private fun highlightWord(example: String, word: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(example)
    val pattern = Regex("\\b${Regex.escape(word.trim())}(s|es|d|ed|ing)?\\b", RegexOption.IGNORE_CASE)
    pattern.findAll(example).forEach {
        addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1)
    }
}

@Preview(name = "Suggestion card - Light", widthDp = 340, heightDp = 460, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Suggestion card - Dark", widthDp = 340, heightDp = 460, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SuggestionCardPreview() {
    val suggestion = VocabularySuggestion(
        "1",
        "123",
        "document",
        VocabularySuggestionKind.NOUN,
        "tài liệu",
        "I keep a copy of every important document.",
        VocabularySuggestionLevel.BASIC,
        ipaUs = "/ˈdɑː.kjə.mənt/",
        ipaUk = "/ˈdɒk.jə.mənt/",
        cefr = "A2"
    )
    SpeproveTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SuggestionCard(suggestion, onPlayAudio = {}, modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
fun RestartCard(
    total: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = cardBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            NodeIcon(Icons.Default.RestartAlt, size = 64.dp)
            Text(
                stringResource(R.string.practice_suggestion_done, total),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            OutlinedButton(onClick = onClick, border = cardBorder()) {
                Text(stringResource(R.string.practice_suggestion_restart))
            }
        }
    }
}
