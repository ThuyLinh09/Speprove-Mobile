package com.example.speprove.presentation.screens.progress.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.learningPath.Criterion
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.ProgressWeek
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.toFullDate
import com.example.speprove.presentation.screens.learningPath.components.BandScore
import com.example.speprove.presentation.screens.learningPath.components.PathCard
import com.example.speprove.presentation.screens.learningPath.components.labelRes
import com.example.speprove.presentation.ui.theme.extendedColors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private class WeekValue(val week: Int, val value: Double)

/** The first and the last week that have a figure. */
private class Trend(val first: WeekValue, val last: WeekValue) {
    val gain = ((last.value - first.value) * 10).roundToInt() / 10.0
}

private fun trendOf(weeks: List<ProgressWeek>, pick: (ProgressWeek) -> Double?): Trend? {
    val values = weeks.mapNotNull { week -> pick(week)?.let { WeekValue(week.number, it) } }
    return if (values.isEmpty()) null else Trend(values.first(), values.last())
}

@Composable
internal fun ProgressFigures(progress: LearningProgress, milestoneBand: Double?, onOpenTest: (String) -> Unit) {
    val weeks = progress.weeks
    val values = weeks.flatMap { week -> Criterion.entries.mapNotNull { week.criteria?.get(it) } }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (values.isEmpty()) {
            PathCard(color = MaterialTheme.extendedColors.path.mint, border = null) {
                Text(stringResource(R.string.progress_empty_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.progress_empty_message), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Summary(weeks)
            val scaled = values + listOfNotNull(milestoneBand)
            val low = floor(scaled.min() / BAND_STEP) * BAND_STEP - BAND_STEP
            val high = ceil(scaled.max() / BAND_STEP) * BAND_STEP + BAND_STEP
            PathCard {
                Text(
                    stringResource(R.string.progress_chart_title),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleSmall
                )
                Criterion.entries.forEach { CriterionChart(it, weeks, milestoneBand, low, high) }
            }
        }
        SpeechFigure(R.string.progress_speed, R.string.progress_speed_value, trendOf(weeks) { it.speechRateWpm })
        SpeechFigure(R.string.progress_pauses, R.string.progress_pauses_value, trendOf(weeks) { it.pausesPerMinute })
        PathCard {
            Text(stringResource(R.string.progress_tests), style = MaterialTheme.typography.titleSmall)
            if (progress.tests.isEmpty()) {
                Text(stringResource(R.string.progress_no_tests), style = MaterialTheme.typography.bodySmall)
            }
            progress.tests.asReversed().forEach { test ->
                TextButton({ onOpenTest(test.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BandScore(test.overall)
                        Text(stringResource(
                            R.string.progress_test_on, getMockTestModeInfo(test.kind).partLabel, test.at.toFullDate()
                        ))
                    }
                }
            }
        }
    }
}

/** The criterion that grew most, or how to get one. */
@Composable
private fun Summary(weeks: List<ProgressWeek>) {
    val best = Criterion.entries
        .mapNotNull { criterion -> trendOf(weeks) { it.criteria?.get(criterion) }?.let { criterion to it } }
        .filter { (_, trend) -> trend.first.week < trend.last.week }
        .maxByOrNull { (_, trend) -> trend.gain }
    val trend = best?.second
    PathCard(color = MaterialTheme.extendedColors.path.mint, border = null) {
        Text(
            if (trend == null || trend.gain <= 0) stringResource(R.string.progress_headline)
            else stringResource(
                when (best.first) {
                    Criterion.FLUENCY -> R.string.progress_gain_fluency
                    Criterion.LEXICAL -> R.string.progress_gain_lexical
                    Criterion.GRAMMAR -> R.string.progress_gain_grammar
                    Criterion.PRONUNCIATION -> R.string.progress_gain_pronunciation
                },
                trend.gain.toBand(),
                trend.last.week - trend.first.week + 1
            ),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            when {
                trend == null -> stringResource(R.string.progress_need_two_weeks)
                trend.gain <= 0 -> stringResource(R.string.progress_no_gain, trend.last.week, trend.first.week)
                else -> stringResource(
                    R.string.progress_gain_detail,
                    trend.first.value.toBand(), trend.first.week, trend.last.value.toBand(), trend.last.week
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.extendedColors.path.leaf
        )
    }
}

@Composable
private fun CriterionChart(
    criterion: Criterion,
    weeks: List<ProgressWeek>,
    milestoneBand: Double?,
    low: Double,
    high: Double
) {
    val colors = MaterialTheme.colorScheme
    val trend = trendOf(weeks) { it.criteria?.get(criterion) }
    val points = weeks.mapNotNull { week -> week.criteria?.get(criterion)?.let { WeekValue(week.number, it) } }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val milestoneLabel = milestoneBand?.let { stringResource(R.string.path_milestone, it.toBand()) }
    val firstWeek = weeks.first().number
    val lastWeek = weeks.last().number
    val firstLabel = stringResource(R.string.progress_week, firstWeek)
    val lastLabel = stringResource(R.string.progress_week, lastWeek)
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BandScore(trend?.last?.value, MaterialTheme.typography.titleLarge)
            Column {
                Text(stringResource(criterion.labelRes()), style = MaterialTheme.typography.labelMedium)
                Text(
                    when {
                        trend == null -> stringResource(R.string.progress_no_data)
                        trend.first.week == trend.last.week -> stringResource(R.string.progress_week, trend.last.week)
                        trend.gain == 0.0 ->
                            stringResource(R.string.progress_trend_same, trend.last.week, trend.first.week)
                        else -> stringResource(
                            if (trend.gain > 0) R.string.progress_trend_up else R.string.progress_trend_down,
                            trend.last.week, abs(trend.gain).toBand(), trend.first.week
                        )
                    },
                    style = labelStyle
                )
            }
        }
        // The figures above say the same to a screen reader
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val axis = size.height - 24.dp.toPx()
            val dot = 5.dp.toPx()
            val milestoneText = milestoneLabel?.let { measurer.measure(it, labelStyle) }
            val left = dot * 2
            val right = size.width - (milestoneText?.size?.width?.plus(8.dp.toPx()) ?: (dot * 2))
            fun x(week: Int) =
                if (lastWeek == firstWeek) left else left + (right - left) * (week - firstWeek) / (lastWeek - firstWeek)
            fun y(band: Double) = (axis * (1 - (band - low) / (high - low))).toFloat()

            drawLine(colors.outlineVariant, Offset(0f, axis), Offset(right + dot, axis), 1.dp.toPx())
            drawText(measurer.measure(firstLabel, labelStyle), topLeft = Offset(0f, axis + 4.dp.toPx()))
            if (lastWeek > firstWeek) {
                val text = measurer.measure(lastLabel, labelStyle)
                drawText(text, topLeft = Offset(right + dot - text.size.width, axis + 4.dp.toPx()))
            }
            if (milestoneBand != null && milestoneText != null) {
                val height = y(milestoneBand)
                drawLine(
                    colors.onSurfaceVariant, Offset(0f, height), Offset(right, height), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
                drawText(
                    milestoneText,
                    topLeft = Offset(size.width - milestoneText.size.width, height - milestoneText.size.height / 2f)
                )
            }
            val line = Path()
            points.forEachIndexed { index, point ->
                if (index == 0) line.moveTo(x(point.week), y(point.value)) else line.lineTo(x(point.week), y(point.value))
            }
            drawPath(line, colors.primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.forEach {
                val center = Offset(x(it.week), y(it.value))
                drawCircle(colors.surfaceBright, dot + 2.dp.toPx(), center)
                drawCircle(colors.primary, dot, center)
            }
        }
    }
}

@Composable
private fun SpeechFigure(title: Int, value: Int, trend: Trend?) {
    PathCard {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        if (trend == null) {
            Text(stringResource(R.string.progress_no_data), style = MaterialTheme.typography.bodySmall)
            return@PathCard
        }
        Text(stringResource(value, trend.last.value.roundToInt()), style = MaterialTheme.typography.titleMedium)
        if (trend.first.week < trend.last.week) {
            Text(
                stringResource(R.string.progress_was, trend.first.week, trend.first.value.roundToInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
