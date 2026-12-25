package com.example.speprove.presentation.screens.practice.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.ui.theme.BottomSheetShape
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.launch

private val SuggestionCardHeight = 352.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionDialog(
    suggestions: List<VocabularySuggestion>,
    onDismiss: () -> Unit,
    onPlayAudio: (VocabularySuggestion) -> Unit,
    onStopAudio: () -> Unit,
    onGetNextAudio: (Int) -> Unit,
    voiceLocale: String? = null,
    audioStates: Map<String, UiRequestState> = emptyMap(),
    audioPlayerState: AudioPlayerState = AudioPlayerState()
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pagerState = rememberPagerState { if (suggestions.isEmpty()) 0 else suggestions.size + 1 }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                Modifier.padding(top = 10.dp, bottom = 2.dp).size(width = 36.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.outline, CircleShape)
            )
        }
    ) {
        SuggestionHeader(
            count = if (suggestions.isEmpty()) null
                else "${(pagerState.currentPage + 1).coerceAtMost(suggestions.size)}/${suggestions.size}",
            onClose = {
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            }
        )
        if (suggestions.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NodeIcon(Icons.Outlined.Info, size = 56.dp)
                Text(
                    stringResource(R.string.practice_suggestions_empty),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val stopAudio by rememberUpdatedState(onStopAudio)
            val getAudio by rememberUpdatedState(onGetNextAudio)
            LaunchedEffect(pagerState.currentPage) {
                stopAudio()
                getAudio(pagerState.currentPage)
                getAudio(pagerState.currentPage + 1)
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).height(SuggestionCardHeight),
                contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = 48.dp),
                pageSpacing = 12.dp,
                key = { suggestions.getOrNull(it)?.id ?: "restart" }
            ) { page ->
                val suggestion = suggestions.getOrNull(page)
                if (suggestion == null) {
                    RestartCard(
                        total = suggestions.size,
                        onClick = { scope.launch { pagerState.scrollToPage(0) } },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    SuggestionCard(
                        suggestion = suggestion,
                        voiceLocale = voiceLocale,
                        onPlayAudio = { onPlayAudio(suggestion) },
                        audioRequestState = audioStates[suggestion.id] ?: UiRequestState.Idle,
                        audioPlayerState = audioPlayerState,
                        onRetryAudio = { onGetNextAudio(page) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            SuggestionControls(
                canGoBack = pagerState.currentPage > 0,
                canGoNext = pagerState.currentPage < suggestions.size,
                onTurn = { step ->
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + step) }
                }
            )
        }
    }
}

@Composable
private fun SuggestionHeader(count: String?, onClose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = ScreenHorizontalPadding, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.practice_suggestion_title),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        if (count != null) {
            Text(count, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, stringResource(R.string.close), tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SuggestionControls(canGoBack: Boolean, canGoNext: Boolean, onTurn: (Int) -> Unit) {
    val size = Modifier.heightIn(min = 52.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = ScreenHorizontalPadding, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = { onTurn(-1) }, modifier = size.weight(1f), enabled = canGoBack, border = cardBorder(),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceBright,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
            Text(stringResource(R.string.practice_suggestion_previous))
        }
        Button(onClick = { onTurn(1) }, modifier = size.weight(1f), enabled = canGoNext) {
            Text(stringResource(R.string.practice_suggestion_next))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    }
}

@Preview(name = "Empty suggestions - Light", widthDp = 393, heightDp = 780, showSystemUi = true)
@Preview(name = "Empty suggestions - Dark", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptySuggestionsPreview() {
    SpeproveTheme {
        SuggestionDialog(
            suggestions = emptyList(),
            onDismiss = {},
            onPlayAudio = {},
            onStopAudio = {},
            onGetNextAudio = {}
        )
    }
}
