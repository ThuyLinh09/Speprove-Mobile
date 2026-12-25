package com.example.speprove.presentation.screens.learningPath.components

import android.content.res.Resources
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.Criterion
import com.example.speprove.domain.models.learningPath.PathSession
import com.example.speprove.domain.models.learningPath.PathTask
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.presentation.common.utils.toBand

@Composable
internal fun SessionPanel(
    title: String,
    session: PathSession,
    focus: Criterion?,
    modifier: Modifier = Modifier,
    reason: String? = null,
    actions: @Composable () -> Unit
) {
    var expanded by rememberSaveable(session.order) { mutableStateOf(false) }
    PathCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.path_session_summary, session.tasks.size, session.minutes, session.points),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) R.string.path_tasks_hide else R.string.path_tasks_show))
            }
        }
        AnimatedVisibility(expanded) {
            val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.4f
            Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
                if (reason != null) {
                    Text(reason, Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.bodySmall)
                }
                session.tasks.forEachIndexed { index, task -> TaskRow(task, index + 1, session, focus) }
            }
        }
        actions()
    }
}

@Composable
internal fun NextTaskActions(
    session: PathSession,
    isBusy: Boolean,
    onOpenTask: (PathTask) -> Unit,
    onFinishWords: (PathTask) -> Unit
) {
    val task = session.nextTask
    when {
        task?.type == PathTaskType.VOCAB -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ onOpenTask(task) }, Modifier.weight(1f).heightIn(min = 52.dp), enabled = !isBusy) {
                Text(stringResource(R.string.path_words_open))
            }
            OutlinedButton({ onFinishWords(task) }, Modifier.weight(1f).heightIn(min = 52.dp), enabled = !isBusy) {
                Text(stringResource(R.string.path_words_done))
            }
        }
        task != null -> PathButton(
            stringResource(
                if (session.hasStarted) R.string.path_session_continue else R.string.path_session_start,
                session.order
            ),
            enabled = !isBusy
        ) { onOpenTask(task) }
        session.tasks.any { it.scoring } ->
            PathButton(stringResource(R.string.path_scoring_last), enabled = false) {}
    }
}

@Composable
internal fun PathButton(title: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) {
        Text(title, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun PathOutlinedButton(title: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) {
        Text(title, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun TaskRow(
    task: PathTask,
    number: Int,
    session: PathSession,
    focus: Criterion?,
    action: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val (name, detail) = task.describe(LocalResources.current, session, focus)
    HorizontalDivider(color = colors.surfaceContainerHighest)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            Modifier.size(32.dp),
            shape = CircleShape,
            color = if (task.done) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (task.done) colors.onPrimaryContainer else colors.onSurface
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (task.done) Icon(Icons.Rounded.Check, stringResource(R.string.path_done), Modifier.size(18.dp))
                else Text(number.toString(), style = MaterialTheme.typography.labelMedium)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelMedium)
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            TaskValue(task)
            action?.invoke()
        }
    }
}

@Composable
private fun TaskValue(task: PathTask) {
    val style = MaterialTheme.typography.labelSmall
    when {
        task.result != null -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val first = task.firstResult?.overall
            if (first != null) {
                BandScore(first, MaterialTheme.typography.labelMedium)
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = task.result.overall?.let {
                        stringResource(R.string.path_task_improved, first.toBand(), it.toBand())
                    },
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BandScore(task.result.overall)
        }
        task.done -> Text(stringResource(R.string.path_done), style = style)
        task.scoring -> Text(stringResource(R.string.path_task_scoring), style = style)
        task.points > 0 -> CreditAmount(task.points)
        else -> Text(stringResource(R.string.path_task_free), style = style)
    }
}

private fun PathTask.describe(resources: Resources, session: PathSession, focus: Criterion?): Pair<String, String> {
    val isCueCard = part == 2
    val questionText = resources.getString(R.string.path_task_question, part, question?.content.orEmpty())
    return when (type) {
        PathTaskType.ANSWER -> resources.getString(
            if (isCueCard) R.string.path_task_answer_cue_card else R.string.path_task_answer
        ) to questionText
        PathTaskType.REDO -> {
            val first = session.tasks.indexOfFirst {
                it.type == PathTaskType.ANSWER && it.question?.id == question?.id
            }
            val again = if (first < 0) resources.getString(R.string.path_task_redo)
                else resources.getString(R.string.path_task_redo_number, first + 1)
            val aim = when (focus) {
                Criterion.FLUENCY -> R.string.path_task_aim_fluency
                Criterion.LEXICAL -> R.string.path_task_aim_lexical
                Criterion.GRAMMAR -> R.string.path_task_aim_grammar
                Criterion.PRONUNCIATION -> R.string.path_task_aim_pronunciation
                null -> null
            }
            (if (aim == null) again else "$again, ${resources.getString(aim)}") to
                (if (first < 0) questionText else resources.getString(R.string.path_task_redo_detail))
        }
        PathTaskType.VOCAB -> resources.getString(
            if (isCueCard) R.string.path_task_words_cue_card else R.string.path_task_words
        ) to resources.getString(R.string.path_task_words_detail, wordCount)
        PathTaskType.MOCK -> resources.getString(R.string.path_task_mock, part) to
            resources.getString(R.string.path_task_mock_detail)
    }
}
