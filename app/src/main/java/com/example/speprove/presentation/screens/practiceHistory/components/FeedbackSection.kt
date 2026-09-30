package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun FeedbackSection(
    strengths: List<String>?,
    limitations: List<String>?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )
        if (!strengths.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.evaluation_strengths),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.extendedColors.bandHighText
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                strengths.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (!limitations.isNullOrEmpty()) {
            Text(
                text = stringResource(R.string.evaluation_limitations),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.extendedColors.bandMediumText
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                limitations.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}