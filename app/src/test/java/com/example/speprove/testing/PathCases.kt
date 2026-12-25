package com.example.speprove.testing

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import com.example.speprove.domain.models.learningPath.*
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.utils.todayIso

fun bands(overall: Double, fluency: Double = overall) =
    CriteriaBands(fluency, overall, overall, overall, overall)

fun studyGoal(target: Double = 6.0, days: List<Int> = listOf(1, 3, 5), examDate: String? = null) =
    StudyGoal(target, examDate, days, Pace.NORMAL)

fun pathTask(
    id: String,
    type: PathTaskType = PathTaskType.ANSWER,
    part: Int = 1,
    done: Boolean = false,
    scoring: Boolean = false,
    questionId: String = "q1",
    points: Int = 10,
    result: CriteriaBands? = null,
    firstResult: CriteriaBands? = null,
    mockTestId: String? = null
) = PathTask(
    id, type, part, points, done, scoring, if (type == PathTaskType.VOCAB) 12 else 0,
    if (type == PathTaskType.MOCK) null else PathQuestion(questionId, "source-$questionId", "Do you like $questionId?"),
    if (type == PathTaskType.MOCK) SpeakingSessionType.MOCK_PART_1 else null,
    null, mockTestId, result, firstResult
)

fun pathSession(
    vararg tasks: PathTask,
    order: Int = 3,
    date: String = todayIso(),
    state: PathSessionState? = null
) = PathSession(order, date, 30, 20, tasks.toList(), state)

fun milestones(vararg bands: Double) = bands.mapIndexed { index, band ->
    PathMilestone(band, 6 + index, if (index == 0) MilestoneState.CURRENT else MilestoneState.LATER, 50)
}

fun activePath(
    session: PathSession? = pathSession(pathTask("answer")),
    goal: StudyGoal = studyGoal(),
    milestones: List<PathMilestone> = milestones(5.5, 6.0)
) = LearningPath(
    stage = PathStage.ACTIVE,
    goal = goal,
    level = PathLevel(5.0, LevelSource.PLACEMENT),
    session = session,
    week = PathWeek(
        2, 3, Criterion.FLUENCY,
        listOf(
            StudyDay("2026-01-05", StudyDayState.DONE),
            StudyDay("2026-01-07", StudyDayState.DONE),
            StudyDay("2026-01-09", StudyDayState.NEXT)
        )
    ),
    step = PathStep(
        1, 2, 4, 20,
        listOf(
            PathStop(1, StopState.DONE, "2026-01-05", pathSession(pathTask("old", done = true), order = 1, date = "2026-01-05")),
            PathStop(2, StopState.DONE, "2026-01-07", null),
            PathStop(3, StopState.NEXT, todayIso(), session),
            PathStop(4, StopState.LATER, null, null)
        )
    ),
    milestones = milestones,
    balance = 20
)

fun starterPath(answered: Int, scoring: Boolean = false, test: LevelTest? = null) = LearningPath(
    stage = PathStage.STARTER,
    goal = studyGoal(),
    starterParts = listOf(1, 1, 2, 3, 3).mapIndexed { index, part -> StarterPart(part, index < answered) },
    session = pathSession(
        pathTask("starter-$answered", scoring = scoring),
        pathTask("next", part = 2, questionId = "q2"),
        order = 1
    ),
    test = test,
    balance = 20
)

fun paceOptions() = Pace.entries.mapIndexed { index, pace ->
    PaceOption(
        pace, 15 * (index + 1),
        mapOf(3 to PaceEstimate(60, 12, 24), 4 to PaceEstimate(80, 9, 18))
    )
}

class QuietContext(base: Context) : ContextWrapper(base) {
    override fun sendBroadcast(intent: Intent) = Unit
}
