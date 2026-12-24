package com.example.speprove.cases

import android.Manifest
import android.content.pm.PackageManager
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import com.example.speprove.R
import com.example.speprove.data.audio.AudioPlayer
import com.example.speprove.data.audio.AudioPlayerState
import com.example.speprove.data.audio.AudioRecorder
import com.example.speprove.data.local.PracticeBookmark
import com.example.speprove.data.local.PracticeProgressStore
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.*
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastTopic
import com.example.speprove.domain.models.forecast.Topic
import com.example.speprove.domain.models.question.CueCardRef
import com.example.speprove.domain.models.question.PracticeQuestionDetail
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.domain.params.attempt.CreateAttemptParams
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.domain.useCases.ForecastUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.domain.useCases.VocabularySuggestionsUseCase
import com.example.speprove.domain.useCases.VoiceUseCase
import com.example.speprove.presentation.screens.forecast.ForecastsScreen
import com.example.speprove.presentation.screens.forecast.ForecastsVM
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsScreen
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsVM
import com.example.speprove.presentation.screens.practice.PracticeScreen
import com.example.speprove.presentation.screens.practice.PracticeVM
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryScreen
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryVM
import com.example.speprove.testing.*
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
import java.time.Duration

class PracticeScreenTest : ComposeCase() {
    @get:Rule val files = TemporaryFolder()
    private val questions = mock<QuestionUseCase>()
    private val player = mock<AudioPlayer>()
    private val recorder = mock<AudioRecorder>()
    private val attempts = mock<AttemptUseCase>()
    private val credits = TestCredits(balance = 5)
    private val words = mock<VocabularySuggestionsUseCase>()
    private val voices = mock<VoiceUseCase>()
    private val progress = mock<PracticeProgressStore>()
    private val forecasts = mock<ForecastUseCase>()
    private val travel = ForecastTopic("topic", 1, Topic("t", "Travel", "travel"))
    private val music = ForecastTopic("music", 2, Topic("m", "Music", "music"))
    private val winter = Forecast("winter", "Forecast Q1 2026", null)
    private val summer = Forecast("summer", "Forecast Q3 2026", null)
    private val first = question("q1", 1)
    private val second = question("q2", 2)
    private val older = answer("old", preview = "Old answer")
    private val processing = answer("new", AttemptStatus.SCORING)
    private lateinit var vm: PracticeVM
    private lateinit var history: PracticeHistoryVM
    private var historyId by mutableStateOf<String?>(null)

    private fun practice() = track(PracticeVM(questions, player, recorder, attempts, voices, words, progress, credits.useCase))

    @Before
    fun setup() {
        whenever(player.state).thenReturn(MutableStateFlow(AudioPlayerState()))
        runBlocking {
            whenever(voices.getPreferredVoiceId()).thenReturn("v1")
            whenever(questions.getAudioQuestion(any(), eq("v1"))).thenAnswer { "audio-" + it.getArgument<String>(0) }
            whenever(questions.getQuestionPage(any())).thenReturn(pageOf(first, second))
            whenever(questions.getPracticeQuestionDetail(first.id))
                .thenReturn(PracticeQuestionDetail(first, winter.id, travel.id, nextId = second.id))
            whenever(questions.getPracticeQuestionDetail(second.id))
                .thenReturn(PracticeQuestionDetail(second, winter.id, travel.id, prevId = first.id))
            whenever(forecasts.getListForecast(any(), any(), any(), any())).thenAnswer { call ->
                pageOf(*listOf(winter, summer).filter { it.name.contains(call.getArgument<String>(2)) }.toTypedArray())
            }
            whenever(forecasts.getListForecastTopic(eq(winter.id), any(), any(), any())).thenAnswer { call ->
                pageOf(*listOf(travel, music).filter { it.topic.name.contains(call.getArgument<String>(3)) }.toTypedArray())
            }
            whenever(attempts.getListAttempt(eq(first.questionId), any(), any())).thenReturn(pageOf(processing, older))
            whenever(attempts.getListAttempt(eq(second.questionId), any(), any())).thenReturn(pageOf())
            whenever(attempts.getAttemptDetail(older.id)).thenReturn(older.copy(transcript = "Old answer"))
        }
        vm = practice()
        val factory = audioFactory(attempts, voices, player)
        history = track(PracticeHistoryVM(attempts, factory, mock {
            on { updates(any()) } doReturn kotlinx.coroutines.flow.emptyFlow()
        }))
    }

