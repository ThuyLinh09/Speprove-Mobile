package com.example.speprove.data.audio

import android.content.Context
import android.media.MediaRecorder
import java.io.File
import javax.inject.Inject

class AudioRecorder @Inject constructor(
    private val context: Context
) {
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun startRecording() {
        cancelRecording()
        val file = File(
            context.cacheDir,
            "recording_${System.currentTimeMillis()}.m4a"
        )
        val recorder = MediaRecorder()
        try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            outputFile = file
            mediaRecorder = recorder
        } catch (exception: Exception) {
            recorder.release()
            file.delete()
            throw exception
        }
    }

    fun stopRecording(): File? {
        val recorder = mediaRecorder ?: return null

        return try {
            recorder.stop()
            outputFile
        } catch (e: RuntimeException) {
            outputFile?.delete()
            null
        } finally {
            recorder.release()
            mediaRecorder = null
        }
    }

    fun pauseRecording() {
        mediaRecorder?.pause()
    }

    fun resumeRecording() {
        mediaRecorder?.resume()
    }

    fun cancelRecording() {
        mediaRecorder?.let { recorder ->
            try {
                recorder.stop()
            } catch (_: RuntimeException) {
            }

            recorder.release()
        }

        mediaRecorder = null

        outputFile?.delete()
        outputFile = null
    }

    fun release() {
        mediaRecorder?.release()
        mediaRecorder = null
    }
    fun getMaxAmplitude(): Int {
        return mediaRecorder?.maxAmplitude ?: 0
    }
}