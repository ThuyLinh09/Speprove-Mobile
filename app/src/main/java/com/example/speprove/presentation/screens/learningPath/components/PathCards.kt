package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LevelSource
import com.example.speprove.domain.models.learningPath.LevelTest
import com.example.speprove.domain.models.learningPath.LevelTestState
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathWeek
import com.example.speprove.domain.models.learningPath.StudyDayState
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.utils.dayInSentence
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.toFullDate
import com.example.speprove.presentation.common.utils.todayIso
import com.example.speprove.presentation.common.utils.weekdayName
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
private fun Notice(title: String, message: String, action: String, enabled: Boolean = true, onAction: () -> Unit) {
    val palette = MaterialTheme.extendedColors.path
    PathCard(color = palette.notice, contentColor = palette.onNotice, border = null) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(message, style = MaterialTheme.typography.bodySmall)
        Button(onAction, enabled = enabled) { Text(action) }
    }
}

@Composable
internal fun PathNotices(
    path: LearningPath,
    isBusy: Boolean,
    onAdjust: (Double?) -> Unit,
    onOpenTest: () -> Unit,
    onOpenTestResult: (String) -> Unit
) {
    val target = path.goal?.targetBand?.toBand().orEmpty()
    if (path.stage == PathStage.PAUSED) {
        Notice(
            stringResource(R.string.path_paused_title),
            stringResource(R.string.path_paused_message),
            stringResource(R.string.path_paused_action)
        ) { onAdjust(null) }
    }
    if (path.stage == PathStage.COMPLETED) {
        Notice(
            stringResource(R.string.path_completed_title, target),
            stringResource(R.string.path_completed_message),
            stringResource(R.string.path_completed_action)
        ) { onAdjust(null) }
    }
    path.tight?.let { tight ->
        Notice(
            stringResource(R.string.path_tight_title),
            tight.reachableBand?.let { stringResource(R.string.path_tight_reachable, it.toBand()) }
                ?: stringResource(R.string.path_tight_none),
            stringResource(R.string.path_goal_adjust)
        ) { onAdjust(null) }
    }
    path.test?.takeIf { it.kind == SpeakingSessionType.MILESTONE || it.state != LevelTestState.AVAILABLE }?.let { test ->
        Notice(
            getMockTestModeInfo(test.kind).partLabel,
            stringResource(when (test.state) {
                LevelTestState.AVAILABLE -> R.string.level_test_available
                LevelTestState.IN_PROGRESS -> R.string.level_test_in_progress
                LevelTestState.SCORING -> R.string.level_test_scoring
                LevelTestState.FAILED -> R.string.level_test_failed
                LevelTestState.SILENT -> R.string.level_test_silent
            }),
            test.actionLabel(stringResource(R.string.level_test_start)),
            enabled = !isBusy
        ) { test.open(onOpenTest, onOpenTestResult) }
    }
    val level = path.level
    if (path.suggestedBand != null && level != null) {
        Notice(
            stringResource(R.string.path_hint_title, path.suggestedBand.toBand()),
            stringResource(R.string.path_hint_message, level.overall.toBand()),
            stringResource(R.string.path_hint_action, path.suggestedBand.toBand())
        ) { onAdjust(path.suggestedBand) }
    }
}

@Composable
internal fun LevelTest.actionLabel(startLabel: String): String = when (state) {
    LevelTestState.AVAILABLE -> startLabel
    LevelTestState.IN_PROGRESS -> stringResource(R.string.level_test_continue)
    LevelTestState.SCORING -> stringResource(R.string.level_test_scoring_open)
    LevelTestState.FAILED, LevelTestState.SILENT -> stringResource(R.string.level_test_repeat)
}

internal fun LevelTest.open(onOpenTest: () -> Unit, onOpenResult: (String) -> Unit) {
    if (state == LevelTestState.SCORING && mockTestId != null) onOpenResult(mockTestId) else onOpenTest()
}

@Composable
internal fun WeekCard(week: PathWeek, nextOrder: Int?) {
    val resources = LocalResources.current
    val colors = MaterialTheme.colorScheme
    val today = todayIso()
    PathCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.path_week_title),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                stringResource(R.string.path_week_count, week.sessionsDone, week.sessionsPlanned),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        // Four days on a row leave room for the names of the days
        week.days.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { day ->
                    val isDone = day.state == StudyDayState.DONE
                    val isNext = day.state == StudyDayState.NEXT
                    Surface(
                        Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isDone) colors.primaryContainer else colors.surfaceBright,
                        contentColor = if (isDone) colors.onPrimaryContainer else colors.onSurface,
                        border = when {
                            isDone -> null
                            isNext -> BorderStroke(2.dp, colors.primary)
                            else -> BorderStroke(1.dp, colors.outlineVariant)
                        }
                    ) {
                        Column(
                            Modifier.padding(horizontal = 2.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                day.date.weekdayName(resources),
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Text(
                                stringResource(when {
                                    isDone -> R.string.path_day_done
                                    day.date == today -> R.string.path_today
                                    day.date < today -> R.string.path_day_waiting
                                    else -> R.string.path_day_ahead
                                }),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        val next = week.days.firstOrNull { it.state == StudyDayState.NEXT }
        Text(
            when {
                next == null || nextOrder == null -> stringResource(R.string.path_week_done)
                next.date > today ->
                    stringResource(R.string.path_week_ahead, nextOrder, next.date.dayInSentence(resources))
                next.date == today -> stringResource(R.string.path_week_today, nextOrder)
                else -> stringResource(R.string.path_week_waits, nextOrder)
            },
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
internal fun GoalCard(path: LearningPath, isBusy: Boolean, onAdjust: () -> Unit, onCheckBand: () -> Unit) {
    val goal = path.goal ?: return
    val level = path.level
    PathCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.path_goal_title, goal.targetBand.toBand()),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(
                        R.string.path_goal_summary,
                        level?.let { stringResource(R.string.path_level_now, it.overall.toBand()) }
                            ?: stringResource(R.string.path_level_unknown),
                        goal.examDate?.let { stringResource(R.string.path_exam_on, it.toFullDate()) }
                            ?: stringResource(R.string.path_exam_open)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onAdjust) { Text(stringResource(R.string.path_goal_adjust)) }
        }
        // Only a band that was entered, not measured, can be checked
        if (level?.source == LevelSource.ENTERED && path.test?.kind == SpeakingSessionType.PLACEMENT &&
            path.test.state == LevelTestState.AVAILABLE
        ) {
            TextButton(onCheckBand, enabled = !isBusy) { Text(stringResource(R.string.path_check_band)) }
        }
    }
}
