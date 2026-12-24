package com.example.speprove.data.remote.dto.learningPath

import com.example.speprove.domain.models.learningPath.CriteriaBands
import com.example.speprove.domain.models.learningPath.Criterion
import com.example.speprove.domain.models.learningPath.LevelSource
import com.example.speprove.domain.models.learningPath.LevelTestState
import com.example.speprove.domain.models.learningPath.MilestoneState
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PathNewsType
import com.example.speprove.domain.models.learningPath.PathSessionState
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.domain.models.learningPath.StopState
import com.example.speprove.domain.models.learningPath.StudyDayState
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

data class LearningPathResponse(
    val stage: PathStage?,
    val goal: Goal?,
    val level: Level?,
    val levelHint: LevelHint?,
    val starter: Starter?,
    val test: Test?,
    val session: PathSessionResponse?,
    val week: Week?,
    val step: Step?,
    val journey: Journey?,
    val tight: Tight?,
    val news: List<News>?,
    val balance: Int
) {
    data class Goal(val targetBand: Double, val examDate: String?, val studyDays: List<Int>?, val pace: Pace?)
    data class Level(val overall: Double, val source: LevelSource?)
    data class LevelHint(val suggested: Double)
    data class Starter(val parts: List<Part>?)
    data class Part(val part: Int, val done: Boolean)
    data class Test(val kind: SpeakingSessionType?, val state: LevelTestState?, val mockTestId: String?)
    data class Focus(val criterion: Criterion?)
    data class Day(val date: String, val state: StudyDayState?)
    data class Week(val sessionsDone: Int, val sessionsPlanned: Int, val focus: Focus?, val days: List<Day>?)
    data class Stop(val number: Int, val state: StopState?, val date: String?, val session: PathSessionResponse?)
    data class Step(
        val number: Int,
        val sessionsDone: Int,
        val sessionsPlanned: Int,
        val reward: Int,
        val stops: List<Stop>?
    )
    data class Journey(val milestones: List<Milestone>?)
    data class Milestone(val band: Double, val weeks: Int, val state: MilestoneState?, val reward: Int)
    data class Tight(val reachableBand: Double?)
    data class News(val key: String, val type: PathNewsType?, val points: Int, val at: String?, val passed: Passed?)
    data class Passed(val from: Double, val to: Double, val weeks: Int, val sessions: Int, val criterion: Criterion?)
}

data class PathSessionResponse(
    val order: Int,
    val date: String,
    val minutes: Int,
    val points: Int,
    val tasks: List<Task>?,
    val state: PathSessionState?
) {
    data class Task(
        val id: String,
        val type: PathTaskType?,
        val part: Int,
        val points: Int,
        val done: Boolean,
        val scoring: Boolean,
        val wordCount: Int,
        val question: Question?,
        val mockType: SpeakingSessionType?,
        val attemptId: String?,
        val mockTestId: String?,
        val result: CriteriaBands?,
        val first: First?
    )
    data class Question(val id: String, val forecastQuestionId: String?, val content: String?)
    data class First(val result: CriteriaBands?)
}

data class PaceOptionResponse(val pace: Pace?, val minutes: Int, val byDays: Map<String, Estimate>?) {
    data class Estimate(val credits: Int, val weeks: Int, val totalWeeks: Int?)
}

data class LevelTestResponse(val mockTestId: String?)

data class LearningProgressResponse(val tests: List<Test>?, val weeks: List<Week>?) {
    data class Test(val id: String, val kind: SpeakingSessionType?, val overall: Double, val at: String?)
    data class Week(
        val number: Int,
        val criteria: CriteriaBands?,
        val speechRateWpm: Double?,
        val pausesPerMinute: Double?
    )
}

data class PathHistoryWeekResponse(
    val id: String,
    val number: Int?,
    val startDate: String,
    val endDate: String,
    val focus: LearningPathResponse.Focus?,
    val sessions: List<PathSessionResponse>?
)
