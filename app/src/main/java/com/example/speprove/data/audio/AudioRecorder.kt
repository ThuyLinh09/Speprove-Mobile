package com.example.speprove.data.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.thread
import kotlin.math.abs

@Singleton
class AudioRecorder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val inputs: MicrophoneInputs
) {
    private var recording: Recording? = null

    fun startRecording() = startRecording(inputs.resolve())

    fun startRecording(input: AudioDeviceInfo?) {
        cancelRecording()
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Microphone permission required")
        }
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, encoding)
        check(minBuffer > 0) { "Unsupported microphone format" }
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE, channel, encoding,
            maxOf(minBuffer * 2, FRAME_SAMPLES * Short.SIZE_BYTES * 4)
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED)
            if (input != null) recorder.setPreferredDevice(input)
            val file = File.createTempFile("recording_", ".wav", context.cacheDir)
            recording = Recording(recorder, file, input)
            resumeRecording()
        } catch (exception: Exception) {
            recording?.file?.delete()
            recording = null
            recorder.release()
            throw exception
        }
    }

    fun stopRecording(): File? {
        val current = recording ?: return null
        recording = null
        return try {
            current.pause()
            check(current.file.length() > HEADER_SIZE)
            current.file
        } catch (e: Exception) {
            Log.w("AudioRecorder", "Could not finish recording", e)
            current.file.delete()
            null
        } finally {
            current.recorder.release()
        }
    }

    fun pauseRecording() {
        recording?.pause()
    }

    fun resumeRecording() {
        checkNotNull(recording).resume()
    }

    fun cancelRecording() {
        stopRecording()?.delete()
    }

    fun getMaxAmplitude(): Int = recording?.peak?.getAndSet(0) ?: 0

    fun routedInput(): AudioDeviceInfo? = recording?.recorder?.routedDevice

    private inner class Recording(val recorder: AudioRecord, val file: File, val input: AudioDeviceInfo?) {
        val peak = AtomicInteger()
        private var writer: Thread? = null
        private var releaseRoute: (() -> Unit)? = null
        @Volatile private var running = false
        @Volatile private var failure: Exception? = null

        fun resume() {
            check(writer == null)
            releaseRoute = inputs.requestBluetoothRoute(input)
            try {
                recorder.startRecording()
                check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                running = true
                writer = thread(name = "Speprove-WAV") {
                    try {
                        writeAudio()
                    } catch (error: Exception) {
                        failure = error
                    }
                }
            } catch (error: Exception) {
                resetRoute()
                throw error
            }
        }

        fun pause() {
            val worker = writer ?: return
            running = false
            try {
                recorder.stop()
            } finally {
                resetRoute()
            }
            worker.join(500)
            check(!worker.isAlive) { "Recording did not stop" }
            writer = null
            failure?.let { throw it }
        }

        private fun resetRoute() {
            runCatching { releaseRoute?.invoke() }
            releaseRoute = null
        }

        private fun writeAudio() {
            val samples = ShortArray(FRAME_SAMPLES)
            val bytes = ByteArray(samples.size * Short.SIZE_BYTES)
            val pcm = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            RandomAccessFile(file, "rw").use { output ->
                output.seek(maxOf(HEADER_SIZE.toLong(), output.length()))
                while (running) {
                    val count = recorder.read(samples, 0, samples.size)
                    if (count <= 0 && !running) break
                    check(count > 0) { "Microphone read failed: $count" }
                    var max = 0
                    for (i in 0 until count) max = maxOf(max, abs(samples[i].toInt()))
                    peak.accumulateAndGet(max, ::maxOf)
                    pcm.rewind()
                    pcm.put(samples, 0, count)
                    output.write(bytes, 0, count * Short.SIZE_BYTES)
                }
                val size = output.filePointer.toInt() - HEADER_SIZE
                output.seek(0)
                output.write(wavHeader(size))
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val FRAME_SAMPLES = SAMPLE_RATE / 50
        const val HEADER_SIZE = 44

        fun wavHeader(dataSize: Int): ByteArray = ByteBuffer.allocate(HEADER_SIZE)
            .order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray())
            .putInt(dataSize + HEADER_SIZE - 8)
            .put("WAVEfmt ".toByteArray())
            .putInt(16)
            .putShort(1)
            .putShort(1)
            .putInt(SAMPLE_RATE)
            .putInt(SAMPLE_RATE * Short.SIZE_BYTES)
            .putShort(Short.SIZE_BYTES.toShort())
            .putShort(Short.SIZE_BITS.toShort())
            .put("data".toByteArray())
            .putInt(dataSize)
            .array()
    }
}
