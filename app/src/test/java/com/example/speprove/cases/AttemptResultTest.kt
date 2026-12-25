package com.example.speprove.cases

import android.appwidget.AppWidgetManager
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.local.ViewedMockTestResults
import com.example.speprove.data.remote.socket.AttemptSocketClient
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.*
import com.example.speprove.domain.models.speakingSession.*
import com.example.speprove.domain.params.attempt.ShareAttemptParams
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.MockTestUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultScreen
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultVM
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryScreen
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryVM
import com.example.speprove.testing.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class AttemptResultTest : ComposeCase() {
    private val attempts = mock<AttemptUseCase>()
    private val exams = mock<MockTestUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val player = mock<AudioPlayer>()
    private val playback = MutableStateFlow(AudioPlayerState())
    private val viewed = mock<ViewedMockTestResults>()
    private lateinit var history: PracticeHistoryVM

    private fun word(index: Int, word: String, score: Double?, error: String? = "None") = AttemptWordAssessment(
        index, word, score, error, index.toDouble(), index + 0.5, null, "/$word/", "/${word}x/", null
    )

    private val graded = answer("graded", preview = "I live there").copy(
        audioUrl = "recording",
        questionContent = "Where do you live?",
        transcript = "I live there",
        evaluation = Evaluation(
            SimpleCriterionEvaluation(7.0, null, null, null),
            SimpleCriterionEvaluation(5.0, listOf("Clear vowels"), listOf("Final sounds"), null),
            IssueCriterionEvaluation(6.5, null, null, null, null),
            IssueCriterionEvaluation(6.0, null, null, null, null),
            6.0, null, null
        ),
        wordAssessments = listOf(word(0, "I", 95.0), word(1, "live", 42.0, "Mispronunciation"), word(2, "there", 72.0))
    )

    @Before
    fun setup() {
        whenever(player.state).thenReturn(playback)
        runBlocking {
            whenever(voices.getPreferredVoiceId()).thenReturn("v1")
            whenever(attempts.getAttemptDetail(graded.id)).thenReturn(graded)
            whenever(attempts.getWordAudio(eq(graded.id), any(), eq("v1"))).thenReturn("word-audio")
        }
    }

    private fun openHistory(vararg items: Attempt) {
        runBlocking { whenever(attempts.getListAttempt(eq("q1"), any(), any())).thenReturn(pageOf(*items)) }
        val socket = mock<AttemptSocketClient> { on { updates(any()) } doReturn emptyFlow() }
        history = track(PracticeHistoryVM(attempts, audioFactory(attempts, voices, player), socket))
        render { PracticeHistoryScreen("q1", {}, history) }
        settle()
    }

    private fun openResult(session: SpeakingSession): MockTestResultVM {
        runBlocking { whenever(exams.getSpeakingSession(session.id)).thenReturn(session) }
        val vm = track(MockTestResultVM(exams, attempts, viewed, audioFactory(attempts, voices, player)))
        render { MockTestResultScreen(session.id, {}, vm) }
        settle()
        return vm
    }

    private fun result(type: SpeakingSessionType = SpeakingSessionType.MOCK_PART_1) =
        session("exam", SpeakingSessionStatus.COMPLETED).copy(
            type = type, attempts = listOf(graded), totalQuestions = 6,
            result = SpeakingSessionResult(
                7.0, 6.5, 6.0, 5.0, 6.0, estimated = true,
                byPart = listOf(SpeakingSessionResult.PartResult(1, 6.0)), average = 6.1
            )
        )

    @Test
    fun `a mispronounced word shows the sample and the learner recording`() {
        openHistory(graded)
        text("I live there").performClick()
        settle()
        text("• Final sounds").performScrollTo().assertExists()
        text("live").performScrollTo().performClick()
        settle()
        text("/live/").assertExists()
        text("/livex/").assertExists()
        text("42").assertExists()
        ui.onNodeWithContentDescription(label(R.string.pronunciation_expected).trim(), substring = true).performClick()
        verify(player).play("word-audio")
        ui.onNodeWithContentDescription(label(R.string.pronunciation_spoken).trim(), substring = true).performClick()
        verify(player).playSegment("recording", 1.0, 1.5)
        runBlocking { verify(attempts).getWordAudio(graded.id, 1, "v1") }
    }

    @Test
    fun `a sample that fails to load can be retried`() {
        runBlocking {
            whenever(attempts.getWordAudio(any(), any(), any()))
                .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn("word-audio")
        }
        openHistory(graded)
        text("I live there").performClick()
        settle()
        text("there").performScrollTo().performClick()
        settle()
        icon(R.string.retry).performClick()
        settle()
        assertEquals("word-audio", history.audio.state.value.expectedAudioUrl)
        icon(R.string.retry).assertDoesNotExist()
        ui.onNodeWithContentDescription(label(R.string.pronunciation_expected).trim(), substring = true).assertIsEnabled()
    }

    @Test
    fun `publishing an answer needs confirmation and survives a failure`() {
        runBlocking {
            whenever(attempts.shareAttempt(graded.id, ShareAttemptParams(true)))
                .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(graded.copy(isPublic = true))
        }
        openHistory(graded)
        icon(R.string.attempt_change_visibility).performClick()
        click(R.string.cancel)
        settle()
        runBlocking { verify(attempts, never()).shareAttempt(any(), any()) }
        icon(R.string.attempt_change_visibility).performClick()
        node(R.string.attempt_publish_info).assertExists()
        click(R.string.attempt_public)
        settle()
        assertFalse(history.history.value.items.single().isPublic)
        node(R.string.attempt_publish_title).assertExists()
        click(R.string.attempt_public)
        settle()
        node(R.string.attempt_publish_title).assertDoesNotExist()
        assertTrue(history.history.value.items.single().isPublic)
        icon(R.string.attempt_change_visibility).performClick()
        node(R.string.attempt_hide_title).assertExists()
    }

    @Test
    fun `scoring stages refund and failure reasons are shown`() {
        val scoring = answer("scoring", AttemptStatus.SCORING).copy(stages = mapOf(
            AssessmentStage.ASR to StageStatus.DONE, AssessmentStage.PRONUNCIATION to StageStatus.SKIPPED,
            AssessmentStage.FEATURES to StageStatus.RUNNING, AssessmentStage.JUDGE to StageStatus.FAILED
        ))
        val failed = answer("failed", AttemptStatus.FAILED).copy(
            failureCode = "STAGE_TIMEOUT", refundedAt = "2026-01-01T10:00:00Z"
        )
        runBlocking { whenever(attempts.getAttemptDetail("scoring")).thenReturn(scoring) }
        openHistory(scoring, failed)
        node(R.string.mock_test_history_refunded).assertExists()
        node(R.string.assessment_failure_stage_timeout).assertExists()
        click(R.string.practice_history_recording_submitted)
        settle()
        listOf(R.string.attempt_stage_asr, R.string.attempt_stage_pronunciation,
            R.string.attempt_stage_features, R.string.attempt_stage_judge).forEach { node(it).assertExists() }
    }

    @Test
    fun `a band test shows its range and offers the widget`() {
        shadowOf(AppWidgetManager.getInstance(RuntimeEnvironment.getApplication())).setRequestPinAppWidgetSupported(true)
        openResult(result(SpeakingSessionType.PLACEMENT))
        text(label(R.string.level_test_range, "6.0–6.5")).assertExists()
        text(label(R.string.level_test_disclaimer, 6)).assertExists()
        node(R.string.path_widget_add).assertExists()
        node(R.string.assessment_result_estimated).assertExists()
        verify(viewed).markViewed("exam")
    }

    @Test
    fun `a mock test answer opens with its pronunciation and no widget offer`() {
        openResult(result())
        node(R.string.path_widget_add).assertDoesNotExist()
        text("Where do you live?").performScrollTo().performClick()
        settle()
        text("live").performScrollTo().performClick()
        settle()
        text("/live/").assertExists()
        icon(R.string.back).performClick()
        settle()
        text("/live/").assertDoesNotExist()
        text("Where do you live?").assertExists()
    }

    @Test
    fun `a pending result updates by itself`() {
        val vm = openResult(result().copy(result = null, status = SpeakingSessionStatus.PROCESSING))
        node(R.string.mock_test_result_processing).assertExists()
        runBlocking { whenever(exams.getSpeakingSession("exam")).thenReturn(result()) }
        ui.mainClock.advanceTimeBy(4_000)
        settle()
        node(R.string.mock_test_result_criteria).assertExists()
        assertNotNull(vm.uiState.value.gradedResult)
    }

    @Test
    fun `a failed exam names the question and the refund`() {
        openResult(result().copy(
            status = SpeakingSessionStatus.FAILED, result = null, refundedAt = "2026-01-01T10:00:00Z",
            failures = listOf(MockTestFailure(graded.id, "JOB_LOST"))
        ))
        node(R.string.mock_test_history_failed).assertExists()
        text(label(R.string.mock_test_failure_question, graded.order + 1, label(R.string.assessment_failure_lost))).assertExists()
        node(R.string.mock_test_history_refunded).assertExists()
        node(R.string.mock_test_check_session_again).assertDoesNotExist()
    }

    @Test
    fun `a result that fails to load can be retried`() {
        runBlocking {
            whenever(exams.getSpeakingSession("exam"))
                .thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(result())
        }
        val vm = track(MockTestResultVM(exams, attempts, viewed, audioFactory(attempts, voices, player)))
        render { MockTestResultScreen("exam", {}, vm) }
        settle()
        click(R.string.retry)
        settle()
        node(R.string.mock_test_result_overall).assertExists()
    }
}
