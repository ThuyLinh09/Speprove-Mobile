package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.models.learningPath.SPEAKING_BANDS
import com.example.speprove.domain.models.learningPath.TARGET_BANDS
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.screens.learningPath.GoalDraft
import com.example.speprove.presentation.ui.theme.BottomSheetShape
import com.example.speprove.presentation.ui.theme.extendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoalSheet(
    draft: GoalDraft,
    options: List<PaceOption>,
    isSaving: Boolean,
    onChange: (GoalDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onCheckBand: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceBright
    ) {
        GoalForm(draft, options, isSaving, onChange, onSave, onCheckBand)
    }
}

@Composable
internal fun GoalForm(
    draft: GoalDraft,
    options: List<PaceOption>,
    isSaving: Boolean,
    onChange: (GoalDraft) -> Unit,
    onSave: () -> Unit,
    onCheckBand: (() -> Unit)? = null
) {
    val goal = draft.goal
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.path_adjust),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge
            )
            Text(stringResource(R.string.goal_message), style = MaterialTheme.typography.bodySmall)
        }
        BandStepper(stringResource(R.string.goal_band_now), draft.speakingBand, SPEAKING_BANDS) {
            onChange(draft.copy(speakingBand = it))
        }
        if (onCheckBand != null) {
            TextButton(onCheckBand, enabled = !isSaving) { Text(stringResource(R.string.path_check_band)) }
        }
        BandStepper(stringResource(R.string.goal_band_target), goal.targetBand, TARGET_BANDS) {
            onChange(draft.copy(goal = goal.copy(targetBand = it)))
        }
        Field(stringResource(R.string.goal_exam)) {
            ExamDateField(goal.examDate, { onChange(draft.copy(goal = goal.copy(examDate = it))) }, canClear = true)
        }
        Field(stringResource(R.string.goal_days)) {
            StudyDayPicker(goal.studyDays) { onChange(draft.copy(goal = goal.copy(studyDays = it))) }
        }
        Field(stringResource(R.string.goal_pace)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pace.entries.forEach { pace ->
                    ChoiceTile(
                        selected = pace == goal.pace,
                        onClick = { onChange(draft.copy(goal = goal.copy(pace = pace))) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            Modifier.heightIn(min = 64.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(stringResource(pace.labelRes()), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            options.firstOrNull { it.pace == pace }?.let {
                                Text(
                                    stringResource(R.string.path_minutes, it.minutes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
        GoalEstimate(draft, options)
        PathButton(stringResource(R.string.goal_save), enabled = !isSaving, onClick = onSave)
    }
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
private fun GoalEstimate(draft: GoalDraft, options: List<PaceOption>) {
    val goal = draft.goal
    val band = draft.speakingBand
    val estimate = options.firstOrNull { it.pace == goal.pace }?.byDays?.get(goal.studyDays.size)
    PathCard(color = MaterialTheme.extendedColors.path.mint, border = null) {
        if (band != null && band >= goal.targetBand) {
            Text(stringResource(R.string.goal_reached_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.goal_reached_message), style = MaterialTheme.typography.bodySmall)
        } else if (estimate != null) {
            if (band != null && estimate.totalWeeks != null) {
                Text(
                    stringResource(R.string.goal_estimate_title, goal.targetBand.toBand(), estimate.totalWeeks),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.goal_estimate_next, (band + BAND_STEP).toBand(), estimate.weeks),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                stringResource(R.string.goal_estimate_credits, estimate.credits),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(stringResource(R.string.goal_keeps), style = MaterialTheme.typography.labelSmall)
    }
}
