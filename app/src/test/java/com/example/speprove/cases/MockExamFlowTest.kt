@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.speprove.cases

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.screens.mockTest.MockTestPhase
import com.example.speprove.presentation.screens.mockTest.MockTestVM
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryVM
import com.example.speprove.testing.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*

class MockExamFlowTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val files = TemporaryFolder()
    private val exams = mock<MockTestUseCase>()
    private val recorder = mock<AudioRecorder>()
    private val pending = mock<PendingMockTestAnswers>()
    private val part = SpeakingSessionType.MOCK_PART_1
    private val active = session("exam", SpeakingSessionStatus.IN_PROGRESS)

    private fun exam(): MockTestVM {
        val context = mock<Context>()
        whenever(context.getString(any<Int>())).thenReturn("Test message")
        val player = mock<AudioPlayer>()
        whenever(player.state).thenReturn(MutableStateFlow(AudioPlayerState(url = "sound-1", isComplete = true)))
        return MockTestVM(exams, mock(), player, recorder, mock(), pending, context)
    }

    private fun prompt(n: Int) = SpeakingSessionQuestion(false, null, null, n, 2,
        MockTestQuestion("q$n", "source-$n", 1, "Question $n", emptyList(), "sound-$n"))

    private suspend fun TestScope.answer(retry: Boolean) {
        val vm = exam()
        val file = files.newFile("mock.m4a").apply { writeBytes(ByteArray(4096)) }
        whenever(exams.createNewSession(any())).thenReturn(active)
        whenever(exams.getSpeakingSession("exam")).thenReturn(active)
        whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(1), prompt(if (retry) 1 else 2), prompt(2))
        whenever(recorder.stopRecording()).thenReturn(file)
        whenever(pending.save("exam", "q1", file)).thenReturn(file)
        whenever(pending.isStored("exam", file)).thenReturn(true)
        whenever(exams.uploadAnswerAudio(file)).thenReturn("upload")
        val submit = whenever(exams.submitAnswer("exam", "q1", "upload"))
        if (retry) submit.thenAnswer { throw AppException.NetworkUnavailable }.thenReturn("answer")
        else submit.thenReturn("answer")
        vm.onScreenResumed()
        vm.createNewSession(part)
        advanceTimeBy(4_000)
        assertTrue(vm.uiState.value.isRecording)
        if (retry) {
            advanceTimeBy(15_000)
            vm.stopAndSubmit()
            val failed = vm.uiState.first { it.submitState is UiRequestState.Error }
            assertEquals(UiRequestState.Error(AppException.NetworkUnavailable), failed.submitState)
            assertTrue(failed.recordingStatus.canSubmit)
            vm.resubmit()
        } else {
            advanceTimeBy(30_000)
        }
        val next = vm.uiState.first { it.question?.id == "q2" || it.submitState is UiRequestState.Error && !retry }
        assertEquals("q2", next.question?.id)
        assertEquals("exam", next.sessionId)
        verify(recorder).startRecording()
        verify(recorder).stopRecording()
        verify(exams).uploadAnswerAudio(file)
        vm.viewModelScope.cancel()
    }

    @Test
    fun `TC-AND-INT-011 deadline automatically submits once and advances the same exam`() = main.runClockTest {
        answer(retry = false)
        verify(exams).submitAnswer("exam", "q1", "upload")
    }

    @Test
    fun `TC-AND-INT-012 retry checks the session and reuses the uploaded recording`() = main.runClockTest {
        answer(retry = true)
        inOrder(exams) {
            verify(exams).submitAnswer("exam", "q1", "upload")
            verify(exams).getSpeakingSession("exam")
            verify(exams).getCurrentQuestion("exam")
            verify(exams).submitAnswer("exam", "q1", "upload")
        }
    }

    @Test
    fun `TC-AND-INT-013 full test without credit never starts recording`() = runTest {
        val vm = exam()
        whenever(exams.createNewSession(any())).thenAnswer { throw AppException.InsufficientBalance }
        vm.createNewSession(SpeakingSessionType.FULL_TEST)
        runCurrent()
        assertTrue(vm.uiState.value.insufficientBalance)
        assertNull(vm.uiState.value.sessionId)
        assertEquals(MockTestPhase.LOBBY, vm.uiState.value.phase)
        verify(recorder, never()).startRecording()
        verify(exams, never()).getCurrentQuestion(any())
        vm.viewModelScope.cancel()
    }

    @Test
    fun `TC-AND-INT-014 retry changes only the selected failed session`() = runTest {
        val failed = session("failed", SpeakingSessionStatus.FAILED)
        val other = failed.copy(id = "other")
        whenever(exams.getSpeakingSessions(any(), any())).thenReturn(pageOf(failed, other),
            pageOf(failed.copy(status = SpeakingSessionStatus.PROCESSING), other))
        val vm = MockTestHistoryVM(exams, mock(), mock())
        runCurrent()
        vm.retrySpeakingSession("failed")
        runCurrent()
        verify(exams).retrySpeakingSession("failed")
        verify(exams, never()).retrySpeakingSession("other")
        assertEquals(SpeakingSessionStatus.PROCESSING, vm.uiState.value.history.items.first().status)
        vm.loadMockTestHistory()
        runCurrent()
        assertEquals(other, vm.uiState.value.history.items.last())
        vm.viewModelScope.cancel()
    }
}
