package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LevelTest
import com.example.speprove.domain.models.learningPath.LevelTestState
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathWeek
import com.example.speprove.domain.models.learningPath.StudyDayState
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.weekdayShortName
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
internal fun WeekDots(week: PathWeek, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.path_week_count, week.sessionsDone, week.sessionsPlanned)
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        week.days.forEach { day ->
            val isDone = day.state == StudyDayState.DONE
            val isNext = day.state == StudyDayState.NEXT
            Surface(
                Modifier.size(32.dp),
                shape = CircleShape,
                color = if (isDone) colors.primary else colors.surfaceBright,
                contentColor = if (isDone) colors.onPrimary else colors.onSurface,
                border = when {
                    isDone -> null
                    isNext -> BorderStroke(2.dp, colors.primary)
                    else -> BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isDone) Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(18.dp))
                    else Text(day.date.weekdayShortName(resources), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
