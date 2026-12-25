package com.example.speprove.cases

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathSnapshot
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.models.learningPath.*
import com.example.speprove.presentation.common.utils.todayIso
import com.example.speprove.presentation.widget.*
import com.example.speprove.testing.*
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "vi-rVN")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetTest {
    private val app = RuntimeEnvironment.getApplication()
    private val resources = app.resources
    private val today = "2026-01-07"
    private val path = LearningPathSnapshot(
        stage = PathStage.ACTIVE, order = 3, date = today, taskCount = 4, tasksDone = 1, minutes = 20,
        isScoring = false, sessionsDone = 2, sessionsPlanned = 3, starterLeft = 0, level = 5.0, targetBand = 6.0,
        lastDoneDate = null, nextTaskType = PathTaskType.ANSWER, nextPart = 1, nextWordCount = 12,
        nextQuestion = "Do you like music?"
    )

    private fun label(id: Int, vararg args: Any) = resources.getString(id, *args)
    private fun show(path: LearningPathSnapshot?, hour: Int = 12, small: Boolean = false, signedIn: Boolean = true) =
        WidgetContentBuilder(resources, today, hour, small).build(path, signedIn)

    @Test
    fun `the widget invites the learner until a path is ready`() {
        assertEquals(label(R.string.widget_signed_out), show(null, signedIn = false).text)
        assertEquals(label(R.string.widget_no_path), show(null).text)
        assertEquals(label(R.string.widget_survey), show(path.copy(stage = PathStage.SURVEY)).text)
        assertEquals(label(R.string.widget_paused), show(path.copy(stage = PathStage.PAUSED)).text)
        val starter = show(path.copy(stage = PathStage.STARTER, starterLeft = 2))
        assertEquals(label(R.string.widget_starter, 2), starter.text)
        assertEquals(HikerPlace.BASE, starter.climb.place)
        assertFalse(starter.opensTask)
    }

    @Test
    fun `the next task decides the message and button`() {
        val question = show(path)
        assertEquals("Do you like music?", question.text)
        assertEquals(label(R.string.widget_answer), question.button)
        assertEquals(label(R.string.widget_part_session, 1, 3), question.note)
        assertTrue(question.opensTask && question.showsMic)
        assertEquals(label(R.string.widget_redo), show(path.copy(nextTaskType = PathTaskType.REDO)).button)
        val words = show(path.copy(nextTaskType = PathTaskType.VOCAB))
        assertEquals(label(R.string.widget_words, 12), words.text)
        assertFalse(words.showsMic)
        val mock = show(path.copy(nextTaskType = PathTaskType.MOCK))
        assertEquals(label(R.string.widget_mock), mock.text)
        assertEquals(label(R.string.widget_take_test), mock.button)
        val scoring = show(path.copy(nextTaskType = null, isScoring = true))
        assertEquals(label(R.string.path_scoring_last), scoring.text)
        assertFalse(scoring.opensTask)
        assertEquals(label(R.string.path_session_today), show(path.copy(nextTaskType = null)).text)
        assertNull(show(path, small = true).note)
    }

    @Test
    fun `an unfinished session reminds the learner later in the day`() {
        assertEquals(label(R.string.widget_dusk_left, 3), show(path, 17).text)
        assertEquals(label(R.string.widget_night_left, 3), show(path, 20).text)
        assertEquals(label(R.string.widget_late_left, 3), show(path, 23).text)
        assertEquals(HikerPose.SIT, show(path, 20).climb.pose)
        assertEquals(HikerPose.WALK, show(path, 9).climb.pose)
    }

    @Test
    fun `finished and rest days show the next session`() {
        val finished = path.copy(date = "2026-01-09", lastDoneDate = today)
        val messages = listOf(
            8 to R.string.widget_done_dawn, 12 to R.string.widget_done_day,
            17 to R.string.widget_done_dusk, 21 to R.string.widget_done_night
        )
        messages.forEach { (hour, text) -> assertEquals(label(text, 2), show(finished, hour).text) }
        assertEquals(label(R.string.widget_small_done, 2), show(finished, small = true).text)
        assertEquals(label(R.string.widget_small_done_night), show(finished, 21, small = true).text)
        val rest = finished.copy(lastDoneDate = "2026-01-05")
        assertEquals(label(R.string.widget_rest_day), show(rest).text)
        assertEquals(label(R.string.widget_rest_dusk), show(rest, 17).text)
        assertEquals(label(R.string.widget_session_minutes, 3, 20), show(rest, 21).note)
        assertEquals(HikerPose.TENT, show(rest, 21).climb.pose)
        assertEquals(label(R.string.widget_small_rest), show(rest, small = true).text)
        assertEquals(label(R.string.widget_small_rest_dusk), show(rest, 17, small = true).text)
        assertEquals(label(R.string.widget_small_rest_night), show(rest, 21, small = true).text)
    }

    @Test
    fun `a finished week and a finished path reach the summit`() {
        val week = show(path.copy(sessionsDone = 3))
        assertEquals(label(R.string.widget_week_done), week.text)
        assertEquals(label(R.string.widget_next_mountain), week.note)
        val completed = show(path.copy(stage = PathStage.COMPLETED))
        assertEquals(label(R.string.widget_completed), completed.text)
        assertNull(completed.note)
        assertEquals(listOf(HikerPlace.SUMMIT, HikerPlace.SUMMIT), listOf(week.climb.place, completed.climb.place))
    }

    @Test
    fun `the scene fills both sizes and changes with the time of day`() {
        val states = HikerPose.entries.map { ClimbState(it, HikerPlace.TRAIL, 3, 1) } +
            ClimbState(HikerPose.WALK, HikerPlace.BASE) + ClimbState(HikerPose.CHEER, HikerPlace.SUMMIT, 3, 3)
        listOf(SceneSize(330, 200) to false, SceneSize(168, 109) to true).forEach { (size, small) ->
            val skies = SkyTime.entries.map { sky ->
                val scenes = states.map { drawMountain(size, 1f, sky, it, small) }
                scenes.forEach {
                    assertEquals(size.width, it.width)
                    assertEquals(size.height, it.height)
                }
                scenes.first().getPixel(size.width / 2, 3)
            }
            assertEquals(SkyTime.entries.size, skies.toSet().size)
        }
    }

    @Test
    fun `the home screen shows the saved session in both sizes`() {
        val tokens = mock<TokenStorage>()
        whenever(tokens.accountSessionGeneration()).thenReturn(1L)
        whenever(tokens.getAccountId()).thenReturn("me")
        whenever(tokens.getAccountIdForSession(1L)).thenReturn("me")
        val saved = LearningPathStore(QuietContext(app), tokens)
        saved.save(activePath(), 1L)
        val widget = LearningPathWidget().apply {
            store = saved
            learningPath = mock()
        }
        val manager = AppWidgetManager.getInstance(app)
        val shadow = shadowOf(manager)
        shadow.setAllowedToBindAppWidgets(true)
        manager.bindAppWidgetIdIfAllowed(7, ComponentName(app, LearningPathWidget::class.java))

        listOf(110 to true, 200 to false).forEach { (height, small) ->
            widget.onAppWidgetOptionsChanged(app, manager, 7, options(330, height))
            val view = shadow.getViewFor(7)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val expected = WidgetContentBuilder(resources, todayIso(), hour, small).build(saved.read(), true)
            assertEquals(expected.text, view.findViewById<TextView>(R.id.widget_title).text.toString())
            if (!small) {
                assertEquals(expected.button, view.findViewById<TextView>(R.id.widget_button_text).text.toString())
                assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_button_icon).visibility)
            }
        }

        whenever(tokens.accountSessionGeneration()).thenReturn(null)
        widget.onAppWidgetOptionsChanged(app, manager, 7, options(330, 200))
        assertEquals(
            label(R.string.widget_signed_out),
            shadow.getViewFor(7).findViewById<TextView>(R.id.widget_title).text.toString()
        )
    }

    private fun options(width: Int, height: Int) = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
    }
}
