@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.AttemptStatus
import com.example.speprove.domain.models.file.FilePurpose
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.question.Question
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.repository.AccountRepository
import com.example.speprove.domain.repository.AttemptRepository
import com.example.speprove.domain.repository.FileRepository
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.attempt.AttemptAudioController
import com.example.speprove.presentation.screens.practice.PracticeVM
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryVM
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*

class PracticeFlowTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val files = TemporaryFolder()
    private val questions = mock<QuestionUseCase>()
    private val recorder = mock<AudioRecorder>()
    private val uploads = mock<FileRepository>()
    private val repo = mock<AttemptRepository>()
    private val accounts = mock<AccountRepository>()
    private val attempts = AttemptUseCase(uploads, repo, accounts)
    private val vocabulary = mock<VocabularySuggestionsUseCase>()
    private val first = question("q1", 1)
    private val second = question("q2", 2)

    private suspend fun TestScope.recorded(question: Question): PracticeVM {
        whenever(accounts.getProfile()).thenReturn(user(balance = 20))
        val voices = mock<VoiceUseCase>()
        whenever(voices.getPreferredVoiceId()).thenReturn("v1")
        whenever(questions.getQuestionPage(any())).thenReturn(pageOf(first, second))
        whenever(questions.getPracticeQuestionDetail(question.id))
            .thenReturn(PracticeQuestionDetail(question, "forecast", topicId = "travel"))
        whenever(questions.getAudioQuestion(question.questionId, "v1")).thenReturn("audio")
        val vm = PracticeVM(questions, mock(), recorder, attempts, voices, vocabulary, mock())
        vm.onScreenStarted()
        vm.questionPager.load("forecast", 1, "travel", null, null)
        runCurrent()
        vm.selectQuestion(question)
        runCurrent()
        val file = files.newFile("test.m4a").apply { writeBytes(ByteArray(4096)) }
        whenever(recorder.stopRecording()).thenReturn(file)
        whenever(uploads.uploadFile(file, FilePurpose.SPEAKING_AUDIO)).thenReturn("audio-id")
        vm.startRecording()
        advanceTimeBy(15_000)
        vm.stopRecording()
        assertEquals(file, vm.uiState.value.recordedAudio)
        return vm
    }

    @Test
    fun `TC-AND-INT-005 deferring top up keeps the unanswered recording`() = main.runClockTest {
        val vm = recorded(first)
        whenever(repo.createAttempt(any())).thenAnswer { throw AppException.InsufficientBalance }
        vm.submitAudio()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.InsufficientBalance), vm.uiState.value.submitAudioState)
        vm.dismissSubmitError()
        val state = vm.uiState.value
        assertEquals(UiRequestState.Idle, state.submitAudioState)
        assertEquals(first, state.selectedQuestion)
        assertNull(state.submittedQuestionId)
        assertTrue(state.recordedAudio!!.exists())
        verify(repo).createAttempt(any())
    }

    @Test
    fun `TC-AND-INT-006 retry uses the same question and upload exactly once`() = main.runClockTest {
        val vm = recorded(second)
        val file = vm.uiState.value.recordedAudio!!
        val params = CreateAttemptParams(null, second.questionId, "audio-id")
        whenever(repo.createAttempt(params)).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn("new")
        vm.submitAudio()
        runCurrent()
        assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), vm.uiState.value.submitAudioState)
        assertTrue(file.exists())
        vm.submitAudio()
        vm.submitAudio()
        runCurrent()
        assertEquals(UiRequestState.Success, vm.uiState.value.submitAudioState)
        assertEquals(second.questionId, vm.uiState.value.submittedQuestionId)
        verify(uploads).uploadFile(file, FilePurpose.SPEAKING_AUDIO)
        verify(repo, times(2)).createAttempt(params)
        assertFalse(file.exists())
    }

    @Test
    fun `TC-AND-INT-007 new question clears the previous suggestions`() = runTest {
        val vm = PracticeVM(questions, mock(), recorder, attempts, mock(), vocabulary, mock())
        val words = listOf("trip", "journey").map {
            VocabularySuggestion(it, first.questionId, it, VocabularySuggestionKind.WORD, "meaning", "example", VocabularySuggestionLevel.BASIC)
        }
        whenever(vocabulary.getSuggestions(first.questionId)).thenReturn(words)
        whenever(vocabulary.getSuggestions(second.questionId)).thenReturn(emptyList())
        vm.onScreenStarted()
        whenever(questions.getQuestionPage(any())).thenReturn(pageOf(first, second))
        whenever(questions.getPracticeQuestionDetail(first.id))
            .thenReturn(PracticeQuestionDetail(first, "forecast", topicId = "travel", nextId = second.id))
        whenever(questions.getPracticeQuestionDetail(second.id))
            .thenReturn(PracticeQuestionDetail(second, "forecast", topicId = "travel", prevId = first.id))
        vm.questionPager.load("forecast", 1, "travel", null, null)
        vm.selectQuestion(first)
        runCurrent()
        vm.openSuggestions()
        runCurrent()
        assertEquals(words, vm.uiState.value.vocabularySuggestions)
        vm.dismissSuggestions()
        vm.selectQuestion(second)
        runCurrent()
        vm.openSuggestions()
        runCurrent()
        verify(vocabulary).getSuggestions(second.questionId)
        assertTrue(vm.uiState.value.showSuggestionDialog)
        assertTrue(vm.uiState.value.vocabularySuggestions.isEmpty())
    }

    @Test
    fun `TC-AND-INT-008 history refresh replaces a pending attempt without duplicates`() = runTest {
        val factory = mock<AttemptAudioController.Factory>()
        val audio = mock<AttemptAudioController>()
        whenever(factory.create(any(), any())).thenReturn(audio)
        val vm = PracticeHistoryVM(attempts, factory, mock {
            on { updates(any()) } doReturn kotlinx.coroutines.flow.emptyFlow()
        })
        val graded = answer("new")
        val older = answer("old")
        whenever(repo.getListAttempt("q1", 1, 12))
            .thenReturn(pageOf(answer("new", AttemptStatus.SCORING), older), pageOf(graded, older))
        whenever(repo.getAttemptDetail("new")).thenReturn(graded)
        vm.loadHistory("q1")
        runCurrent()
        assertNull(vm.history.value.items.first().summary)
        vm.refreshHistory()
        runCurrent()
        vm.expandItem("new")
        runCurrent()
        assertEquals(listOf("new", "old"), vm.history.value.items.map { it.id })
        assertEquals(6.5, vm.detail.currentAttempt!!.summary!!.overall!!, 0.0)
        assertEquals(graded, vm.history.value.items.first())
        vm.viewModelScope.cancel()
    }
}
