package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.components.AnimatedVolumeIcon
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionAudioPlayer(
    isPlaying: Boolean,
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier
            .clickable(
                enabled = !isPlaying,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {

        IconButton(
            onClick = onClick,
            enabled = !isPlaying
        ) {
            AnimatedVolumeIcon(
                isPlaying = isPlaying
            )
        }
    }

}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun AudioPreview(){
    SpeproveTheme() {
        QuestionAudioPlayer(
            false,
            {}
        )
    }
}

