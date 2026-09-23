package com.example.speprove.presentation.components

import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionAudioPlayer(
    isPlaying: Boolean,
    onClick: () -> Unit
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

