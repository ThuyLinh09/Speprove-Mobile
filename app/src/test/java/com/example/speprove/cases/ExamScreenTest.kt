package com.example.speprove.cases

import android.Manifest
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PendingMockTestAnswers
import com.example.speprove.data.remote.socket.MockTestSocketClient
import com.example.speprove.domain.models.attempt.Evaluation
import com.example.speprove.domain.models.attempt.SimpleCriterionEvaluation
import com.example.speprove.domain.models.payment.CreditPackage
import com.example.speprove.domain.models.speakingSession.MockTestQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSession
import com.example.speprove.domain.models.speakingSession.SpeakingSessionQuestion
import com.example.speprove.domain.models.speakingSession.SpeakingSessionResult
import com.example.speprove.domain.models.speakingSession.SpeakingSessionStatus
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.models.voice.Voice
import com.example.speprove.domain.params.mockTest.CreateNewSessionParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.PaymentUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.common.config.mockTestModeConfigs
import com.example.speprove.presentation.screens.mockTest.MockTestPhase
import com.example.speprove.presentation.screens.mockTest.MockTestScreen
import com.example.speprove.presentation.screens.mockTest.MockTestSelectionScreen
import com.example.speprove.presentation.screens.mockTest.MockTestSelectionVM
import com.example.speprove.presentation.screens.mockTest.MockTestVM
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryScreen
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryVM
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultScreen
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultVM
import com.example.speprove.presentation.screens.payment.PaymentScreen
import com.example.speprove.presentation.screens.payment.PaymentVM
import com.example.speprove.testing.*
import java.time.Duration
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class ExamScreenTest : ComposeCase() {
    @get:Rule val files = TemporaryFolder()
    private val exams = mock<MockTestUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val speaker = mock<AudioPlayer>()
    private val playback = MutableStateFlow(AudioPlayerState())
    private val recorder = mock<AudioRecorder>()
    private val pending = mock<PendingMockTestAnswers>()
    private val updates = MutableSharedFlow<MockTestSocketClient.Update>(extraBufferCapacity = 1)
    private val credits = TestCredits()
    private val part1 = SpeakingSessionType.MOCK_PART_1
    private val current = session("exam", SpeakingSessionStatus.IN_PROGRESS)
    private val examiner = Voice("v2", "Sam", 1, "en-GB", false)
    private val finished = SpeakingSessionQuestion(true, null, null, null, null)

    @Before
    fun prepare() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        whenever(speaker.state).thenReturn(playback)
        runBlocking {
            whenever(voices.getListVoice()).thenReturn(listOf(Voice("v1", "Alex", 1, "en-US", true), examiner))
            whenever(exams.createNewSession(any())).thenReturn(current)
        }
    }

    private fun exam() = track(MockTestVM(exams, voices, speaker, recorder, mock(), pending,
        RuntimeEnvironment.getApplication(), mock { on { updates() } doReturn this@ExamScreenTest.updates },
        credits.useCase))

    private fun prompt(part: Int = 1, index: Int = 0) = SpeakingSessionQuestion(false, null, index, index + 1,
        MockTestQuestion("q$index", part, "A trip", listOf("Where you went"), "audio-$index"))

    private fun history(vararg sessions: SpeakingSession): MockTestHistoryVM {
        val socket = mock<MockTestSocketClient>()
        whenever(socket.updates()).thenReturn(updates)
        runBlocking { whenever(exams.getSpeakingSessions(any(), any())).thenReturn(pageOf(*sessions)) }
        return track(MockTestHistoryVM(exams, socket, mock()))
    }

    private fun awaitIo(condition: () -> Boolean) {
        settle()
        ui.waitUntil(8_000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
        ui.waitForIdle()
    }

    @Test
    fun `TC-AND-INT-013 insufficient credit offers the payment packages without recording`() {
        val vm = exam()
        val profiles = mock<AccountUseCase>()
        val payments = mock<PaymentUseCase>()
        runBlocking {
            whenever(profiles.getAccountId()).thenReturn("an")
            whenever(payments.getPackages()).thenReturn(listOf(CreditPackage("pack", 50000, 50)))
            credits.balance = 39
        }
        val payment = track(PaymentVM(payments, profiles, mock(), mock()))
        var paying by mutableStateOf(false)
        render {
            if (paying) PaymentScreen({}, payment)
            else MockTestScreen(part1, {}, { paying = true }, onViewResult = {}, mockTestVM = vm)
        }
        click(R.string.mock_test_start)
        node(R.string.insufficient_balance_title).assertExists()
        click(R.string.payment_top_up)
        ui.onNode(hasText(label(R.string.payment_package_points, 50)) and isSelected()).assertExists()
        assertNull(vm.uiState.value.sessionId)
        runBlocking { verify(exams, never()).createNewSession(any()) }
        verify(recorder, never()).startRecording()
    }

    private fun elapse(seconds: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))
        settle()
    }

    private fun start(type: SpeakingSessionType = part1): MockTestVM {
        val vm = exam()
        render { MockTestScreen(type, {}, onViewResult = {}, mockTestVM = vm) }
        node(R.string.voice_selection_title).performScrollTo().performClick()
        text(examiner.displayName).performClick()
        click(R.string.mock_test_start)
        settle()
        verify(speaker).play("audio-0")
        playback.value = AudioPlayerState(url = "audio-0", isComplete = true)
        settle()
        return vm
    }

    @Test
    fun `TC-AND-UI-018 each selection shows its price and opens the matching lobby`() {
        runBlocking { whenever(exams.getSpeakingSessions(1, 50)).thenReturn(pageOf()) }
        val picker = track(MockTestSelectionVM(exams, mock(), mock(), credits.useCase))
        val lobby = exam()
        var selected by mutableStateOf<SpeakingSessionType?>(null)
        render {
            val type = selected
            if (type == null) MockTestSelectionScreen({ selected = it }, {}, { _, _ -> }, {}, picker)
            else MockTestScreen(type, { selected = null }, onViewResult = {}, mockTestVM = lobby)
        }
        val costs = mapOf(SpeakingSessionType.FULL_TEST to 100, part1 to 40,
            SpeakingSessionType.MOCK_PART_2 to 20, SpeakingSessionType.MOCK_PART_3 to 50)
        val questions = mapOf(SpeakingSessionType.FULL_TEST to 14, part1 to 9,
            SpeakingSessionType.MOCK_PART_2 to 1, SpeakingSessionType.MOCK_PART_3 to 4)
        assertEquals(costs.keys, mockTestModeConfigs.map { it.type }.toSet())
        for (mode in mockTestModeConfigs) {
            val price = costs.getValue(mode.type)
            val cost = ui.activity.resources.getQuantityString(R.plurals.mock_selection_credit_cost, price, price)
            val entry = if (mode.type == SpeakingSessionType.FULL_TEST) label(R.string.mock_selection_start) else mode.title
            ui.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(entry))
            ui.onNodeWithContentDescription(cost, useUnmergedTree = true).assertExists()
            text(entry).performClick()
            node(R.string.mock_test_lobby_title).assertExists()
            assertEquals(mode.type, selected)
            text(mode.partLabel).assertExists()
            text(mode.title).assertExists()
            text(label(R.string.mock_selection_questions, questions.getValue(mode.type))).assertExists()
            text(label(R.string.mock_selection_duration, mode.durationMinutes)).assertExists()
            ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
            settle()
        }
        runBlocking { verify(exams, never()).createNewSession(any()) }
    }

    @Test
    fun `TC-AND-UI-019 chosen examiner starts Part 1 then recording begins automatically`() {
        runBlocking { whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt()) }
        val vm = start()
        runBlocking { verify(exams).createNewSession(CreateNewSessionParams("v2", part1)) }
        verify(recorder, never()).startRecording()
        assertEquals(3, vm.uiState.value.remainingSeconds)
        elapse(2)
        verify(recorder, never()).startRecording()
        elapse(1)
        node(R.string.mock_test_recording_answer).assertExists()
        verify(recorder).startRecording()
        assertTrue(vm.uiState.value.isRecording)
    }

    @Test
    fun `TC-AND-UI-020 notes and cue card remain through Part 2 preparation`() {
        runBlocking { whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(2)) }
        val vm = start(SpeakingSessionType.MOCK_PART_2)
        text("A trip").assertExists()
        field().performTextInput("train, Sunday")
        elapse(55)
        assertEquals(MockTestPhase.PREP, vm.uiState.value.phase)
        assertEquals("train, Sunday", vm.uiState.value.notes)
        verify(recorder, never()).startRecording()
        elapse(9)
        verify(recorder).startRecording()
        node(R.string.mock_test_recording_answer).assertExists()
    }

    @Test
    fun `TC-AND-UI-021 last answer ends the exam and appears as processing`() {
        val audio = files.newFile("last.m4a").apply { writeBytes(ByteArray(4096)) }
        whenever(recorder.stopRecording()).thenReturn(audio)
        whenever(pending.save("exam", "q0", audio)).thenReturn(audio)
        whenever(pending.isStored("exam", audio)).thenReturn(true)
        runBlocking {
            whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(), finished)
            whenever(exams.getSpeakingSession("exam")).thenReturn(current.copy(status = SpeakingSessionStatus.PROCESSING))
            whenever(exams.uploadAnswerAudio(audio)).thenReturn("upload")
            whenever(exams.submitAnswer("exam", "q0", "upload")).thenReturn("attempt")
        }
        val vm = exam()
        var list by mutableStateOf<MockTestHistoryVM?>(null)
        render {
            val history = list
            if (history == null) MockTestScreen(part1, {}, onViewResult = {}, mockTestVM = vm)
            else MockTestHistoryScreen(history, {}, {}, {})
        }
        click(R.string.mock_test_start)
        settle()
        playback.value = AudioPlayerState(url = "audio-0", isComplete = true)
        settle()
        elapse(15)
        node(R.string.mock_test_stop_and_submit).assertIsEnabled().performClick()
        awaitIo { vm.uiState.value.phase == MockTestPhase.DONE || vm.uiState.value.submitError != null }
        assertEquals(MockTestPhase.DONE, vm.uiState.value.phase)
        node(R.string.mock_test_done_heading).assertExists()
        runBlocking {
            verify(exams).submitAnswer("exam", "q0", "upload")
            verify(exams, times(2)).getCurrentQuestion("exam")
        }
        list = history(current.copy(status = SpeakingSessionStatus.PROCESSING))
        node(R.string.mock_test_history_processing).assertExists()
    }

    @Test
    fun `TC-AND-UI-022 history starts new sessions and resumes at the unanswered question`() {
        val fresh = session("new", SpeakingSessionStatus.NOT_STARTED)
        val ongoing = current.copy(attempts = listOf(answer("submitted")))
        val history = history(fresh, ongoing)
        var selected by mutableStateOf<SpeakingSession?>(null)
        var vm = exam()
        runBlocking {
            whenever(exams.getCurrentQuestion("new")).thenReturn(prompt())
            whenever(exams.getCurrentQuestion("exam")).thenReturn(prompt(index = 1))
            whenever(exams.getSpeakingSession("new")).thenReturn(fresh)
        }
        render {
            val target = selected
            if (target == null) MockTestHistoryScreen(history, {}, { selected = it }, {})
            else MockTestScreen(part1, {}, sessionId = target.id, onViewResult = {}, mockTestVM = vm)
        }
        click(R.string.mock_test_history_start)
        awaitIo { vm.uiState.value.question != null }
        assertEquals("new", vm.uiState.value.sessionId)
        assertEquals("q0", vm.uiState.value.question?.id)
        selected = null
        settle()
        vm = exam()
        click(R.string.mock_test_history_resume)
        awaitIo { vm.uiState.value.question != null }
        assertEquals("exam", vm.uiState.value.sessionId)
        assertEquals("q1", vm.uiState.value.question?.id)
        assertEquals("submitted", selected?.attempts?.single()?.id)
        runBlocking { verify(exams, never()).createNewSession(any()) }
    }

    @Test
    fun `TC-AND-UI-023 realtime grading opens the matching score and answer`() {
        val processing = current.copy(status = SpeakingSessionStatus.PROCESSING)
        val history = history(processing)
        val attempts = mock<AttemptUseCase>()
        val detail = answer("graded").copy(questionContent = "Where did you go?", transcript = "London",
            evaluation = Evaluation(SimpleCriterionEvaluation(6.0, null, null, null), null, null, null, 6.5, null, null))
        val graded = processing.copy(status = SpeakingSessionStatus.COMPLETED,
            result = SpeakingSessionResult(6.0, 7.0, 5.5, 6.5, 6.5), attempts = listOf(detail))
        runBlocking {
            whenever(exams.getSpeakingSession("exam")).thenReturn(graded)
            whenever(attempts.getAttemptDetail("graded")).thenReturn(detail)
        }
        val factory = audioFactory(attempts, voices, speaker)
        val result = track(MockTestResultVM(exams, attempts, mock(), factory))
        var selected by mutableStateOf<String?>(null)
        render {
            val id = selected
            if (id == null) MockTestHistoryScreen(history, {}, {}, { selected = it.id })
            else MockTestResultScreen(id, {}, result)
        }
        node(R.string.mock_test_history_processing).assertExists()
        ui.runOnIdle { check(updates.tryEmit(MockTestSocketClient.Update.Session("exam", SpeakingSessionStatus.COMPLETED))) }
        settle()
        click(R.string.mock_test_history_view_result)
        node(R.string.mock_test_result_overall).assertExists()
        node(R.string.mock_test_result_criteria).assertExists()
        assertEquals(graded, result.uiState.value.session)
        text("Where did you go?").performScrollTo().performClick()
        settle()
        text("London").assertExists()
        assertEquals("graded", result.detail.currentAttempt?.id)
    }
}
