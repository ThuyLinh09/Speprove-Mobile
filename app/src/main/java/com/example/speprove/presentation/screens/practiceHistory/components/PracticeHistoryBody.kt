package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryUiState

@Composable
fun PracticeHistoryBody(
    state: PracticeHistoryUiState,
    onAttemptItemClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = state.attempts,
            key = { it.id }
        ) { result ->

            AttemptCard(
                attempt = result,
                isExpanded = state.expandedId == result.id,
                onClick = {
                    onAttemptItemClick(result.id)
                }
            )
        }
    }
}