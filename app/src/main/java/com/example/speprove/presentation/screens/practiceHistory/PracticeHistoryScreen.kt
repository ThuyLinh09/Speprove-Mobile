package com.example.speprove.presentation.screens.practiceHistory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AppLoadingOverlay
import com.example.speprove.presentation.screens.practiceHistory.components.IssueDetailPanel
import com.example.speprove.presentation.screens.practiceHistory.components.PracticeHistoryBody
import com.example.speprove.presentation.screens.practiceHistory.components.PronunciationDetailPanel

@Composable
fun PracticeHistoryScreen(
    forecastQuestionId: String,
    onBackClick: () -> Unit,
    practiceHistoryVM: PracticeHistoryVM = hiltViewModel()
) {
    val uiState by practiceHistoryVM.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(forecastQuestionId) {
        practiceHistoryVM.getListAttempt(forecastQuestionId)
    }

    var selectedPronunciation by remember {
        mutableStateOf<AttemptWordAssessment?>(null)
    }

    var selectedIssue by remember {
        mutableStateOf<AssessmentIssue?>(null)
    }
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }

                Text(
                    text = "Speaking History",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ){

            PracticeHistoryBody(
                state = uiState,
                onAttemptItemClick = practiceHistoryVM :: expandItem,
                onWordClick = { assessment ->
                    selectedPronunciation = assessment
                },
                onIssueClick = {issue ->
                    selectedIssue = issue
                },
                onAudioClick = practiceHistoryVM :: toggleRecordedAudio,
                onSeekTo = practiceHistoryVM :: seekRecordedAudio,
            )
            if(uiState.practiceHistoryState == UiRequestState.Loading){
                AppLoadingOverlay()
            }

            AnimatedVisibility(
                visible = selectedPronunciation != null,
                enter = slideInVertically(
                    initialOffsetY = { it }
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it }
                ) + fadeOut()
            ) {
                selectedPronunciation?.let { assessment ->
                    PronunciationDetailPanel(
                        assessment = assessment,
                        onDismiss = {
                            selectedPronunciation = null
                        },
                        onPlayExpectedAudio = practiceHistoryVM :: playExpectedAudio,
                        onPlaySpokenAudio = practiceHistoryVM :: playSpokenAudio
                    )
                    practiceHistoryVM.getWordAudio(uiState.selectedAttempt!!.id, assessment.wordIndex)

                }
            }

            AnimatedVisibility(
                visible = selectedIssue != null,
                enter = slideInVertically(
                    initialOffsetY = { it }
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it }
                ) + fadeOut()
            ) {
                selectedIssue?.let { issue ->
                    IssueDetailPanel(
                        issue = issue,
                        onDismiss = {
                            selectedIssue = null
                        }
                    )
                }
            }
        }
    }
}