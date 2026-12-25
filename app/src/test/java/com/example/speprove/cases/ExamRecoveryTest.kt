@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PendingMockTestAnswer
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.data.local.PendingMockTestCreations
import com.example.speprove.data.remote.socket.MockTestSocketClient
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.*
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.mockTest.*
import com.example.speprove.testing.*
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*

class ExamRecoveryTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val files = TemporaryFolder()
    private val exams = mock<MockTestUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val recorder = mock<AudioRecorder>()
    private val pending = mock<PendingMockTestAnswers>()
    private val creations = mock<PendingMockTestCreations>()
    private val updates = MutableSharedFlow<MockTestSocketClient.Update>()
    private val playback = MutableStateFlow(AudioPlayerState())
    private val player = mock<AudioPlayer>()
    private val marked = mutableSetOf<SpeakingSessionType>()
    private var soundFails = false
    private val part = SpeakingSessionType.MOCK_PART_1
    private val active = session("exam", SpeakingSessionStatus.IN_PROGRESS)

    private fun message(id: Int) = "message-$id"
    private fun recording(name: String) = files.newFile(name).apply { writeBytes(ByteArray(4096)) }
    private fun prompt(n: Int, audio: String? = "sound-$n") = SpeakingSessionQuestion(
        false, null, n, 2, MockTestQuestion("q$n", 1, "Question $n", emptyList(), audio)
    )

    private fun TestScope.exam(): MockTestVM {
        val context = mock<Context>()
        whenever(context.getString(any<Int>())).thenAnswer { message(it.getArgument(0)) }
        whenever(player.state).thenReturn(playback)
        doAnswer {
            playback.value = AudioPlayerState(url = it.getArgument(0), isComplete = !soundFails, error = soundFails)
        }.whenever(player).play(any())
        doAnswer { playback.value = AudioPlayerState() }.whenever(player).release()
        whenever(creations.contains(any())).thenAnswer { it.getArgument<SpeakingSessionType>(0) in marked }
        doAnswer { marked.add(it.getArgument(0)) }.whenever(creations).markPending(any())
        doAnswer { marked.remove(it.getArgument<SpeakingSessionType>(0)) }.whenever(creations).clear(any())
        val socket = mock<MockTestSocketClient>()
        whenever(socket.updates()).thenReturn(updates)
        return MockTestVM(
            exams, voices, player, recorder, creations, pending, context, socket, TestCredits(100).useCase
        ).also {
            it.pricing.load()
            runCurrent()
        }
    }

    private suspend fun TestScope.started(vararg prompts: SpeakingSessionQuestion): MockTestVM {
        val vm = exam()
        whenever(exams.createNewSession(any())).thenReturn(active)
        whenever(exams.getSpeakingSession("exam")).thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompts.first(), *prompts.drop(1).toTypedArray())
        vm.onScreenResumed()
        vm.createNewSession(part)
        runCurrent()
        return vm
    }

    @Test
    fun `the lobby retries voices and reports a sample that cannot play`() = main.runClockTest {
        val vm = exam()
        whenever(voices.getListVoice()).thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(listOf(Voice("v1", "Alex", 1, "en-US", true), Voice("v2", "Sam", 1, "en-GB", false)))
        whenever(voices.getSampleAudioUrl("v2")).thenReturn("sample")
        vm.getVoices()
        runCurrent()
        assertEquals(message(R.string.error_network_unavailable), vm.lobbyState.value.voiceLoadingError)
        vm.getVoices()
        runCurrent()
        vm.selectVoice("missing")
        assertNull(vm.lobbyState.value.selectedVoiceId)
        vm.selectVoice("v2")
        vm.onTestSpeaker()
        runCurrent()
        verify(player).play("sample")
        assertNull(vm.lobbyState.value.deviceError)
        soundFails = true
        vm.onTestSpeaker()
        runCurrent()
        assertEquals(LobbyDeviceAction.PLAY_VOICE_SAMPLE, vm.lobbyState.value.deviceError?.retryAction)
        assertFalse(vm.lobbyState.value.isLoadingSample)
        vm.selectVoice("v1")
        assertNull(vm.lobbyState.value.deviceError)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `the lobby microphone test keeps a sample until it is lost`() = main.runClockTest {
        val vm = exam()
        val sample = recording("sample.wav")
        whenever(recorder.stopRecording()).thenReturn(sample)
        vm.onTestMicrophone()
        runCurrent()
        assertTrue(vm.lobbyState.value.isMicTesting)
        advanceTimeBy(6_000)
        assertEquals(sample, vm.lobbyState.value.recordedAudio)
        vm.toggleRecordedAudio()
        verify(player).play(sample.absolutePath)
        assertTrue(sample.delete())
        vm.toggleRecordedAudio()
        assertNull(vm.lobbyState.value.recordedAudio)
        assertEquals(LobbyDeviceAction.TEST_MICROPHONE, vm.lobbyState.value.deviceError?.retryAction)
        vm.onTestMicrophone()
        runCurrent()
        vm.onScreenPaused()
        assertFalse(vm.lobbyState.value.isMicTesting)
        verify(recorder).cancelRecording()
        whenever(recorder.startRecording()).thenAnswer { throw SecurityException() }
        vm.onTestMicrophone()
        runCurrent()
        assertEquals(message(R.string.error_permission_denied), vm.lobbyState.value.deviceError?.message)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a lost creation response finds the paid exam instead of buying another`() = main.runClockTest {
        val vm = exam()
        whenever(exams.createNewSession(any())).thenAnswer { throw AppException.NetworkUnavailable }
        whenever(exams.getActiveSpeakingSession())
            .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(null).thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(1))
        vm.createNewSession(part)
        runCurrent()
        assertEquals(SessionCreationRecovery.CheckAgain, vm.uiState.value.sessionCreationRecovery)
        vm.createNewSession(part)
        runCurrent()
        assertEquals(SessionCreationRecovery.NoMatchingSession, vm.uiState.value.sessionCreationRecovery)
        vm.retryCreatingSession(part)
        runCurrent()
        assertEquals(SessionCreationRecovery.Resume("exam"), vm.uiState.value.sessionCreationRecovery)
        verify(exams).createNewSession(any())
        vm.onScreenResumed()
        vm.resumeSession("exam", part)
        vm.uiState.first { it.question?.id == "q1" }
        assertTrue(marked.isEmpty())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a rejected creation stays in the lobby and can be repeated`() = main.runClockTest {
        val vm = exam()
        whenever(exams.createNewSession(any())).thenAnswer { throw AppException.Validation }.thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(1))
        vm.onScreenResumed()
        vm.createNewSession(part)
        runCurrent()
        assertEquals(message(R.string.error_validation), vm.uiState.value.errorMessage)
        assertEquals(MockTestPhase.LOBBY, vm.uiState.value.phase)
        assertTrue(marked.isEmpty())
        vm.dismissError()
        vm.retryCurrentAction()
        runCurrent()
        assertEquals("exam", vm.uiState.value.sessionId)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `an unsent answer is sent after returning to the exam`() = main.runClockTest {
        val vm = exam()
        val file = recording("answer.wav")
        whenever(pending.load("exam")).thenReturn(PendingMockTestAnswer("q1", file, null))
        whenever(pending.isStored("exam", file)).thenReturn(true)
        whenever(exams.getSpeakingSession("exam")).thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(1), prompt(2))
        whenever(exams.uploadAnswerAudio(file)).thenReturn("upload")
        whenever(exams.submitAnswer("exam", "q1", "upload")).thenReturn("answer")
        vm.onScreenResumed()
        vm.resumeSession("exam", part)
        val restored = vm.uiState.first { it.phase == MockTestPhase.SUBMITTING }
        assertEquals(MockTestRecordingStatus.SAVED, restored.recordingStatus)
        verify(exams, never()).submitAnswer(any(), any(), any())
        runCurrent()
        vm.resubmit()
        vm.uiState.first { it.question?.id == "q2" }
        verify(exams).submitAnswer("exam", "q1", "upload")
        vm.viewModelScope.cancel()
    }

    @Test
    fun `an answer already received is not sent twice`() = main.runClockTest {
        val vm = exam()
        whenever(pending.load("exam")).thenReturn(PendingMockTestAnswer("q1", File("gone.wav"), "upload"))
        whenever(exams.getSpeakingSession("exam")).thenReturn(active.copy(attempts = listOf(answer("a1"))))
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(2))
        vm.onScreenResumed()
        vm.resumeSession("exam", part)
        vm.uiState.first { it.question?.id == "q2" }
        verify(exams, never()).submitAnswer(any(), any(), any())
        verify(pending).discardQuestions("exam", setOf("q1"))
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a question is replayed once and a failed replay can be repeated`() = main.runClockTest {
        val vm = started(prompt(1))
        assertEquals(MockTestPhase.TRANSITION, vm.uiState.value.phase)
        soundFails = true
        vm.replayQuestion()
        runCurrent()
        assertEquals(QuestionReplay.FAILED, vm.uiState.value.replay)
        soundFails = false
        vm.replayQuestion()
        runCurrent()
        assertEquals(QuestionReplay.USED, vm.uiState.value.replay)
        verify(pending).saveReplay("exam", "q1")
        vm.replayQuestion()
        runCurrent()
        verify(player, times(3)).play("sound-1")
        advanceTimeBy(4_000)
        assertTrue(vm.uiState.value.isRecording)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `leaving the screen pauses the answer and returning continues it`() = main.runClockTest {
        val vm = started(prompt(1))
        advanceTimeBy(6_000)
        assertTrue(vm.uiState.value.isRecording)
        vm.onScreenPaused()
        verify(recorder).pauseRecording()
        assertFalse(vm.uiState.value.isRecording)
        advanceTimeBy(2_000)
        vm.onScreenResumed()
        runCurrent()
        verify(recorder).resumeRecording()
        assertTrue(vm.uiState.value.isRecording)
        whenever(recorder.pauseRecording()).thenAnswer { throw IllegalStateException() }
        vm.onScreenPaused()
        assertEquals(message(R.string.mock_test_recording_pause_failed), vm.uiState.value.errorMessage)
        verify(recorder).cancelRecording()
        vm.onScreenResumed()
        vm.retryCurrentAction()
        runCurrent()
        assertTrue(vm.uiState.value.isRecording)
        verify(recorder, times(2)).startRecording()
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a microphone or save failure keeps the question open`() = main.runClockTest {
        whenever(recorder.startRecording()).thenAnswer { throw IllegalStateException() }.thenAnswer { }
        whenever(recorder.stopRecording()).thenReturn(null)
        val vm = started(prompt(1))
        advanceTimeBy(4_000)
        assertEquals(message(R.string.mock_test_recording_start_failed), vm.uiState.value.errorMessage)
        vm.retryRecording()
        assertTrue(vm.uiState.value.isRecording)
        advanceTimeBy(11_000)
        vm.stopAndSubmit()
        val failed = vm.uiState.first { it.errorMessage == message(R.string.practice_recording_save_error) }
        assertEquals(MockTestPhase.USER_SPEAKING, failed.phase)
        assertEquals("q1", failed.question?.id)
        verify(exams, never()).submitAnswer(any(), any(), any())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a rejected recording is answered again without preparation`() = main.runClockTest {
        val file = recording("quiet.wav")
        whenever(recorder.stopRecording()).thenReturn(file)
        whenever(pending.save("exam", "q1", file)).thenReturn(file)
        whenever(pending.isStored("exam", file)).thenReturn(true)
        whenever(exams.uploadAnswerAudio(file)).thenReturn("upload")
        whenever(exams.submitAnswer("exam", "q1", "upload")).thenAnswer { throw AppException.NoSpeechDetected }
        val vm = started(prompt(1))
        advanceTimeBy(15_000)
        vm.stopAndSubmit()
        val rejected = vm.uiState.first { it.submitState is UiRequestState.Error }
        assertEquals(UiRequestState.Error(AppException.NoSpeechDetected), rejected.submitState)
        assertNull(rejected.submitError)
        runCurrent()
        vm.recordAgain()
        runCurrent()
        assertEquals(MockTestPhase.USER_SPEAKING, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.isRecording)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a question that cannot load or play is requested again`() = main.runClockTest {
        val vm = exam()
        whenever(exams.createNewSession(any())).thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(prompt(1, audio = " ")).thenReturn(prompt(1))
        vm.onScreenResumed()
        vm.createNewSession(part)
        runCurrent()
        assertEquals(message(R.string.error_network_unavailable), vm.uiState.value.errorMessage)
        vm.retryCurrentAction()
        runCurrent()
        assertEquals(message(R.string.mock_test_question_audio_unavailable), vm.uiState.value.errorMessage)
        soundFails = true
        vm.retryCurrentAction()
        runCurrent()
        assertEquals(message(R.string.mock_test_question_load_or_play_failed), vm.uiState.value.errorMessage)
        soundFails = false
        vm.retryCurrentAction()
        runCurrent()
        assertEquals(MockTestPhase.TRANSITION, vm.uiState.value.phase)
        vm.setNotes("travel")
        assertEquals("travel", vm.uiState.value.notes)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a finished exam closes even when the last instruction cannot play`() = main.runClockTest {
        soundFails = true
        val vm = exam()
        whenever(exams.createNewSession(any())).thenReturn(active)
        whenever(exams.getSpeakingSession("exam")).thenReturn(session("exam", SpeakingSessionStatus.PROCESSING))
        whenever(exams.getCurrentQuestion("exam")).thenReturn(SpeakingSessionQuestion(true, "goodbye", null, null, null))
        vm.onScreenResumed()
        vm.createNewSession(part)
        runCurrent()
        verify(player).play("goodbye")
        assertEquals(MockTestPhase.DONE, vm.uiState.value.phase)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a failed exam stops recording after a live or delayed update`() = main.runClockTest {
        val vm = started(prompt(1))
        backgroundScope.launch { vm.observeSession("exam") }
        advanceTimeBy(5_000)
        assertTrue(vm.uiState.value.isRecording)
        updates.emit(MockTestSocketClient.Update.Session("other", SpeakingSessionStatus.FAILED))
        updates.emit(MockTestSocketClient.Update.Connected)
        runCurrent()
        assertTrue(vm.uiState.value.isRecording)
        whenever(exams.getSpeakingSession("exam")).thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(session("exam", SpeakingSessionStatus.FAILED))
        updates.emit(MockTestSocketClient.Update.Disconnected)
        advanceTimeBy(5_100)
        assertTrue(vm.uiState.value.isRecording)
        advanceTimeBy(5_000)
        assertEquals(MockTestPhase.FAILED, vm.uiState.value.phase)
        verify(recorder).cancelRecording()
        vm.viewModelScope.cancel()
    }

    @Test
    fun `closing the screen stops the exam and allows it to resume`() = main.runClockTest {
        val vm = started(prompt(1))
        advanceTimeBy(5_000)
        vm.stopWork(isChangingConfigurations = true)
        assertTrue(vm.uiState.value.isRecording)
        vm.stopWork()
        assertEquals(MockTestPhase.FETCHING, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.isRecording)
        verify(recorder).cancelRecording()
        vm.resumeSession("exam", part)
        vm.uiState.first { it.phase == MockTestPhase.TRANSITION }
        vm.viewModelScope.cancel()
    }
}
