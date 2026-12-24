package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R

@Composable
fun QuestionContent(
    content: String,
    bulletPoints: List<String>? = null,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!isVisible) {
            listOf(1f, 0.86f, 0.52f).forEach { share ->
                Box(Modifier.fillMaxWidth(share).height(14.dp).background(colors.primaryContainer, CircleShape))
            }
            Text(
                stringResource(R.string.practice_question_hidden),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            return@Column
        }
        Text(content, style = MaterialTheme.typography.titleLarge)
        if (!bulletPoints.isNullOrEmpty()) {
            HorizontalDivider(color = colors.outlineVariant)
            Text(stringResource(R.string.practice_cue_card_instructions), style = MaterialTheme.typography.labelLarge)
            bulletPoints.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
