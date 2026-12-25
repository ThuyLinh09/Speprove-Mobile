@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.question.CueCardRef
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.practice.AudioState
import com.example.speprove.presentation.screens.practice.PracticeVM
import com.example.speprove.testing.*
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*

class PracticeRecoveryTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val files = TemporaryFolder()
    private val questions = mock<QuestionUseCase>()
    private val player = mock<AudioPlayer>()
    private val playback = MutableStateFlow(AudioPlayerState())
    private val recorder = mock<AudioRecorder>()
    private val attempts = mock<AttemptUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val vocabulary = mock<VocabularySuggestionsUseCase>()
    private val progress = mock<PracticeProgressStore>()
    private val credits = TestCredits(balance = 100)
    private val first = question("q1", 1)

    private suspend fun TestScope.practice(isGuest: Boolean = false): PracticeVM {
        whenever(player.state).thenReturn(playback)
        whenever(voices.getPreferredVoiceId()).thenReturn("v1")
        whenever(voices.getPreferredVoiceLocale()).thenReturn("en-GB")
        whenever(questions.getQuestionPage(any())).thenReturn(pageOf(first))
        whenever(questions.getAudioQuestion(any(), any())).thenReturn("audio")
        whenever(questions.getPracticeQuestionDetail("q1"))
            .thenReturn(PracticeQuestionDetail(first, "forecast", topicId = "travel"))
        val vm = PracticeVM(questions, player, recorder, attempts, voices, vocabulary, progress, credits.useCase)
        vm.onScreenStarted(isGuest)
        vm.questionPager.load("forecast", 1, "travel", null, null)
        runCurrent()
        return vm
    }

    private suspend fun TestScope.opened() = practice().also {
        it.selectQuestion(first)
        runCurrent()
    }

    private suspend fun TestScope.recorded(): Pair<PracticeVM, File> {
        val file = files.newFile("answer.wav").apply { writeBytes(ByteArray(4096)) }
        whenever(recorder.stopRecording()).thenReturn(file)
        val vm = opened()
        vm.startRecording()
        advanceTimeBy(12_000)
        vm.stopRecording()
        assertEquals(file, vm.uiState.value.recordedAudio)
        return vm to file
    }

    @Test
    fun `question audio can be requested and played again after an error`() = main.runClockTest {
        val vm = practice()
        whenever(questions.getAudioQuestion(any(), any()))
            .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn("audio")
        vm.selectQuestion(first)
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.questionAudioState)
        vm.playQuestion()
        runCurrent()
        assertEquals(AudioState.PLAYING_QUESTION, vm.uiState.value.audioState)
        doAnswer { throw IllegalStateException() }.whenever(player).play(any())
        vm.playQuestion()
        assertEquals(UiRequestState.Error(AppException.Unknow), vm.uiState.value.questionAudioState)
        assertEquals(AudioState.IDLE, vm.uiState.value.audioState)
        vm.toggleQuestionVisibility()
        assertTrue(vm.uiState.value.isQuestionVisible)
        vm.closeQuestion()
        assertNull(vm.uiState.value.selectedQuestion)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a removed question is forgotten and a network error can be retried`() = main.runClockTest {
        val vm = practice()
        whenever(questions.getPracticeQuestionDetail("gone")).thenAnswer { throw AppException.NotFound }
        whenever(questions.getPracticeQuestionDetail("other"))
            .thenReturn(PracticeQuestionDetail(question("other", 2), "another-forecast"))
        whenever(questions.getPracticeQuestionDetail("q1")).thenAnswer { throw AppException.NetworkUnavailable }
            .thenReturn(PracticeQuestionDetail(first, "forecast", topicId = "travel"))
        vm.openQuestion("gone")
        runCurrent()
        verify(progress).forgetIfMissing("gone")
        vm.openQuestion("other")
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NotFound), vm.uiState.value.detailState)
        vm.openQuestion("q1")
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.detailState)
        vm.retryQuestion()
        runCurrent()
        assertEquals("q1", vm.uiState.value.selectedQuestion?.id)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `suggested words load their sound and recover from errors`() = main.runClockTest {
        val word = VocabularySuggestion(
            "w1", "source-q1", "journey", VocabularySuggestionKind.entries.first(), "chuyến đi", "A long journey",
            VocabularySuggestionLevel.entries.first(), ipaUs = "/us/", ipaUk = "/uk/"
        )
        whenever(vocabulary.getSuggestions("source-q1"))
            .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(listOf(word))
        whenever(vocabulary.getSuggestionAudio("w1", "v1"))
            .thenAnswer { throw AppException.ServiceTimeout }.thenReturn("word-audio")
        val vm = opened()
        vm.openSuggestions()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.vocabularySuggestionState)
        assertFalse(vm.uiState.value.showSuggestionDialog)
        vm.openSuggestions()
        runCurrent()
        assertTrue(vm.uiState.value.showSuggestionDialog)
        assertEquals("en-GB", vm.uiState.value.suggestionVoiceLocale)
        vm.playSuggestionAudio(word)
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.ServiceTimeout), vm.uiState.value.suggestionAudioStates["w1"])
        vm.playSuggestionAudio(word)
        runCurrent()
        assertEquals("word-audio", vm.uiState.value.vocabularySuggestions.single().audioUrl)
        vm.playSuggestionAudio(word)
        verify(player).play("word-audio")
        assertEquals(AudioState.PLAYING_SUGGESTION, vm.uiState.value.audioState)
        vm.dismissSuggestions()
        assertEquals(AudioState.IDLE, vm.uiState.value.audioState)
        vm.openSuggestions()
        assertTrue(vm.uiState.value.showSuggestionDialog)
        doAnswer { throw IllegalStateException() }.whenever(player).play("word-audio")
        vm.playSuggestionAudio(word)
        assertEquals(UiRequestState.Error(AppException.Unknow), vm.uiState.value.suggestionAudioStates["w1"])
        vm.viewModelScope.cancel()
    }

    @Test
    fun `an own recording can be played moved and deleted`() = main.runClockTest {
        val (vm, file) = recorded()
        vm.toggleRecordedAudio()
        verify(player).play(file.absolutePath)
        assertEquals(AudioState.PLAYING_RECORD, vm.uiState.value.audioState)
        playback.value = AudioPlayerState(url = file.absolutePath, isPlaying = true, duration = 12_000)
        vm.toggleRecordedAudio()
        verify(player).pause()
        assertEquals(AudioState.PAUSED_RECORD, vm.uiState.value.audioState)
        vm.seekRecordedAudio(5_000)
        verify(player).seekTo(5_000)
        playback.value = AudioPlayerState()
        doAnswer { throw IllegalStateException() }.whenever(player).play(file.absolutePath)
        vm.toggleRecordedAudio()
        assertEquals(R.string.practice_recording_playback_error, vm.uiState.value.recordedPlaybackError)
        assertFalse(vm.canChangeQuestion())
        vm.deleteRecording()
        assertFalse(file.exists())
        assertNull(vm.uiState.value.recordedPlaybackError)
        assertTrue(vm.canStartRecording())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a missing recording cannot be played or submitted`() = main.runClockTest {
        val (vm, file) = recorded()
        assertTrue(file.delete())
        vm.toggleRecordedAudio()
        assertEquals(R.string.practice_recording_unavailable, vm.uiState.value.recordedPlaybackError)
        vm.submitAudio()
        assertEquals(R.string.practice_recording_unavailable, vm.uiState.value.submitValidationError)
        vm.dismissSubmitError()
        assertEquals(UiRequestState.Idle, vm.uiState.value.submitAudioState)
        verify(attempts, never()).uploadAudio(any())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `sending again reuses the upload until the recording is rejected`() = main.runClockTest {
        val (vm, file) = recorded()
        whenever(attempts.uploadAudio(file)).thenReturn("upload")
        whenever(attempts.createAttempt(any())).thenAnswer { throw AppException.NetworkUnavailable }
            .thenAnswer { throw AppException.NoSpeechDetected }
        vm.submitAudio()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.submitAudioState)
        vm.submitAudio()
        runCurrent()
        verify(attempts).uploadAudio(file)
        assertEquals(UiRequestState.Error(AppException.NoSpeechDetected), vm.uiState.value.submitAudioState)
        vm.submitAudio()
        runCurrent()
        verify(attempts, times(2)).createAttempt(any())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a submitted recording is removed and the next answer can start`() = main.runClockTest {
        val (vm, file) = recorded()
        whenever(attempts.uploadAudio(file)).thenReturn("upload")
        whenever(attempts.createAttempt(any())).thenReturn("attempt")
        vm.submitAudio()
        runCurrent()
        assertEquals("source-q1", vm.uiState.value.submittedQuestionId)
        assertFalse(file.exists())
        assertFalse(vm.canStartRecording())
        vm.onSubmissionHandled()
        assertTrue(vm.canStartRecording())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `recording problems explain what to do next`() = main.runClockTest {
        val vm = opened()
        whenever(recorder.startRecording()).thenAnswer { throw IllegalStateException() }
            .thenAnswer { throw SecurityException() }.thenAnswer { }
        vm.startRecording()
        runCurrent()
        assertEquals(R.string.practice_recording_start_error, vm.uiState.value.recordingError)
        vm.startRecording("q1")
        runCurrent()
        assertEquals(R.string.practice_microphone_permission_required, vm.uiState.value.recordingError)
        vm.onMicrophonePermissionGranted()
        assertNull(vm.uiState.value.recordingError)
        vm.startRecording()
        advanceTimeBy(3_000)
        vm.stopRecording()
        assertEquals(AudioState.RECORDING, vm.uiState.value.audioState)
        assertFalse(vm.checkRecording())
        vm.onScreenStopped()
        assertEquals(R.string.practice_recording_too_short, vm.uiState.value.recordingError)
        verify(recorder).cancelRecording()
        vm.onScreenStarted()
        vm.startRecording()
        advanceTimeBy(12_000)
        vm.stopRecording()
        assertEquals(R.string.practice_recording_save_error, vm.uiState.value.recordingError)
        whenever(recorder.stopRecording()).thenAnswer { throw IllegalStateException() }
        vm.startRecording()
        advanceTimeBy(31_000)
        assertEquals(R.string.practice_recording_save_error, vm.uiState.value.recordingError)
        assertNull(vm.uiState.value.recordedAudio)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `low credit is reported before recording and can be dismissed`() = main.runClockTest {
        credits.balance = 4
        val vm = opened()
        vm.startRecording()
        runCurrent()
        assertEquals(AppException.InsufficientBalance, vm.uiState.value.balanceCheckError)
        verify(recorder, never()).startRecording()
        vm.dismissInsufficientBalance()
        assertNull(vm.uiState.value.balanceCheckError)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `the learner moves between a cue card and its follow up questions`() = main.runClockTest {
        val vm = practice()
        val cue = question("cue", 1, 2, "A trip")
        val child = question("child", 1, 3, "Why travel?")
        val last = question("last", 2, 3, "How far?")
        val parent = CueCardRef("cue", "source-cue", "A trip")
        whenever(questions.getPracticeQuestionDetail("cue")).thenReturn(PracticeQuestionDetail(cue, "forecast"))
        listOf(child, last).forEach {
            whenever(questions.getPracticeQuestionDetail(it.id))
                .thenReturn(PracticeQuestionDetail(it, "forecast", parent = parent))
        }
        whenever(questions.getFollowUps("forecast", "source-cue"))
            .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(listOf(child, last))
        vm.selectQuestion(cue)
        runCurrent()
        vm.switchPart(3)
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.followUpState)
        vm.switchPart(3)
        runCurrent()
        assertEquals("child", vm.uiState.value.selectedQuestion?.id)
        vm.selectQuestion(last)
        runCurrent()
        vm.switchPart(2)
        runCurrent()
        assertEquals("cue", vm.uiState.value.selectedQuestion?.id)
        vm.switchPart(3)
        runCurrent()
        assertEquals("last", vm.uiState.value.selectedQuestion?.id)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `a guest cannot record until signing in`() = main.runClockTest {
        val vm = practice(isGuest = true)
        vm.selectQuestion(first)
        runCurrent()
        vm.startRecording()
        runCurrent()
        verify(recorder, never()).startRecording()
        vm.onScreenStarted(isGuest = false)
        assertNull(vm.uiState.value.audioUrl)
        vm.startRecording()
        runCurrent()
        verify(recorder).startRecording()
        vm.viewModelScope.cancel()
    }
}
