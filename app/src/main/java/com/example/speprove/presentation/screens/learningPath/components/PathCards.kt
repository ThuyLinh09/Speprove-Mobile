package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.speprove.presentation.ui.theme.BottomSheetShape
import com.example.speprove.presentation.ui.theme.extendedColors

internal class PathNotice(
    val title: String,
    val message: String,
    val action: String,
    val enabled: Boolean = true,
    val onAction: () -> Unit
)

@Composable
internal fun PathNoticeCard(notice: PathNotice, modifier: Modifier = Modifier) {
    PathCard(modifier) {
        Text(notice.title, style = MaterialTheme.typography.titleSmall)
        Text(notice.message, style = MaterialTheme.typography.bodySmall)
        PathButton(notice.action, notice.enabled, notice.onAction)
    }
}

@Composable
internal fun PathNoticeLine(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, Modifier.size(20.dp), MaterialTheme.extendedColors.path.pole)
        Text(
            text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PathSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceBright
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun PathNoticeSheet(notices: List<PathNotice>, onDismiss: () -> Unit) {
    PathSheet(onDismiss) {
        notices.forEachIndexed { index, notice ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(notice.title, style = MaterialTheme.typography.titleMedium)
            Text(notice.message, style = MaterialTheme.typography.bodyMedium)
            PathButton(notice.action, notice.enabled) {
                onDismiss()
                notice.onAction()
            }
        }
    }
}

@Composable
internal fun pathNotices(
    path: LearningPath,
    isBusy: Boolean,
    onAdjust: (Double?) -> Unit,
    onOpenTest: () -> Unit,
    onOpenTestResult: (String) -> Unit
): List<PathNotice> {
    val target = path.goal?.targetBand?.toBand().orEmpty()
    return buildList {
        if (path.stage == PathStage.PAUSED) {
            add(PathNotice(
                stringResource(R.string.path_paused_title),
                stringResource(R.string.path_paused_message),
                stringResource(R.string.path_paused_action)
            ) { onAdjust(null) })
        }
        if (path.stage == PathStage.COMPLETED) {
            add(PathNotice(
                stringResource(R.string.path_completed_title, target),
                stringResource(R.string.path_completed_message),
                stringResource(R.string.path_completed_action)
            ) { onAdjust(null) })
        }
        path.tight?.let { tight ->
            add(PathNotice(
                stringResource(R.string.path_tight_title),
                tight.reachableBand?.let { stringResource(R.string.path_tight_reachable, it.toBand()) }
                    ?: stringResource(R.string.path_tight_none),
                stringResource(R.string.path_goal_adjust)
            ) { onAdjust(null) })
        }
        path.test?.takeIf { it.kind == SpeakingSessionType.MILESTONE || it.state != LevelTestState.AVAILABLE }?.let { test ->
            add(PathNotice(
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
            ) { test.open(onOpenTest, onOpenTestResult) })
        }
        val level = path.level
        if (path.suggestedBand != null && level != null) {
            add(PathNotice(
                stringResource(R.string.path_hint_title, path.suggestedBand.toBand()),
                stringResource(R.string.path_hint_message, level.overall.toBand()),
                stringResource(R.string.path_hint_action, path.suggestedBand.toBand())
            ) { onAdjust(path.suggestedBand) })
        }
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
