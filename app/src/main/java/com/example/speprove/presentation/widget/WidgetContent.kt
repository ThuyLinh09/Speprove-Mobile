package com.example.speprove.presentation.widget

import android.content.res.Resources
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathSnapshot
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.presentation.common.utils.dayInSentence
import com.example.speprove.presentation.common.utils.dayLabel

private val lateHours = setOf(22, 23, 0, 1, 2, 3, 4)

internal data class WidgetContent(
    val text: String,
    val climb: ClimbState,
    val button: String,
    val note: String? = null,
    val opensTask: Boolean = false,
    val showsMic: Boolean = false
)

internal class WidgetContentBuilder(
    private val resources: Resources,
    private val today: String,
    private val hour: Int,
    private val isSmall: Boolean
) {
    private val sky = SkyTime.at(hour)

    fun build(path: LearningPathSnapshot?, isSignedIn: Boolean): WidgetContent = when {
        !isSignedIn -> invitation(R.string.widget_signed_out)
        path == null -> invitation(R.string.widget_no_path)
        path.stage == PathStage.SURVEY -> invitation(R.string.widget_survey)
        path.stage == PathStage.PAUSED -> invitation(R.string.widget_paused)
        path.stage == PathStage.STARTER -> starter(path)
        path.stage == PathStage.COMPLETED -> summit(R.string.widget_completed, path)
        path.date == null || path.order == null || path.isWeekDone -> summit(R.string.widget_week_done, path)
        path.date <= today -> studyDay(path, path.order)
        path.lastDoneDate == today -> finishedToday(path, path.date)
        else -> restDay(path, path.order, path.date)
    }

    private val LearningPathSnapshot.isWeekDone get() = sessionsPlanned in 1..sessionsDone

    private fun invitation(text: Int) = WidgetContent(
        text = resources.getString(text),
        climb = ClimbState(HikerPose.WALK, HikerPlace.BASE),
        button = resources.getString(R.string.widget_open)
    )

    private fun starter(path: LearningPathSnapshot) = WidgetContent(
        text = resources.getString(R.string.widget_starter, path.starterLeft),
        climb = ClimbState(HikerPose.WALK, HikerPlace.BASE),
        button = resources.getString(R.string.widget_study)
    )

    private fun summit(text: Int, path: LearningPathSnapshot) = WidgetContent(
        text = resources.getString(text),
        climb = ClimbState(HikerPose.CHEER, HikerPlace.SUMMIT, path.sessionsPlanned, path.sessionsDone),
        button = resources.getString(R.string.widget_view),
        note = resources.getString(R.string.widget_next_mountain).takeIf { path.stage != PathStage.COMPLETED }
    )

    private fun studyDay(path: LearningPathSnapshot, order: Int): WidgetContent {
        val isLate = sky == SkyTime.DUSK || sky == SkyTime.NIGHT
        val climb = path.climb(if (isLate) HikerPose.SIT else HikerPose.WALK)
        val taskType = path.nextTaskType ?: return WidgetContent(
            text = resources.getString(if (path.isScoring) R.string.path_scoring_last else R.string.path_session_today),
            climb = climb,
            button = resources.getString(if (path.isScoring) R.string.widget_view else R.string.widget_study),
            note = resources.getString(R.string.path_session_number, order)
        )
        val left = path.taskCount - path.tasksDone
        val part = resources.getString(R.string.widget_part_session, path.nextPart, order)
        val speaks = taskType == PathTaskType.ANSWER || taskType == PathTaskType.REDO
        return WidgetContent(
            text = when {
                sky == SkyTime.DUSK -> resources.getString(R.string.widget_dusk_left, left)
                hour in lateHours -> resources.getString(R.string.widget_late_left, left)
                sky == SkyTime.NIGHT -> resources.getString(R.string.widget_night_left, left)
                taskType == PathTaskType.VOCAB -> resources.getString(R.string.widget_words, path.nextWordCount)
                taskType == PathTaskType.MOCK -> resources.getString(R.string.widget_mock)
                else -> path.nextQuestion ?: resources.getString(R.string.path_session_today)
            },
            climb = climb,
            button = resources.getString(
                when (taskType) {
                    PathTaskType.ANSWER -> R.string.widget_answer
                    PathTaskType.REDO -> R.string.widget_redo
                    PathTaskType.VOCAB -> R.string.widget_review
                    PathTaskType.MOCK -> R.string.widget_take_test
                }
            ),
            note = when {
                isSmall -> null
                sky == SkyTime.DUSK -> resources.getString(R.string.widget_then_rest)
                taskType == PathTaskType.MOCK -> resources.getString(R.string.path_session_number, order)
                else -> part
            },
            opensTask = true,
            showsMic = speaks
        )
    }

    private fun finishedToday(path: LearningPathSnapshot, nextDate: String) = WidgetContent(
        text = resources.getString(
            if (isSmall) {
                if (sky == SkyTime.NIGHT) R.string.widget_small_done_night else R.string.widget_small_done
            } else when (sky) {
                SkyTime.DAWN -> R.string.widget_done_dawn
                SkyTime.DAY -> R.string.widget_done_day
                SkyTime.DUSK -> R.string.widget_done_dusk
                SkyTime.NIGHT -> R.string.widget_done_night
            },
            path.sessionsDone
        ),
        climb = path.climb(if (sky == SkyTime.NIGHT) HikerPose.TENT else HikerPose.CHEER),
        button = resources.getString(R.string.widget_view),
        note = resources.getString(R.string.widget_next_climb, nextDate.dayLabel(resources))
    )

    private fun restDay(path: LearningPathSnapshot, order: Int, nextDate: String): WidgetContent {
        val day = nextDate.dayLabel(resources)
        return WidgetContent(
            text = if (isSmall) smallRestText() else when (sky) {
                SkyTime.DUSK -> resources.getString(R.string.widget_rest_dusk)
                SkyTime.NIGHT -> resources.getString(R.string.widget_rest_night, nextDate.dayInSentence(resources))
                else -> resources.getString(R.string.widget_rest_day)
            },
            climb = path.climb(if (sky == SkyTime.NIGHT) HikerPose.TENT else HikerPose.SIT),
            button = resources.getString(R.string.widget_preview),
            note = if (isSmall) resources.getString(R.string.widget_small_next, day)
            else if (sky == SkyTime.NIGHT) resources.getString(R.string.widget_session_minutes, order, path.minutes)
            else resources.getString(R.string.widget_next_session, day, order)
        )
    }

    private fun smallRestText(): String = resources.getString(
        when (sky) {
            SkyTime.DUSK -> R.string.widget_small_rest_dusk
            SkyTime.NIGHT -> R.string.widget_small_rest_night
            else -> R.string.widget_small_rest
        }
    )

    private fun LearningPathSnapshot.climb(pose: HikerPose) =
        ClimbState(pose, HikerPlace.TRAIL, sessionsPlanned, sessionsDone)
}
