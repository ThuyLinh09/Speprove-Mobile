package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.common.components.PartTab
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun Part23TabSelector(
    selectedPart: Int = 2,
    onPartSelected: (Int) -> Unit,
) {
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
            text = "Part 2",
            selected = selectedPart == 2,
            modifier = Modifier
                .weight(1f)
                .clickable {
                    onPartSelected(2)
                }
        )

        PartTab(
            text = "Part 3",
            selected = selectedPart == 3,
            modifier = Modifier
                .weight(1f)
                .clickable {
                    onPartSelected(3)
                }
        )
    }
}
@Composable
@Preview (showBackground = true, showSystemUi = true)
private fun PartTabSelectorPreview(){
    SpeproveTheme() {
        Part23TabSelector(
            selectedPart = 2,
            onPartSelected = {}
        )
    }
}