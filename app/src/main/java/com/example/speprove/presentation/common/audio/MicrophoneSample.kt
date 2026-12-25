package com.example.speprove.presentation.common.audio

import android.util.Log
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.audio.isUsableRecording
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.log10

internal const val MICROPHONE_TEST_SECONDS = 5

internal suspend fun AudioRecorder.awaitMicrophoneSample(onLevel: (Float) -> Unit): File {
    repeat(MICROPHONE_TEST_SECONDS * 10) {
        delay(100)
        val amplitude = getMaxAmplitude()
        val level = if (amplitude > 0) {
            ((20 * log10(amplitude / 32767.0) + 60) / 60).toFloat().coerceIn(0f, 1f)
        } else 0f
        onLevel(level)
    }
    val file = stopRecording()
    if (file == null || !file.isUsableRecording()) {
        if (file?.delete() == false) Log.w("MicrophoneSample", "Could not delete the test recording")
        throw IllegalStateException("Empty microphone test recording")
    }
    return file
}
