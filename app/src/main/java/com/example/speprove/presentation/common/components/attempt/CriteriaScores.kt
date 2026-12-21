package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R

internal fun scoreProgress(score: Double?) = ((score ?: 0.0) / 9.0).toFloat().coerceIn(0f, 1f)

@Composable
internal fun CriteriaScores(
    fluency: Double?,
    pronunciation: Double?,
    lexical: Double?,
    grammar: Double?,
    showProgress: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (showProgress) 12.dp else 10.dp)) {
        CriterionRow(stringResource(R.string.fluency), fluency, showProgress)
        CriterionRow(stringResource(R.string.pronunciation), pronunciation, showProgress)
        CriterionRow(stringResource(R.string.vocabulary), lexical, showProgress)
        CriterionRow(stringResource(R.string.grammar), grammar, showProgress)
    }
}

@Composable
private fun CriterionRow(title: String, score: Double?, showProgress: Boolean) {
    val (track, accent) = bandColors(score)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(
                score?.let { "%.1f".format(it) } ?: "—",
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
        if (showProgress) {
            Box(Modifier.fillMaxWidth().height(6.dp).background(track, CircleShape)) {
                Box(Modifier.fillMaxWidth(scoreProgress(score)).fillMaxHeight().background(accent, CircleShape))
            }
        }
    }
}
