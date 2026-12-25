package com.example.speprove.cases

import android.appwidget.AppWidgetManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.*
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.screens.learningPath.GuestLearningPath
import com.example.speprove.presentation.screens.learningPath.LearningPathEvent
import com.example.speprove.presentation.screens.learningPath.LearningPathScreen
import com.example.speprove.presentation.screens.learningPath.LearningPathVM
import com.example.speprove.presentation.screens.onboarding.OnboardingScreen
import com.example.speprove.presentation.screens.onboarding.OnboardingVM
import com.example.speprove.testing.*
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

class LearningPathScreenTest : ComposeCase() {
    private val learning = mock<LearningPathUseCase>()
    private val questions = mock<QuestionUseCase>()
    private val account = mock<AccountUseCase>()
    private val tokens = mock<TokenStorage>()
    private val store by lazy { LearningPathStore(QuietContext(RuntimeEnvironment.getApplication()), tokens) }
    private val events = mutableListOf<LearningPathEvent>()
    private val openedResults = mutableListOf<String>()
    private val levelTests = mutableListOf<String>()
    private var forecastOpened = 0
    private var progressOpened = 0
    private lateinit var vm: LearningPathVM

    @Before
    fun setup() {
        whenever(tokens.getAccountId()).thenReturn("an")
        whenever(tokens.accountSessionGeneration()).thenReturn(1L)
        whenever(tokens.getAccountIdForSession(1L)).thenReturn("an")
        runBlocking {
            whenever(account.getProfile()).thenReturn(user())
            whenever(learning.getPaceOptions(anyOrNull(), any())).thenReturn(paceOptions())
            whenever(questions.getPracticeQuestionDetail(any())).thenAnswer {
                PracticeQuestionDetail(question(it.getArgument(0), 1), "forecast")
            }
        }
    }

    private fun serve(first: LearningPath, vararg next: LearningPath) = runBlocking {
        whenever(learning.getLearningPath()).thenReturn(first, *next)
    }

    private fun openPath(onNextTaskStarted: (() -> Unit)? = null) {
        createPath()
        render { PathScreen(onNextTaskStarted) }
        settle()
    }

    private fun createPath() {
        vm = track(LearningPathVM(learning, questions, account, store))
    }

    @androidx.compose.runtime.Composable
    private fun PathScreen(onNextTaskStarted: (() -> Unit)? = null) = LearningPathScreen(
        events::add, { forecastOpened++ }, { progressOpened++ }, openedResults::add, onNextTaskStarted, vm
    )

    private fun openSurvey() {
        val survey = track(OnboardingVM(learning))
        createPath()
        var answering by mutableStateOf(true)
        render {
            if (answering) OnboardingScreen({ answering = false }, { levelTests += it; answering = false }, survey)
            else PathScreen()
        }
    }

    private fun answerSurvey(times: Int = 4) = repeat(times) {
        click(R.string.survey_next)
        settle()
    }

