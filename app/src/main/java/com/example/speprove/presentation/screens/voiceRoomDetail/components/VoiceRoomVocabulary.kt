package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.vocabulary.SuggestionLabels
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomAudioClip
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState

@Composable
internal fun RoomVocabularyToggle(expanded: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(if (expanded) R.string.voice_room_vocabulary_expanded else R.string.voice_room_vocabulary_collapsed)
    Surface(
        modifier = Modifier.semantics { stateDescription = description },
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
        contentColor = colors.primary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.voice_room_vocabulary),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge
            )
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
        }
    }
}

internal fun LazyListScope.roomVocabularyItems(
    questionId: String,
    study: RoomStudyState,
    onRetry: () -> Unit,
    onAudio: (RoomAudioClip) -> Unit
) {
    when (val request = study.vocabularyRequest) {
        UiRequestState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        is UiRequestState.Error -> item {
            Text(stringResource(ErrorMessageProvider.get(request.exception)), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        UiRequestState.Success -> {
            if (study.vocabulary.isEmpty()) item {
                Text(stringResource(R.string.practice_suggestions_empty), style = MaterialTheme.typography.bodySmall)
            }
            items(study.vocabulary, key = { "word:$questionId:${it.id}" }) { word ->
                RoomVocabularyItem(questionId, word, study, onAudio)
            }
        }
        UiRequestState.Idle -> Unit
    }
}

@Composable
private fun RoomVocabularyItem(
    questionId: String,
    word: VocabularySuggestion,
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit
) {
    val clip = RoomAudioClip(questionId, word.id)
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = colors.surfaceContainer, contentColor = colors.onSurface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(word.text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                RoomStudyAudioButton(clip, study, onAudio, stringResource(R.string.voice_room_listen_word, word.text))
            }
            RoomStudyAudioError(clip, study)
            SuggestionLabels(word, study.voiceLocale)
            Text(word.meaning, style = MaterialTheme.typography.bodyMedium)
            if (word.example.isNotBlank()) {
                Text("“${word.example}”", style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant)
            }
        }
    }
}
