package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.voiceRoom.PinnedQuestion
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomAudioClip
import com.example.speprove.presentation.screens.voiceRoomDetail.RoomStudyState
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailTab
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailUiState

@Composable
internal fun BoxScope.PinnedQuestionSnackbar() {
    Snackbar(
        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(stringResource(R.string.voice_room_question_pin_notice))
    }
}

@Composable
internal fun VoiceRoomPinnedQuestion(
    state: VoiceRoomDetailUiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question = state.room?.pinnedQuestion ?: return
    val compact = state.selectedTab == VoiceRoomDetailTab.CHAT
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.voice_room_question_pinned_part, question.part)
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (compact) colors.surfaceBright else colors.primaryContainer
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (compact) Icon(Icons.Default.PushPin, title, Modifier.size(18.dp), tint = colors.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!compact) PinnedQuestionTitle(title)
                Text(question.content, maxLines = if (compact) 1 else 3, overflow = TextOverflow.Ellipsis,
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.voice_room_question_detail))
        }
    }
}

@Composable
private fun PinnedQuestionTitle(title: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Default.PushPin, null, Modifier.size(16.dp), tint = color)
        Text(title, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
internal fun PinnedQuestionCard(
    question: PinnedQuestion,
    study: RoomStudyState,
    onAudio: (RoomAudioClip) -> Unit,
    onOpen: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val clip = RoomAudioClip(question.questionId)
    val context = question.topicName ?: question.parentContent ?: question.category
    Surface(onClick = onOpen, shape = MaterialTheme.shapes.large, color = colors.primaryContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PinnedQuestionTitle(stringResource(R.string.voice_room_question_pinned_part, question.part), Modifier.weight(1f))
                RoomStudyAudioButton(clip, study, onAudio)
            }
            if (!context.isNullOrBlank()) Text(context, style = typography.bodySmall)
            Text(question.content, style = typography.bodyMedium)
            question.bulletPoints.forEach { Text("• $it", style = typography.bodySmall) }
            RoomStudyAudioError(clip, study)
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.voice_room_question_detail), style = typography.labelLarge, color = colors.primary)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.primary)
            }
        }
    }
}
