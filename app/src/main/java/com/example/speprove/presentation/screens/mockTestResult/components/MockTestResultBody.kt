package com.example.speprove.presentation.screens.mockTestResult.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.domain.models.attempt.AssessmentIssue
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.models.attempt.AttemptSummary
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.attempt.AttemptWordAssessment
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.IssueCriterionEvaluation
import com.example.speprove.domain.models.attempt.SimpleCriterionEvaluation
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.attempt.AttemptAudioState
import com.example.speprove.presentation.common.components.attempt.AttemptDetailState
import com.example.speprove.presentation.common.components.attempt.AttemptCard
import com.example.speprove.presentation.common.components.attempt.AttemptStatusBadge
import com.example.speprove.presentation.common.components.attempt.CriteriaScores
import com.example.speprove.presentation.common.components.attempt.OverallBand
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.scenery
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultUiState
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors
import kotlin.math.floor

@Composable
internal fun MockTestResultTopBar(onBack: () -> Unit) {
    ToolBarComponent(title = stringResource(R.string.mock_test_result_title), onBackPress = onBack)
}

@Composable
fun MockTestResultBody(
    state: MockTestResultUiState,
    detailState: AttemptDetailState,
    audioState: AttemptAudioState,
    onAttemptItemClick: (String) -> Unit,
    onWordClick: (AttemptWordAssessment) -> Unit,
    onIssueClick: (AssessmentIssue) -> Unit,
    onAudioClick: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onReloadResult: () -> Unit,
    onRetryAttempt: (String) -> Unit,
    onAddWidget: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val session = state.session
        val result = state.gradedResult
        if (session == null || result == null) {
            ResultStatusContent(session, onReloadResult)
            return@Column
        }

        OverallResultCard(session)
        if (session.type?.isLevelTest == true) LevelTestNote(session, result)
        if (session.type == SpeakingSessionType.PLACEMENT && onAddWidget != null) {
            WidgetInvitation(onAddWidget)
        }
        CriteriaScoreSection(result)

        val parts = remember(session.attempts) {
            session.attempts.sortedWith(compareBy({ it.part }, { it.order })).groupBy { it.part }
        }
        val partScores = result.byPart.orEmpty().associateBy { it.part }
        if (parts.isNotEmpty()) {
            Text(
                stringResource(R.string.mock_test_result_details),
                style = MaterialTheme.typography.titleMedium
            )
        }
        (parts.keys + partScores.keys).sorted().forEach { part ->
            val attempts = parts[part].orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.practice_question_part, part), style = MaterialTheme.typography.titleSmall)
                        if (attempts.isNotEmpty()) {
                            Text(
                                stringResource(R.string.mock_selection_questions, attempts.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    partScores[part]?.let { OverallBand(it.overall) }
                }
                attempts.forEach { attempt ->
                    val expanded = detailState.expandedId == attempt.id
                    AttemptCard(
                        attempt = attempt,
                        detailAttempt = detailState.selectedAttempt,
                        isExpanded = expanded,
                        onClick = { onAttemptItemClick(attempt.id) },
                        onWordClick = onWordClick,
                        onIssueClick = onIssueClick,
                        audioPlayerState = audioState.recording,
                        onAudioClick = onAudioClick,
                        onSeekTo = onSeekTo,
                        detailState = detailState.request,
                        onRetryDetail = { onRetryAttempt(attempt.id) },
                        playbackErrorUrl = audioState.recordedPlaybackErrorUrl,
                        header = { QuestionHeader(attempt, expanded) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTestNote(session: SpeakingSession, result: SpeakingSessionResult) {
    val palette = MaterialTheme.extendedColors.path
    Surface(shape = MaterialTheme.shapes.large, color = palette.mint, contentColor = palette.leaf) {
        Column(Modifier.fillMaxWidth().padding(CardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (result.average ?: result.overall)?.let { average ->
                val from = (floor(average / BAND_STEP) * BAND_STEP).coerceAtMost(9 - BAND_STEP)
                Text(
                    stringResource(R.string.level_test_range, "${from.toBand()}–${(from + BAND_STEP).toBand()}"),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                stringResource(R.string.level_test_disclaimer, session.totalQuestions),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WidgetInvitation(onAdd: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(Modifier.fillMaxWidth().padding(CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painterResource(R.drawable.widget_preview),
                    contentDescription = null,
                    modifier = Modifier.width(124.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.widget_offer_title), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.widget_offer_short), style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onAdd, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.path_widget_add))
            }
        }
    }
}

@Composable
private fun OverallResultCard(session: SpeakingSession) {
    val score = session.result?.overall
    val mode = session.type?.let(::getMockTestModeInfo)
    val date = remember(session.finishedAt, session.startedAt) {
        (session.finishedAt ?: session.startedAt)?.takeIf { it.isNotBlank() }?.toDisplayDateTime()
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, contentColor = MaterialTheme.colorScheme.onSurface) {
        Row(
            modifier = Modifier.fillMaxWidth().scenery(blend = false).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceBright) {
                Column(
                    Modifier.size(108.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        score?.toBand() ?: "—",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        stringResource(R.string.mock_test_result_overall),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    mode?.partLabel ?: stringResource(R.string.attempt_status_unknown),
                    style = MaterialTheme.typography.titleMedium
                )
                if (session.result?.estimated == true) {
                    Text(stringResource(R.string.assessment_result_estimated), style = MaterialTheme.typography.bodySmall)
                }
                val total = session.totalQuestions.takeIf { it > 0 } ?: session.attempts.size
                if (total > 0) {
                    Text(
                        stringResource(R.string.mock_selection_questions, total),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    date ?: stringResource(R.string.mock_test_history_date_unknown),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.extendedColors.path.leaf
                )
            }
        }
    }
}

@Composable
private fun CriteriaScoreSection(result: SpeakingSessionResult) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceBright, border = cardBorder()) {
        Column(Modifier.fillMaxWidth().padding(CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.mock_test_result_criteria), style = MaterialTheme.typography.titleMedium)
            CriteriaScores(
                fluency = result.fluency,
                pronunciation = result.pronunciation,
                lexical = result.lexical,
                grammar = result.grammar
            )
        }
    }
}

@Composable
private fun QuestionHeader(attempt: Attempt, expanded: Boolean) {
    Column(Modifier.fillMaxWidth().padding(CardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.mock_test_result_question, attempt.order + 1),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (attempt.status == AttemptStatus.DONE) {
                OverallBand(attempt.summary?.overall)
            } else {
                AttemptStatusBadge(attempt.status)
            }
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val content = attempt.questionContent ?: attempt.summary?.transcriptPreview
        if (!content.isNullOrBlank()) {
            Text(
                content,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ResultStatusContent(session: SpeakingSession?, onReloadResult: () -> Unit) {
    val message = when {
        session?.status == SpeakingSessionStatus.FAILED -> R.string.mock_test_history_failed
        session?.refundedAt != null -> R.string.mock_test_history_refunded
        session?.status == SpeakingSessionStatus.PROCESSING -> R.string.mock_test_result_processing
        session?.status == SpeakingSessionStatus.IN_PROGRESS -> R.string.mock_test_history_in_progress
        session?.status == SpeakingSessionStatus.NOT_STARTED -> R.string.mock_test_history_not_started
        else -> R.string.mock_test_result_pending
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (session?.status == SpeakingSessionStatus.FAILED) {
            session.failures.forEach { failure ->
                val order = session.attempts.firstOrNull { it.id == failure.attemptId }?.order
                val reason = stringResource(ErrorMessageProvider.assessmentFailure(failure.code))
                Text(
                    text = if (order == null) reason else stringResource(R.string.mock_test_failure_question, order + 1, reason),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            if (session.refundedAt != null) {
                Text(stringResource(R.string.mock_test_history_refunded), style = MaterialTheme.typography.labelLarge)
            }
        } else if (session?.refundedAt == null) {
            TextButton(onClick = onReloadResult) {
                Text(stringResource(R.string.mock_test_check_session_again))
            }
        }
    }
}

@Preview(name = "Light", widthDp = 393, heightDp = 852)
@Preview(name = "Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Narrow", widthDp = 320, heightDp = 760, fontScale = 1.2f)
@Composable
private fun MockTestResultBodyPreview() {
    val session = remember { mockTestResultPreviewSession() }
    var expandedId by remember { mutableStateOf<String?>(null) }
    SpeproveTheme {
        Scaffold(topBar = { MockTestResultTopBar(onBack = {}) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                MockTestResultBody(
                    audioState = AttemptAudioState(),
                    state = MockTestResultUiState(
                        resultState = UiRequestState.Success,
                        session = session
                    ),
                    detailState = AttemptDetailState(
                        expandedId = expandedId,
                        selectedAttempt = session.attempts.firstOrNull { it.id == expandedId },
                        request = if (expandedId == null) UiRequestState.Idle else UiRequestState.Success
                    ),
                    onAttemptItemClick = { id -> expandedId = if (expandedId == id) null else id },
                    onWordClick = {},
                    onIssueClick = {},
                    onAudioClick = {},
                    onSeekTo = {},
                    onReloadResult = {},
                    onRetryAttempt = {}
                )
            }
        }
    }
}

@Preview(name = "Band test · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Band test · Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BandTestResultPreview() {
    val session = remember {
        mockTestResultPreviewSession().let {
            it.copy(type = SpeakingSessionType.PLACEMENT, attempts = it.attempts.drop(7).take(5), totalQuestions = 5)
        }
    }
    SpeproveTheme {
        Scaffold(topBar = { MockTestResultTopBar(onBack = {}) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                MockTestResultBody(
                    state = MockTestResultUiState(resultState = UiRequestState.Success, session = session),
                    detailState = AttemptDetailState(),
                    audioState = AttemptAudioState(),
                    onAttemptItemClick = {},
                    onWordClick = {},
                    onIssueClick = {},
                    onAudioClick = {},
                    onSeekTo = {},
                    onReloadResult = {},
                    onRetryAttempt = {},
                    onAddWidget = {}
                )
            }
        }
    }
}

private fun mockTestResultPreviewSession(): SpeakingSession {
    val questions = listOf(
        "Where is your hometown?" to
            "I grew up in Da Nang, a coastal city in central Vietnam. My family still lives near the river.",
        "What do you enjoy most about living in your hometown?" to
            "I love the quiet mornings. I can walk to the beach before the city wakes up.",
        "Has your hometown changed much since you were a child?" to
            "Yes, the small shops near my school have been replaced by hotels and cafés.",
        "Do you work or are you a student?" to
            "I study computer science and work part-time at a local bookstore.",
        "What do you like most about your studies?" to
            "I enjoy building apps because I can see people using something I made.",
        "Would you like to study abroad?" to
            "I would love to spend a semester abroad and meet students from different cultures.",
        "What do you usually do at weekends?" to
            "I usually cycle along the coast and have breakfast with my friends.",
        "Do you prefer to spend time alone or with friends?" to
            "I prefer seeing friends, especially after a long week of studying alone.",
        "How did you spend your weekends as a child?" to
            "My cousins and I used to fly kites in a field behind our house.",
        "Describe a place you visited that you would like to visit again." to
            "Last summer I visited Hoi An with my sister. We rented bikes and explored the villages outside town. " +
            "I would go back to spend more time there and learn how to make lanterns.",
        "Why do people enjoy travelling?" to
            "Travelling gives people a break from their routine and a chance to try something new.",
        "How does tourism affect local communities?" to
            "Tourism creates jobs, but it can also push up rents for local families.",
        "What makes a city attractive to visitors?" to
            "Good public transport helps visitors explore neighbourhoods beyond the main sights.",
        "How might tourism change in the future?" to
            "I think more people will take trains as they become more aware of their carbon footprint."
    )
    return SpeakingSession(
        id = "session",
        userId = "user",
        forecastId = "forecast",
        voiceId = null,
        type = SpeakingSessionType.FULL_TEST,
        status = SpeakingSessionStatus.COMPLETED,
        result = SpeakingSessionResult(
            overall = 6.5, fluency = 6.5, lexical = 7.0, grammar = 7.0, pronunciation = 5.5,
            byPart = listOf(
                SpeakingSessionResult.PartResult(1, 6.5),
                SpeakingSessionResult.PartResult(2, 7.0),
                SpeakingSessionResult.PartResult(3, 6.0)
            )
        ),
        startedAt = "2026-11-05T09:00:00Z",
        finishedAt = "2026-11-05T09:15:00Z",
        refundedAt = null,
        attempts = questions.mapIndexed { index, (prompt, answer) ->
            val scores = AttemptSummary(if (index == 1) 7.0 else 6.5, 6.5, 6.0, 7.0, 6.5)
            Attempt(
                id = index.toString(),
                part = when {
                    index < 9 -> 1
                    index == 9 -> 2
                    else -> 3
                },
                order = index,
                questionContent = prompt,
                audioUrl = null,
                status = AttemptStatus.DONE,
                summary = scores,
                createdAt = "",
                updatedAt = "",
                transcript = answer,
                evaluation = Evaluation(
                    fluency = SimpleCriterionEvaluation(
                        band = scores.fluency,
                        strengths = listOf("Trả lời trực tiếp và triển khai ý rõ ràng."),
                        limitations = listOf("Còn ngập ngừng khi chuyển ý."),
                        confidence = null
                    ),
                    pronunciation = SimpleCriterionEvaluation(
                        band = scores.pronunciation,
                        strengths = listOf("Các từ chính được nhấn rõ."),
                        limitations = listOf("Một số âm cuối chưa rõ khi nói nhanh."),
                        confidence = null
                    ),
                    lexical = IssueCriterionEvaluation(
                        band = scores.lexical,
                        issues = emptyList(),
                        strengths = listOf("Dùng từ cụ thể và đúng ngữ cảnh."),
                        limitations = listOf("Có thể dùng thêm cụm từ để diễn đạt ý chính xác hơn."),
                        confidence = null
                    ),
                    grammar = IssueCriterionEvaluation(
                        band = scores.grammar,
                        issues = emptyList(),
                        strengths = listOf("Dùng thì phù hợp với câu hỏi."),
                        limitations = listOf("Cấu trúc câu chưa đa dạng."),
                        confidence = null
                    ),
                    overall = scores.overall,
                    confidence = null,
                    alignmentConfidence = null
                ),
                fluencyMetrics = null,
                wordAssessments = null
            )
        }
    )
}
