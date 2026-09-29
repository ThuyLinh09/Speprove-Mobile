package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speprove.R

@Composable
fun EvaluationTabs(
    selectedTab: EvaluationTab,
    onTabSelected: (EvaluationTab) -> Unit
) {
    val tabWidth = 88.dp
    val minSpacing = 4.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
    ) {
        val totalTabWidth = tabWidth * EvaluationTab.entries.size
        val availableSpacing =
            (maxWidth - totalTabWidth) /
                    (EvaluationTab.entries.size - 1)

        val spacing = maxOf(
            minSpacing,
            availableSpacing
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {

            EvaluationTab.entries.forEach { tab ->

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            color = if (selectedTab == tab) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                        .clickable {
                            onTabSelected(tab)
                        }
                        .width(tabWidth)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(tab.titleRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedTab == tab) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }

}

private fun EvaluationTab.titleRes(): Int {
    return when (this) {
        EvaluationTab.FLUENCY -> R.string.fluency
        EvaluationTab.PRONUNCIATION -> R.string.pronunciation
        EvaluationTab.VOCABULARY -> R.string.vocabulary
        EvaluationTab.GRAMMAR -> R.string.grammar
    }
}