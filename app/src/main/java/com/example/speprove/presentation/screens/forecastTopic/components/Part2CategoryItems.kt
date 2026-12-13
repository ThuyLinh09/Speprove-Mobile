package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Part2Category

@Composable
internal fun Part2CategoryItems(onCategoryClick: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Part2Category.entries.forEach { category ->
            TopicChoiceCard(
                text = category.label,
                onClick = { onCategoryClick(category.value) },
                modifier = Modifier.weight(1f),
                horizontalPadding = 12.dp
            )
        }
    }
}
