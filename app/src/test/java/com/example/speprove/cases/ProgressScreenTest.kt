package com.example.speprove.cases

import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.*
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.presentation.screens.progress.ProgressScreen
import com.example.speprove.presentation.screens.progress.ProgressVM
import com.example.speprove.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

class ProgressScreenTest : ComposeCase() {
    private val learning = mock<LearningPathUseCase>()
    private val tests = mutableListOf<String>()
    private val answers = mutableListOf<String>()

    @Before
    fun setup() = runBlocking<Unit> {
        whenever(learning.getLearningPath()).thenReturn(activePath())
        whenever(learning.getProgress()).thenReturn(LearningProgress(emptyList(), emptyList()))
        whenever(learning.getWeeks(any(), any())).thenReturn(pageOf())
    }

    private fun open() {
        val vm = track(ProgressVM(learning))
        render { ProgressScreen({}, tests::add, answers::add, vm) }
        settle()
    }

    private fun week(number: Int, fluency: Double, rate: Double) =
        ProgressWeek(number, bands(5.0, fluency), rate, 8.0)

    @Test
    fun `TC-AND-088 weekly scores and the diary open the chosen answer`() {
        val done = pathSession(
            pathTask("answer", done = true, result = bands(5.5), questionId = "q9"),
            state = PathSessionState.DONE, date = "2026-01-05"
        )
        val missed = pathSession(pathTask("missed"), state = PathSessionState.MISSED, date = "2026-01-07")
        runBlocking {
            whenever(learning.getProgress()).thenReturn(LearningProgress(
                listOf(ProgressTest("test-1", SpeakingSessionType.PLACEMENT, 5.0, "2026-01-01")),
                listOf(week(1, 5.0, 100.0), week(2, 6.0, 120.0))
            ))
            whenever(learning.getWeeks(any(), any())).thenReturn(pageOf(
                PathHistoryWeek("w1", 1, "2026-01-05", "2026-01-11", Criterion.FLUENCY, listOf(done, missed))
            ))
        }
        open()
        text(label(R.string.progress_gain_fluency, "1.0", 2)).assertExists()
        text(label(R.string.progress_gain_detail, "5.0", 1, "6.0", 2)).assertExists()
        text(label(R.string.progress_speed_value, 120)).performScrollTo().assertExists()
        ui.onNodeWithText("01/01/2026", substring = true).performScrollTo().performClick()
        assertEquals(listOf("test-1"), tests)
        click(R.string.progress_diary)
        settle()
        text(label(R.string.diary_week_focus, 1, 2, label(R.string.criterion_in_sentence_fluency))).assertExists()
        node(R.string.diary_missed).assertExists()
        click(R.string.diary_view_answer)
        assertEquals(listOf("q9"), answers)
    }

    @Test
    fun `TC-AND-101 empty progress does not show zero scores`() {
        open()
        node(R.string.progress_empty_title).assertExists()
        node(R.string.progress_no_tests).performScrollTo().assertExists()
        text("0.0").assertDoesNotExist()
        click(R.string.progress_diary)
        settle()
        node(R.string.diary_empty).assertExists()
    }

    @Test
    fun `TC-AND-102 progress and diary recover from a failed load`() {
        runBlocking {
            whenever(learning.getProgress()).thenAnswer { throw AppException.NetworkUnavailable }
                .thenReturn(LearningProgress(emptyList(), listOf(week(1, 5.0, 100.0))))
            whenever(learning.getWeeks(any(), any())).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(pageOf(
                PathHistoryWeek("w0", null, "2026-01-05", "2026-01-11", null, listOf(
                    pathSession(pathTask("open"), state = PathSessionState.OPEN),
                    pathSession(
                        pathTask("mock", PathTaskType.MOCK, done = true, result = bands(6.0), mockTestId = "mock-1"),
                        pathTask("words", PathTaskType.VOCAB, part = 2),
                        state = PathSessionState.STARTED
                    )
                ))
            ))
        }
        open()
        ui.onNodeWithText(label(R.string.progress_load_failed), substring = true).assertExists()
        click(R.string.retry)
        settle()
        node(R.string.progress_need_two_weeks).assertExists()
        click(R.string.progress_diary)
        settle()
        node(R.string.diary_load_failed).assertExists()
        click(R.string.retry)
        settle()
        node(R.string.diary_started).assertExists()
        node(R.string.diary_open).assertExists()
        click(R.string.diary_view_answer)
        assertEquals(listOf("mock-1"), tests)
        icon(R.string.path_tasks_hide).performClick()
        settle()
        node(R.string.diary_started).assertDoesNotExist()
    }

    @Test
    fun `TC-AND-103 a lower score is not reported as a gain`() {
        runBlocking {
            whenever(learning.getProgress()).thenReturn(LearningProgress(
                emptyList(), listOf(week(1, 6.0, 120.0), week(3, 5.5, 110.0))
            ))
        }
        open()
        text(label(R.string.progress_no_gain, 3, 1)).assertExists()
        text(label(R.string.progress_trend_down, 3, "0.5", 1)).performScrollTo().assertExists()
    }
}
