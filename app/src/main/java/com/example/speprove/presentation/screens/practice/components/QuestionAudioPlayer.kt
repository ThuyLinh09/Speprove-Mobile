package com.example.speprove.presentation.screens.practice.components

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionAudioPlayer(
//    audioUrl: String
) {
    var isPrepared by remember {
        mutableStateOf(false)
    }
    val mediaPlayer = remember {
        MediaPlayer().apply {
            setDataSource("https://res.cloudinary.com/dvjkezv1b/video/upload/v1782133756/speprove/generated-audios/ttpfxslfzwddtguhfir4.mp3")
            setOnPreparedListener {
                isPrepared = true
            }
            prepareAsync()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer.release()
        }
    }

    OutlinedButton(
        enabled = isPrepared,
        onClick = {
            mediaPlayer.start()
        }
    ) {
        Icon(
            imageVector = Icons.Default.VolumeUp,
            contentDescription = null
        )

        Spacer(Modifier.width(5.dp))

        Text("Play Question")
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun AudioPreview(){
    SpeproveTheme() {
        QuestionAudioPlayer(
//            "https://res.cloudinary.com/dvjkezv1b/video/upload/v1782133756/speprove/generated-audios/ttpfxslfzwddtguhfir4.mp3"
        )
    }
}