    @Composable
    private fun Exercise(topic: String = travel.id, category: String? = null) {
        val id = historyId
        if (id == null) {
            PracticeScreen({}, onPaymentClick = { fail("Unexpected top-up") }, onHistoryClick = { historyId = it },
                onLeaderboardClick = {}, practiceVM = vm, forecastId = winter.id,
                part1TopicId = topic, part2Category = category, part = if (category == null) "1" else "2")
        } else {
            PracticeHistoryScreen(id, { historyId = null }, history)
        }
    }

    private fun topics(fromForecast: Boolean = false) {
        val library = track(ForecastsVM(forecasts, progress))
        val topics = track(ForecastTopicsVM(forecasts))
        var selected by mutableStateOf(if (fromForecast) null else winter)
        var topic by mutableStateOf<ForecastTopic?>(null)
        var category by mutableStateOf<String?>(null)
        render {
            val current = selected
            when {
                current == null -> ForecastsScreen(library, {}, { selected = it })
                topic == null && category == null -> ForecastTopicsScreen(current.id, current.name, topics, {},
                    { topic = it }, { category = it })
                else -> Exercise(topic?.id.orEmpty(), category)
            }
        }
    }

    @Test
    fun `TC-AND-UI-003 search forecasts then Part 1 topics and open Travel`() {
        topics(fromForecast = true)
        click(R.string.search)
        field().performTextInput("Q1")
        advanceMainLooper()
        text(summer.name).assertDoesNotExist()
        text(winter.name).performClick()
        click(R.string.forecast_topics_view_all)
        field().performTextInput("Travel")
        advanceMainLooper()
        text("Music").assertDoesNotExist()
        ui.onNode(hasText("Travel") and !hasSetTextAction()).performClick()
        text(first.content).assertExists()
        runBlocking { verify(questions).getQuestionPage(argThat { forecastId == winter.id && topicId == travel.id && part == 1 }) }
    }

    @Test
    fun `TC-AND-UI-004 open the second follow up question for a Part 2 cue card`() {
        val children = listOf(question("a", 1, 3, "Why travel?"), question("b", 2, 3, "How often?"))
        val cue = question("trip", 1, 2, "A trip").copy(category = "event")
        val parent = CueCardRef(cue.id, cue.questionId, cue.content)
        runBlocking {
            whenever(questions.getQuestionPage(any())).thenReturn(pageOf(cue))
            whenever(questions.getPracticeQuestionDetail(cue.id)).thenReturn(PracticeQuestionDetail(cue, winter.id))
            whenever(questions.getFollowUps(winter.id, cue.questionId)).thenReturn(children)
            whenever(questions.getPracticeQuestionDetail(children.first().id))
                .thenReturn(PracticeQuestionDetail(children.first(), winter.id, parent = parent, nextId = children.last().id))
            whenever(questions.getPracticeQuestionDetail(children.last().id))
                .thenReturn(PracticeQuestionDetail(children.last(), winter.id, parent = parent, prevId = children.first().id))
        }
        topics()
        text("Event").performClick()
        text(cue.content).performClick()
        text(label(R.string.practice_question_part, 3)).performClick()
        click(R.string.practice_part1_list_title)
        assertEquals(children, vm.uiState.value.followUps)
        text(children.last().content).performClick()
        settle()
        icon(R.string.practice_show_question).performClick()
        text(children.last().content).assertIsDisplayed()
        assertEquals(children.last().id, vm.uiState.value.selectedQuestion?.id)
        assertEquals(cue.id, vm.uiState.value.detail?.parent?.id)
    }

    @Test
    fun `TC-AND-UI-005 clear an unmatched topic query and recover Travel`() {
        topics()
        click(R.string.forecast_topics_view_all)
        field().performTextInput("ZZZ999")
        advanceMainLooper()
        node(R.string.forecast_topic_search_empty).assertExists()
        text("Travel").assertDoesNotExist()
        field().performTextClearance()
        advanceMainLooper()
        text("Travel").performClick()
        text(second.content).assertExists()
    }

    @Test
    fun `TC-AND-UI-006 resume restores the bookmarked second question`() {
        var bookmark: PracticeBookmark? = null
        doAnswer { bookmark = it.getArgument(0) }.whenever(progress).save(any())
        whenever(progress.read()).thenAnswer { bookmark }
        val library = track(ForecastsVM(forecasts, progress))
        val resumed = practice()
        var showLibrary by mutableStateOf(false)
        var target by mutableStateOf<PracticeBookmark?>(null)
        render {
            val selected = target
            when {
                selected != null -> PracticeScreen({}, onHistoryClick = {}, onLeaderboardClick = {}, practiceVM = resumed,
                    forecastId = selected.forecastId, targetId = selected.forecastQuestionId)
                showLibrary -> ForecastsScreen(library, { target = it }, {})
                else -> Exercise()
            }
        }
        text(second.content).performClick()
        settle()
        showLibrary = true
        text(second.content).performClick()
        settle()
        assertEquals(winter.id, target?.forecastId)
        assertEquals(second.id, resumed.uiState.value.selectedQuestion?.id)
    }

