package com.example.speprove.presentation.screens.forecastTopic.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun PartTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(2.dp)

            .clip(RoundedCornerShape(22.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
            )
            ,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun PartTabPreview(){
    SpeproveTheme(
    ) {
        var selectedPart = 1
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) {
            Spacer(Modifier.height(80.dp))
            Row(
                modifier = Modifier
                    .width(200.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        width = 2.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceDim,
                                MaterialTheme.colorScheme.surfaceBright
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .background(MaterialTheme.colorScheme.surfaceContainer)

            ) {
                PartTab(
                    text = "Part 1",
                    selected = selectedPart == 1,
                    modifier = Modifier.weight(1f).clickable{selectedPart = 1}
                )

                PartTab(
                    text = "Part 2 & 3",
                    selected = selectedPart == 2,
                    modifier = Modifier.weight(1f).clickable{selectedPart = 2}
                )
            }
        }

    }
}