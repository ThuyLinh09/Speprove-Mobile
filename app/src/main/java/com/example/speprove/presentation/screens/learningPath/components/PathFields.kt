package com.example.speprove.presentation.screens.learningPath.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.learningPath.Criterion
import com.example.speprove.domain.models.learningPath.DEFAULT_SPEAKING_BAND
import com.example.speprove.domain.models.learningPath.MIN_STUDY_DAYS
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.toFullDate
import com.example.speprove.presentation.common.utils.toIsoDate
import com.example.speprove.presentation.common.utils.toPickerMillis
import com.example.speprove.presentation.common.utils.todayIso
import com.example.speprove.presentation.ui.theme.extendedColors

@StringRes
internal fun Pace.labelRes(): Int = when (this) {
    Pace.LIGHT -> R.string.path_pace_light
    Pace.NORMAL -> R.string.path_pace_normal
    Pace.FAST -> R.string.path_pace_fast
}

@StringRes
internal fun Criterion.labelRes(): Int = when (this) {
    Criterion.FLUENCY -> R.string.criterion_fluency
    Criterion.LEXICAL -> R.string.criterion_lexical
    Criterion.GRAMMAR -> R.string.criterion_grammar
    Criterion.PRONUNCIATION -> R.string.criterion_pronunciation
}

@StringRes
internal fun Criterion.inSentenceRes(): Int = when (this) {
    Criterion.FLUENCY -> R.string.criterion_in_sentence_fluency
    Criterion.LEXICAL -> R.string.criterion_in_sentence_lexical
    Criterion.GRAMMAR -> R.string.criterion_in_sentence_grammar
    Criterion.PRONUNCIATION -> R.string.criterion_in_sentence_pronunciation
}

@Composable
internal fun PathCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceBright,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = color,
        contentColor = contentColor,
        border = border
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** A band is a bold number with the color of its height, without a background. */
@Composable
internal fun BandScore(band: Double?, style: TextStyle = MaterialTheme.typography.labelLarge) {
    val palette = MaterialTheme.extendedColors
    Text(
        band?.toBand() ?: "–",
        style = style,
        fontWeight = FontWeight.Bold,
        color = when {
            band == null -> MaterialTheme.colorScheme.onSurfaceVariant
            band >= 6.0 -> palette.bandHighText
            band >= 5.0 -> palette.bandMediumText
            else -> palette.bandLowText
        }
    )
}

@Composable
internal fun CreditAmount(
    credits: Int,
    signed: Boolean = false,
    style: TextStyle = MaterialTheme.typography.labelMedium
) {
    val description = stringResource(R.string.path_credits, credits)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(if (signed) "+$credits" else credits.toString(), style = style)
        Image(painterResource(R.drawable.credit), contentDescription = null, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun ChoiceTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    multiple: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics { role = if (multiple) Role.Checkbox else Role.RadioButton },
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.primaryContainer else colors.surfaceBright,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
internal fun ChoiceRow(title: String, selected: Boolean, onClick: () -> Unit, description: String? = null) {
    ChoiceTile(selected, onClick, Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The last days cannot be taken away: a week has at least three. */
@Composable
internal fun StudyDayPicker(days: List<Int>, onChange: (List<Int>) -> Unit) {
    val names = stringArrayResource(R.array.weekdays)
    val shortNames = stringArrayResource(R.array.weekdays_short)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        names.forEachIndexed { index, name ->
            val day = index + 1
            val selected = day in days
            ChoiceTile(
                selected = selected,
                onClick = {
                    val changed = if (selected) days - day else (days + day).sorted()
                    if (changed.size >= MIN_STUDY_DAYS) onChange(changed)
                },
                modifier = Modifier.weight(1f).semantics { contentDescription = name },
                multiple = true
            ) {
                Text(
                    shortNames[index],
                    modifier = Modifier.padding(vertical = 14.dp),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun BandStepper(
    label: String,
    band: Double?,
    range: ClosedFloatingPointRange<Double>,
    onChange: (Double) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        OutlinedIconButton(
            onClick = { band?.let { onChange(it - BAND_STEP) } },
            enabled = band != null && band > range.start,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Rounded.Remove, stringResource(R.string.goal_band_lower, label))
        }
        Text(
            band?.toBand() ?: stringResource(R.string.goal_band_unset),
            modifier = Modifier.widthIn(min = 64.dp).padding(horizontal = 4.dp),
            style = if (band == null) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        OutlinedIconButton(
            onClick = { onChange(band?.plus(BAND_STEP) ?: DEFAULT_SPEAKING_BAND) },
            enabled = band == null || band < range.endInclusive,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Rounded.Add, stringResource(R.string.goal_band_higher, label))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExamDateField(date: String?, onChange: (String?) -> Unit, canClear: Boolean) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { choosing = true },
            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                date?.toFullDate() ?: stringResource(R.string.goal_exam_choose),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        if (canClear && date != null) {
            TextButton(onClick = { onChange(null) }) { Text(stringResource(R.string.goal_exam_clear)) }
        }
    }
    if (choosing) {
        val today = remember { todayIso().toPickerMillis() ?: 0L }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.toPickerMillis()?.takeIf { it >= today },
            selectableDates = remember(today) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { choosing = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onChange(it.toIsoDate()) }
                        choosing = false
                    },
                    enabled = state.selectedDateMillis != null
                ) { Text(stringResource(R.string.goal_date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.goal_date_cancel)) }
            }
        ) { DatePicker(state) }
    }
}