    @Test
    fun `TC-AND-UI-007 changing questions releases previous audio before playing the next`() {
        render { Exercise() }
        text(second.content).performClick()
        settle()
        clearInvocations(player)
        icon(R.string.practice_play_question).performClick()
        click(R.string.practice_previous_question)
        settle()
        inOrder(player) {
            verify(player).play("audio-source-q2")
            verify(player).release()
            verify(player).play("audio-source-q1")
        }
        icon(R.string.practice_show_question).performClick()
        assertEquals(first, vm.uiState.value.selectedQuestion)
        text(first.content).assertExists()
    }

    @Test
    @Suppress("DEPRECATION")
    fun `TC-AND-UI-008 denied microphone shows recovery without recording`() {
        val application = shadowOf(RuntimeEnvironment.getApplication())
        application.denyPermissions(Manifest.permission.RECORD_AUDIO)
        render { Exercise() }
        text(first.content).performClick()
        icon(R.string.practice_start_recording).performClick()
        ui.runOnIdle {
            val request = shadowOf(ui.activity).lastRequestedPermission
            assertEquals(Manifest.permission.RECORD_AUDIO, request.requestedPermissions.single())
            ui.activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions,
                intArrayOf(PackageManager.PERMISSION_DENIED))
        }
        settle()
        node(R.string.practice_microphone_permission_required).assertExists()
        icon(R.string.practice_start_recording).performClick()
        verify(recorder, never()).startRecording()
        assertNull(vm.uiState.value.recordedAudio)
    }

    @Test
    fun `TC-AND-INT-005 choosing later dismisses the credit prompt and keeps the recording`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val file = files.newFile("deferred.m4a").apply { writeBytes(ByteArray(4096)) }
        whenever(recorder.stopRecording()).thenReturn(file)
        runBlocking {
            whenever(attempts.uploadAudio(file)).thenReturn("deferred")
            whenever(attempts.createAttempt(any())).thenAnswer {
                if (credits.balance < 5) throw AppException.InsufficientBalance
                "accepted"
            }
        }
        render { Exercise() }
        text(first.content).performClick()
        icon(R.string.practice_start_recording).performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        settle()
        icon(R.string.practice_stop_recording).performClick()
        credits.balance = 4
        click(R.string.submit)
        node(R.string.insufficient_balance_title).assertExists()
        click(R.string.insufficient_balance_later)
        settle()
        node(R.string.insufficient_balance_title).assertDoesNotExist()
        assertNull(historyId)
        assertEquals(file, vm.uiState.value.recordedAudio)
        assertEquals(first, vm.uiState.value.selectedQuestion)
    }

    @Test
    fun `TC-AND-UI-010 submitting opens history of the recorded question once`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val audio = files.newFile("test.m4a").apply { writeBytes(ByteArray(4096)) }
        whenever(recorder.stopRecording()).thenReturn(audio)
        runBlocking {
            whenever(attempts.uploadAudio(audio)).thenReturn("uploaded")
            whenever(attempts.createAttempt(any())).thenReturn(processing.id)
        }
        render { Exercise() }
        text(first.content).performClick()
        icon(R.string.practice_start_recording).performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        settle()
        icon(R.string.practice_stop_recording).performClick()
        click(R.string.submit)
        settle()
        assertEquals(first.questionId, historyId)
        text("Old answer").assertExists()
        node(R.string.attempt_status_processing).assertExists()
        assertEquals(2, history.history.value.items.size)
        runBlocking { verify(attempts).createAttempt(CreateAttemptParams(null, first.questionId, "uploaded")) }
    }

    @Test
    fun `TC-AND-UI-011 swipe both vocabulary cards restart and dismiss`() {
        val cards = listOf("trip", "journey").map {
            VocabularySuggestion(it, first.questionId, it, VocabularySuggestionKind.WORD, "Meaning $it",
                "Example $it", VocabularySuggestionLevel.BASIC, "audio-$it")
        }
        runBlocking { whenever(words.getSuggestions(first.questionId)).thenReturn(cards) }
        render { Exercise() }
        text(first.content).performClick()
        icon(R.string.practice_question_hints).performClick()
        for (card in cards) {
            text(card.text).assertExists()
            text(card.meaning).assertExists()
            text("“${card.example}”").assertExists()
            ui.onAllNodesWithText(label(R.string.vocabulary_type_word)).onFirst().assertExists()
            text(card.meaning).performTouchInput { swipe(center, centerRight + androidx.compose.ui.geometry.Offset(600f, 0f)) }
            settle()
        }
        click(R.string.practice_suggestion_restart)
        text("trip").assertExists()
        icon(R.string.close).performClick()
        settle()
        assertFalse(vm.uiState.value.showSuggestionDialog)
        assertEquals(first.id, vm.uiState.value.selectedQuestion?.id)
    }

    @Test
    fun `TC-AND-UI-012 history switches to the second question without stale attempts`() {
        render { Exercise() }
        text(first.content).performClick()
        icon(R.string.practice_question_history).performClick()
        text("Old answer").performClick()
        settle()
        assertEquals(2, history.history.value.items.size)
        assertEquals(older.id, history.detail.currentAttempt?.id)
        icon(R.string.back).performClick()
        click(R.string.practice_next_question)
        icon(R.string.practice_question_history).performClick()
        settle()
        node(R.string.practice_history_empty).assertExists()
        text("Old answer").assertDoesNotExist()
        assertEquals(second.questionId, historyId)
    }

    private fun feedback() {
        val grammar = AssessmentIssue("he go", "he goes", "Agreement", IssueSeverity.MAJOR, 0, 1, AlignmentStatus.ALIGNED, 1.0)
        val lexical = AssessmentIssue("good", "excellent", "Specific wording", IssueSeverity.MINOR, 3, 3, AlignmentStatus.ALIGNED, 1.0)
        val graded = older.copy(
            transcript = "he go somewhere good",
            evaluation = Evaluation(SimpleCriterionEvaluation(6.0, null, null, null), null,
                IssueCriterionEvaluation(6.5, listOf(lexical), null, null, null),
                IssueCriterionEvaluation(5.5, listOf(grammar), null, null, null), 6.5, null, null),
            fluencyMetrics = FluencyMetrics(15.0, 4, null, null, 1, 1, null, null, null,
                listOf(FluencyPause(1.0, 2.2, 1.2, 1)))
        )
        val other = answer("other", preview = "Another answer").copy(transcript = "Next")
        runBlocking {
            whenever(attempts.getListAttempt(eq(first.questionId), any(), any())).thenReturn(pageOf(graded, other))
            whenever(attempts.getAttemptDetail(graded.id)).thenReturn(graded)
            whenever(attempts.getAttemptDetail(other.id)).thenReturn(other)
        }
        render { PracticeHistoryScreen(first.questionId, {}, history) }
        text("Old answer").performClick()
        settle()
    }

    private fun openIssue(offset: Int) {
        val transcript = text("he go somewhere good")
        val results = mutableListOf<TextLayoutResult>()
        transcript.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val position = results.single().getBoundingBox(offset).center
        transcript.performTouchInput { click(position) }
        settle()
    }

    @Test
    fun `TC-AND-UI-013 pause after go and grammar correction at the matching span`() {
        feedback()
        click(R.string.fluency)
        val marker = ui.onNode(hasClickAction() and isEnabled() and hasAnySibling(hasText("go")))
        val after = text("go").fetchSemanticsNode().boundsInRoot
        val before = text("somewhere").fetchSemanticsNode().boundsInRoot
        val pause = marker.fetchSemanticsNode().boundsInRoot
        assertTrue(pause.center.x in after.right..before.left)
        marker.performClick()
        node(R.string.fluency_pause).assertExists()
        marker.performClick()
        click(R.string.grammar)
        openIssue(3)
        ui.onNodeWithText("he goes", substring = true).assertExists()
        text("Agreement").assertExists()
    }

    @Test
    fun `TC-AND-UI-015 switching attempts clears the vocabulary feedback panel`() {
        feedback()
        click(R.string.vocabulary)
        openIssue(17)
        ui.onNodeWithText("excellent", substring = true).assertExists()
        ui.runOnIdle { history.expandItem("other") }
        settle()
        assertEquals("other", history.detail.currentAttempt?.id)
        ui.onNodeWithText("excellent", substring = true).assertDoesNotExist()
        text("Specific wording").assertDoesNotExist()
    }
}
