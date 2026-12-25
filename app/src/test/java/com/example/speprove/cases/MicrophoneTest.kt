package com.example.speprove.cases

import android.Manifest
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Looper
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.audio.MicrophoneInputs
import com.example.speprove.presentation.common.audio.MICROPHONE_TEST_SECONDS
import com.example.speprove.presentation.screens.account.MicrophoneSettingsVM
import com.example.speprove.presentation.screens.account.components.MicrophoneSettingsDialog
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.shadows.ShadowMediaPlayer

class MicrophoneTest : ComposeCase() {
    private val app = RuntimeEnvironment.getApplication()
    private val inputs = MicrophoneInputs(app)
    private val recorder = AudioRecorder(app, inputs)
    private val player = AudioPlayer()
    private val reads = AtomicInteger()
    private var dismissed = 0

    @Before
    fun prepareAudio() {
        ShadowAudioRecord.setSourceProvider {
            object : ShadowAudioRecord.AudioRecordSource {
                override fun readInShortArray(data: ShortArray, offset: Int, size: Int, blocking: Boolean): Int {
                    Thread.sleep(5)
                    data.fill(12_000, offset, offset + size)
                    reads.incrementAndGet()
                    return size
                }
            }
        }
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(4_000, 0) }
    }

    @After
    fun releaseAudio() {
        recorder.cancelRecording()
        player.release()
        ShadowAudioRecord.clearSource()
    }

    private fun idle(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
    private fun awaitSound() {
        val target = reads.get() + 3
        val deadline = System.nanoTime() + 10_000_000_000
        while (reads.get() < target && System.nanoTime() < deadline) Thread.sleep(5)
        assertTrue(reads.get() >= target)
    }

    private fun allow() = shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

    private fun device(kind: Int, title: String, place: String = "") = mock<AudioDeviceInfo> {
        on { type } doReturn kind
        on { productName } doReturn title
        on { address } doReturn place
    }

    private fun connect(vararg devices: AudioDeviceInfo) =
        shadowOf(app.getSystemService(AudioManager::class.java)).setInputDevices(devices.toList())

    private fun open(): MicrophoneSettingsVM {
        val vm = track(MicrophoneSettingsVM(inputs, recorder, player))
        render { MicrophoneSettingsDialog({ dismissed++ }, vm) }
        settle()
        return vm
    }

    @Test
    fun `recording needs permission and produces a playable wav file`() {
        assertThrows(SecurityException::class.java) { recorder.startRecording() }
        allow()
        recorder.startRecording()
        awaitSound()
        assertTrue(recorder.getMaxAmplitude() > 0)
        recorder.pauseRecording()
        recorder.resumeRecording()
        awaitSound()
        val file = checkNotNull(recorder.stopRecording())
        val bytes = file.readBytes()
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals("WAVE", String(bytes, 8, 4))
        assertTrue(bytes.size > 44)
        assertNull(recorder.stopRecording())
        file.delete()
    }

    @Test
    fun `the chosen microphone is saved for the next recording`() {
        val headset = device(AudioDeviceInfo.TYPE_WIRED_HEADSET, "Sony")
        connect(
            device(AudioDeviceInfo.TYPE_BUILTIN_MIC, "Phone", "bottom"),
            headset,
            device(AudioDeviceInfo.TYPE_USB_DEVICE, "Studio"),
            device(AudioDeviceInfo.TYPE_TELEPHONY, "Call")
        )
        open()
        text("${label(R.string.microphone_builtin)} · ${label(R.string.microphone_bottom)}").assertExists()
        text("${label(R.string.microphone_usb)} · Studio").assertExists()
        ui.onAllNodesWithText("Call", substring = true).assertCountEquals(0)
        text("${label(R.string.microphone_wired)} · Sony").performClick()
        settle()
        click(R.string.save)
        assertEquals(1, dismissed)
        assertEquals(inputs.describe(headset).key, inputs.selectedKey)
        assertSame(headset, inputs.resolve())
    }

    @Test
    fun `a disconnected microphone can be replaced with the default one`() {
        inputs.selectedKey = "3:Sony"
        open()
        node(R.string.microphone_missing).assertExists()
        action(R.string.save).assertIsNotEnabled()
        click(R.string.microphone_default)
        settle()
        node(R.string.microphone_missing).assertDoesNotExist()
        click(R.string.save)
        assertNull(inputs.selectedKey)
        assertNull(inputs.resolve())
    }

    @Test
    fun `a test recording can be played and is deleted afterwards`() {
        allow()
        val vm = open()
        click(R.string.mock_test_check_microphone)
        settle()
        assertTrue(vm.state.value.testing)
        text(label(R.string.mock_test_microphone_recording, MICROPHONE_TEST_SECONDS)).assertExists()
        awaitSound()
        idle(MICROPHONE_TEST_SECONDS * 1_000L + 200)
        settle()
        val sample = checkNotNull(vm.state.value.sample)
        node(R.string.mock_test_microphone_recording_label).assertExists()
        icon(R.string.audio_play_recording).performClick()
        idle(200)
        settle()
        assertTrue(player.state.value.isPlaying)
        vm.togglePlayback()
        assertFalse(player.state.value.isPlaying)
        vm.discardSample()
        assertFalse(sample.exists())
        assertNull(vm.state.value.sample)
    }

    @Test
    fun `a lost test recording and a failed check show an error`() {
        val vm = open()
        vm.test()
        idle(100)
        settle()
        node(R.string.mock_test_microphone_check_failed).assertExists()
        allow()
        vm.test()
        awaitSound()
        idle(MICROPHONE_TEST_SECONDS * 1_000L + 200)
        checkNotNull(vm.state.value.sample).delete()
        vm.togglePlayback()
        settle()
        node(R.string.mock_test_microphone_recording_unavailable).assertExists()
    }

    @Test
    fun `playback can be paused moved resumed and completed`() {
        player.play("https://audio.test/answer.mp3")
        assertTrue(player.state.value.isLoading)
        idle(300)
        assertTrue(player.state.value.isPlaying)
        assertEquals(4_000, player.state.value.duration)
        player.pause()
        player.seekTo(9_000)
        assertEquals(4_000, player.state.value.currentPosition)
        player.seekTo(1_000)
        player.resume()
        assertTrue(player.state.value.isPlaying)
        idle(4_000)
        assertTrue(player.state.value.isComplete)
        assertFalse(player.state.value.isPlaying)
    }

    @Test
    fun `a segment stops at its end and invalid ranges are ignored`() {
        player.playSegment("https://audio.test/answer.mp3", 2.0, 1.0)
        assertNull(player.state.value.url)
        player.playSegment("https://audio.test/answer.mp3", 1.0, 2.0)
        idle(200)
        assertTrue(player.state.value.isPlaying)
        idle(1_500)
        assertFalse(player.state.value.isPlaying)
        assertEquals(2_000, player.state.value.currentPosition)
    }
}
