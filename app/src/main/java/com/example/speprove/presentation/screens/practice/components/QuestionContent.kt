package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun QuestionContent(
    content: String,
    bulletPoints: List<String>?=null,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    var lineCount by remember(content) {
        mutableIntStateOf(1)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
        contentAlignment = Alignment.CenterStart
    ) {

        Column() {
            Text(
                text = content,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Start,

                color = if (isVisible) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    Color.Transparent
                },

                modifier = Modifier.fillMaxWidth(),

                onTextLayout = { result ->
                    lineCount = result.lineCount
                }
            )

            if (!bulletPoints.isNullOrEmpty() && isVisible) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                Text(
                    text = "You should say",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bulletPoints.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }


        if (!isVisible) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {

                repeat(lineCount) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(
                                RoundedCornerShape(50)
                            )
                            .background(
                                MaterialTheme.colorScheme
                                    .onBackground
                                    .copy(alpha = 0.5f)
                            )
                    )

                    if (it < lineCount - 1) {
                        Spacer(
                            modifier = Modifier.height(26.dp)
                        )
                    }
                }
            }
        }
    }
}