    private fun waitForScore() {
        shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(9))
        settle()
    }

    private fun toast() = ShadowToast.getTextOfLatestToast()

    @Test
    fun `TC-AND-082 survey without a band offers the free test and starts from its result`() {
        runBlocking {
            whenever(learning.saveGoal(any())).thenReturn(starterPath(0))
            whenever(learning.startLevelTest()).thenReturn("placement")
        }
        serve(activePath(milestones = milestones(5.5, 6.0, 6.5), goal = studyGoal(6.5)))
        openSurvey()
        node(R.string.survey_band_title).assertExists()
        answerSurvey()
        node(R.string.survey_pace_title).assertExists()
        click(R.string.survey_next)
        settle()
        click(R.string.survey_test_start)
        settle()
        assertEquals(listOf("placement"), levelTests)
        runBlocking { verify(learning).saveGoal(SaveGoalParams(6.5, null, listOf(1, 3, 5), Pace.NORMAL, null)) }
        click(R.string.path_view_journey)
        settle()
        text(label(R.string.path_milestone, "5.5")).assertExists()
        assertEquals(5.0, vm.uiState.value.path?.level?.overall)
        assertEquals(20, vm.uiState.value.path?.balance)
    }

    @Test
    fun `TC-AND-083 a known band opens the path with every milestone to the goal`() {
        val path = activePath()
        runBlocking { whenever(learning.saveGoal(any())).thenReturn(path) }
        serve(path)
        openSurvey()
        click(R.string.survey_band_known)
        text("5.0").assertExists()
        answerSurvey(1)
        text("6.0").assertIsSelected()
        answerSurvey(3)
        text(label(R.string.survey_pace_estimate, 30, 12, 60)).assertExists()
        click(R.string.survey_finish)
        settle()
        runBlocking { verify(learning).saveGoal(SaveGoalParams(6.0, null, listOf(1, 3, 5), Pace.NORMAL, 5.0)) }
        click(R.string.path_view_journey)
        settle()
        text(label(R.string.path_milestone, "5.5")).assertExists()
        node(R.string.path_goal).assertExists()
        text(label(R.string.path_weeks, 7)).assertExists()
    }

    @Test
    fun `TC-AND-084 starter questions count down only after the answer is scored`() {
        runBlocking { whenever(learning.saveGoal(any())).thenReturn(starterPath(0)) }
        serve(starterPath(0, scoring = true), starterPath(1))
        openSurvey()
        answerSurvey(5)
        click(R.string.survey_test_later)
        settle()
        text(label(R.string.path_starter_message, 5)).assertExists()
        waitForScore()
        text(label(R.string.path_starter_message, 4)).assertExists()
        text(label(R.string.path_starter_answer, 2)).performClick()
        settle()
        assertEquals(1, events.filterIsInstance<LearningPathEvent.OpenQuestion>().size)
    }

    @Test
    fun `TC-AND-085 answer then redo keeps both scores`() {
        val redo = pathTask("redo", PathTaskType.REDO)
        val answered = pathTask("answer", done = true, result = bands(5.5))
        serve(
            activePath(pathSession(pathTask("answer"), redo)),
            activePath(pathSession(pathTask("answer", scoring = true), redo)),
            activePath(pathSession(answered, redo)),
            activePath(pathSession(
                answered, pathTask("redo", PathTaskType.REDO, done = true, result = bands(6.0), firstResult = bands(5.5))
            ))
        )
        openPath()
        node(R.string.path_session_today).assertExists()
        text(label(R.string.path_session_start, 3)).performClick()
        settle()
        assertEquals(LearningPathEvent.OpenQuestion("forecast", "source-q1", 1, false), events.last())
        ui.runOnIdle { vm.startRefreshing() }
        settle()
        node(R.string.path_scoring_last).assertIsNotEnabled()
        click(R.string.path_tasks_show)
        settle()
        node(R.string.path_task_scoring).assertExists()
        waitForScore()
        node(R.string.path_task_scoring).assertDoesNotExist()
        text(label(R.string.path_session_continue, 3)).performClick()
        settle()
        ui.runOnIdle { vm.startRefreshing() }
        settle()
        ui.onNodeWithContentDescription(label(R.string.path_task_improved, "5.5", "6.0")).assertExists()
    }

    @Test
    fun `TC-AND-086 words open the right question and finish without spending credits`() {
        val words = pathTask("words", PathTaskType.VOCAB, points = 0, questionId = "q7")
        serve(activePath(pathSession(words)))
        runBlocking {
            whenever(learning.completeTask("words")).thenReturn(activePath(pathSession(words.copy(done = true))))
        }
        openPath()
        click(R.string.path_words_open)
        settle()
        assertEquals(LearningPathEvent.OpenQuestion("forecast", "source-q7", 1, true), events.last())
        click(R.string.path_words_done)
        settle()
        node(R.string.path_words_done).assertDoesNotExist()
        assertTrue(vm.uiState.value.path!!.session!!.tasks.single().done)
        assertEquals(20, vm.uiState.value.path?.balance)
    }

    @Test
    fun `TC-AND-087 goal estimate changes before saving and finished sessions stay`() {
        val updated = activePath(goal = studyGoal(6.5, listOf(1, 2, 3, 5)), milestones = milestones(5.5, 6.0, 6.5))
        serve(activePath())
        runBlocking { whenever(learning.saveGoal(any())).thenReturn(updated) }
        openPath()
        icon(R.string.path_adjust).performClick()
        settle()
        text(label(R.string.goal_estimate_title, "6.0", 24)).performScrollTo().assertExists()
        ui.onNodeWithContentDescription(label(R.string.goal_band_higher, label(R.string.goal_band_target)))
            .performScrollTo().performClick()
        val tuesday = RuntimeEnvironment.getApplication().resources.getStringArray(R.array.weekdays)[1]
        ui.onNodeWithContentDescription(tuesday).performScrollTo().performClick()
        settle()
        text(label(R.string.goal_estimate_title, "6.5", 18)).performScrollTo().assertExists()
        text(label(R.string.goal_estimate_credits, 80)).assertExists()
        node(R.string.goal_save).performScrollTo().performClick()
        settle()
        runBlocking { verify(learning).saveGoal(SaveGoalParams(6.5, null, listOf(1, 2, 3, 5), Pace.NORMAL, null)) }
        assertEquals(label(R.string.goal_saved), toast())
        assertEquals(StopState.DONE, vm.uiState.value.path!!.step!!.stops.first().state)
        click(R.string.path_view_journey)
        settle()
        text(label(R.string.path_milestone, "6.0")).assertExists()
        node(R.string.path_goal).assertExists()
    }

    @Test
    fun `TC-AND-089 loading failure can be retried`() {
        runBlocking {
            whenever(learning.getLearningPath()).thenAnswer { throw AppException.NetworkUnavailable }.thenReturn(activePath())
        }
        openPath()
        ui.onNodeWithText(label(R.string.path_load_failed), substring = true).assertExists()
        click(R.string.retry)
        settle()
        node(R.string.path_session_today).assertExists()
    }

    @Test
    fun `TC-AND-090 survey keeps answers when going back and when saving fails`() {
        runBlocking { whenever(learning.saveGoal(any())).thenAnswer { throw AppException.NetworkUnavailable } }
        serve(LearningPath(PathStage.SURVEY))
        openSurvey()
        answerSurvey(1)
        text("7.5").performClick()
        answerSurvey(1)
        click(R.string.survey_exam_dated)
        node(R.string.survey_next).assertIsNotEnabled()
        click(R.string.goal_exam_choose)
        settle()
        click(R.string.goal_date_cancel)
        settle()
        click(R.string.survey_exam_open)
        click(R.string.survey_previous)
        settle()
        text("7.5").assertIsSelected()
        answerSurvey(2)
        text(label(R.string.survey_days_minimum, 3)).assertExists()
        val days = RuntimeEnvironment.getApplication().resources.getStringArray(R.array.weekdays)
        ui.onNodeWithContentDescription(days[0]).performClick()
        text(label(R.string.survey_days_minimum, 3)).assertExists()
        ui.onNodeWithContentDescription(days[6]).performClick()
        text(label(R.string.survey_days_count, 4)).assertExists()
        answerSurvey(1)
        click(R.string.path_pace_fast)
        click(R.string.survey_next)
        settle()
        assertEquals(label(R.string.survey_save_failed), toast())
        node(R.string.survey_pace_title).assertExists()
        runBlocking { verify(learning).saveGoal(SaveGoalParams(7.5, null, listOf(1, 3, 5, 7), Pace.FAST, null)) }
    }

    @Test
    fun `TC-AND-091 a new account is invited to the survey once`() {
        serve(LearningPath(PathStage.SURVEY))
        openPath()
        node(R.string.path_survey_title).assertExists()
        assertEquals(listOf<LearningPathEvent>(LearningPathEvent.OpenSurvey), events)
        ui.runOnIdle { vm.startRefreshing() }
        settle()
        assertEquals(1, events.size)
        click(R.string.path_survey_start)
        assertEquals(2, events.size)
    }

    @Test
    fun `TC-AND-092 a passed exam date and a tight schedule both lead to the goal`() {
        serve(activePath(session = null).copy(
            stage = PathStage.PAUSED, step = null, milestones = emptyList(), tight = TightSchedule(5.5),
            goal = studyGoal(examDate = "2026-01-01")
        ))
        openPath()
        node(R.string.path_paused_title).assertExists()
        node(R.string.path_tight_title).performClick()
        settle()
        text(label(R.string.path_tight_reachable, "5.5")).assertExists()
        click(R.string.path_goal_adjust)
        settle()
        node(R.string.goal_message).assertExists()
        assertNull(vm.uiState.value.goalDraft?.goal?.examDate)
    }

    @Test
    fun `TC-AND-093 a scoring milestone test opens its result and a suggested band fills the goal`() {
        serve(activePath().copy(
            test = LevelTest(SpeakingSessionType.MILESTONE, LevelTestState.SCORING, "milestone-1"), suggestedBand = 5.5
        ))
        openPath()
        ui.onNodeWithText("(+1)", substring = true).performClick()
        settle()
        node(R.string.level_test_scoring).assertExists()
        click(R.string.level_test_scoring_open)
        settle()
        assertEquals(listOf("milestone-1"), openedResults)
        ui.onNodeWithText("(+1)", substring = true).performClick()
        settle()
        text(label(R.string.path_hint_action, "5.5")).performScrollTo().performClick()
        settle()
        assertEquals(5.5, vm.uiState.value.goalDraft?.speakingBand)
    }

    @Test
    fun `TC-AND-094 a passed milestone is celebrated once`() {
        serve(activePath().copy(news = listOf(
            PathNews("step-1", PathNewsType.STEP_DONE, 20, "2026-01-01", null),
            PathNews("passed", PathNewsType.MILESTONE_PASSED, 50, "2026-01-02",
                PassedMilestone(4.5, 5.0, 6, 18, Criterion.LEXICAL))
        )))
        openPath()
        text(label(R.string.path_milestone_title, "5.0", "An")).assertExists()
        text(label(R.string.path_milestone_way, "4.5", "5.0", 6, 18)).assertExists()
        text(label(R.string.path_milestone_continue, "5.5")).performScrollTo().performClick()
        settle()
        assertEquals(setOf("step-1", "passed"), store.readSeenNews())
        ui.runOnIdle { vm.startRefreshing() }
        settle()
        assertNull(vm.uiState.value.passedMilestone)
    }

    @Test
    fun `TC-AND-095 the widget is offered once when the path is ready`() {
        shadowOf(AppWidgetManager.getInstance(RuntimeEnvironment.getApplication())).setRequestPinAppWidgetSupported(true)
        store.save(LearningPath(PathStage.SURVEY), 1L)
        store.save(activePath(), 1L)
        assertTrue(store.shouldOfferWidget)
        serve(activePath())
        openPath()
        node(R.string.widget_offer_title).assertExists()
        click(R.string.widget_offer_later)
        settle()
        node(R.string.widget_offer_title).assertDoesNotExist()
        assertFalse(store.shouldOfferWidget)
        val saved = requireNotNull(store.read())
        assertEquals(PathStage.ACTIVE, saved.stage)
        assertEquals("Do you like q1?", saved.nextQuestion)
    }

    @Test
    fun `TC-AND-096 a silent placement test can be repeated from the starter week`() {
        serve(starterPath(2, test = LevelTest(SpeakingSessionType.PLACEMENT, LevelTestState.SILENT, "old")))
        runBlocking { whenever(learning.startLevelTest()).thenReturn("again") }
        openPath()
        click(R.string.path_starter_faster)
        settle()
        node(R.string.path_starter_test_silent).assertExists()
        click(R.string.level_test_repeat)
        settle()
        assertEquals(LearningPathEvent.OpenLevelTest("again", SpeakingSessionType.PLACEMENT), events.last())
        click(R.string.path_starter_faster)
        settle()
        click(R.string.path_starter_enter_band)
        settle()
        node(R.string.goal_band_unset).assertExists()
    }

    @Test
    fun `TC-AND-097 other sessions on the road can be viewed and closed`() {
        serve(activePath())
        openPath()
        ui.onNodeWithContentDescription("${label(R.string.path_session_number, 2)}, ${label(R.string.path_done)}").performClick()
        settle()
        node(R.string.path_session_done).assertExists()
        ui.onNodeWithContentDescription(label(R.string.path_session_number, 4)).performClick()
        settle()
        node(R.string.path_session_later).assertExists()
        ui.onNodeWithContentDescription("${label(R.string.path_session_number, 1)}, ${label(R.string.path_done)}").performClick()
        settle()
        click(R.string.path_tasks_show)
        settle()
        text(label(R.string.path_task_question, 1, "Do you like q1?")).assertExists()
        click(R.string.path_session_next)
        settle()
        node(R.string.path_session_today).assertExists()
    }

    @Test
    fun `TC-AND-098 the widget shortcut starts the next task or reports a failure`() {
        var started = 0
        serve(activePath(pathSession(pathTask("mock", PathTaskType.MOCK))))
        openPath { started++ }
        assertEquals(1, started)
        assertEquals(LearningPathEvent.OpenMockTest(SpeakingSessionType.MOCK_PART_1), events.last())
        runBlocking { whenever(questions.getPracticeQuestionDetail(any())).thenAnswer { throw AppException.NetworkUnavailable } }
        ui.runOnIdle { vm.openTask(pathTask("answer")) }
        settle()
        assertEquals(label(R.string.path_open_failed), toast())
        assertFalse(vm.uiState.value.isBusy)
    }

    @Test
    fun `TC-AND-099 failed goal saving keeps the draft open`() {
        val examDate = "2099-06-15"
        serve(activePath(goal = studyGoal(examDate = examDate)).copy(
            level = PathLevel(5.0, LevelSource.ENTERED),
            test = LevelTest(SpeakingSessionType.PLACEMENT, LevelTestState.AVAILABLE, null)
        ))
        runBlocking {
            whenever(learning.saveGoal(any())).thenAnswer { throw AppException.NetworkUnavailable }
            whenever(learning.startLevelTest()).thenReturn("check")
        }
        openPath()
        icon(R.string.path_adjust).performClick()
        settle()
        assertEquals(examDate, vm.uiState.value.goalDraft?.goal?.examDate)
        node(R.string.goal_exam_clear).performScrollTo().performClick()
        settle()
        assertNull(vm.uiState.value.goalDraft?.goal?.examDate)
        node(R.string.goal_save).performScrollTo().performClick()
        settle()
        assertEquals(label(R.string.goal_save_failed), toast())
        assertNotNull(vm.uiState.value.goalDraft)
        node(R.string.path_check_band).performScrollTo().performClick()
        settle()
        assertEquals(LearningPathEvent.OpenLevelTest("check", SpeakingSessionType.PLACEMENT), events.last())
    }

    @Test
    fun `TC-AND-100 a guest is asked to sign in`() {
        var logins = 0
        render { GuestLearningPath { logins++ } }
        node(R.string.path_guest_title).assertExists()
        click(R.string.guest_login)
        assertEquals(1, logins)
    }
}
