package com.example.speprove.data.mapper.learningPath

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.learningPath.LearningPathResponse
import com.example.speprove.data.remote.dto.learningPath.LearningProgressResponse
import com.example.speprove.data.remote.dto.learningPath.PaceOptionResponse
import com.example.speprove.data.remote.dto.learningPath.PathHistoryWeekResponse
import com.example.speprove.data.remote.dto.learningPath.PathSessionResponse
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.LevelTest
import com.example.speprove.domain.models.learningPath.PaceEstimate
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PassedMilestone
import com.example.speprove.domain.models.learningPath.PathHistoryWeek
import com.example.speprove.domain.models.learningPath.PathLevel
import com.example.speprove.domain.models.learningPath.PathMilestone
import com.example.speprove.domain.models.learningPath.MilestoneState
import com.example.speprove.domain.models.learningPath.PathNews
import com.example.speprove.domain.models.learningPath.PathQuestion
import com.example.speprove.domain.models.learningPath.PathSession
import com.example.speprove.domain.models.learningPath.PathStep
import com.example.speprove.domain.models.learningPath.PathStop
import com.example.speprove.domain.models.learningPath.PathTask
import com.example.speprove.domain.models.learningPath.PathWeek
import com.example.speprove.domain.models.learningPath.ProgressTest
import com.example.speprove.domain.models.learningPath.ProgressWeek
import com.example.speprove.domain.models.learningPath.StarterPart
import com.example.speprove.domain.models.learningPath.StopState
import com.example.speprove.domain.models.learningPath.StudyDay
import com.example.speprove.domain.models.learningPath.StudyDayState
import com.example.speprove.domain.models.learningPath.StudyGoal
import com.example.speprove.domain.models.learningPath.TightSchedule

object LearningPathMapper : BaseMapper<LearningPathResponse, LearningPath> {
    override fun toDomain(response: LearningPathResponse) = LearningPath(
        stage = response.stage ?: throw AppException.InvalidServerResponse,
        goal = response.goal?.let {
            StudyGoal(it.targetBand, it.examDate, it.studyDays.orEmpty(), it.pace ?: Pace.NORMAL)
        },
        level = response.level?.let { PathLevel(it.overall, it.source) },
        suggestedBand = response.levelHint?.suggested,
        starterParts = response.starter?.parts?.map { StarterPart(it.part, it.done) },
        test = response.test?.let { test ->
            if (test.kind == null || test.state == null) null else LevelTest(test.kind, test.state, test.mockTestId)
        },
        session = response.session?.let(::toSession),
        week = response.week?.let { week ->
            PathWeek(
                week.sessionsDone,
                week.sessionsPlanned,
                week.focus?.criterion,
                week.days.orEmpty().map { StudyDay(it.date, it.state ?: StudyDayState.WAITING) }
            )
        },
        step = response.step?.let { step ->
            PathStep(
                step.number,
                step.sessionsDone,
                step.sessionsPlanned,
                step.reward,
                step.stops.orEmpty().map {
                    PathStop(it.number, it.state ?: StopState.LATER, it.date, it.session?.let(::toSession))
                }
            )
        },
        milestones = response.journey?.milestones.orEmpty().map {
            PathMilestone(it.band, it.weeks, it.state ?: MilestoneState.LATER, it.reward)
        },
        tight = response.tight?.let { TightSchedule(it.reachableBand) },
        news = response.news.orEmpty().mapNotNull { news ->
            val type = news.type ?: return@mapNotNull null
            PathNews(news.key, type, news.points, news.at.orEmpty(), news.passed?.let {
                PassedMilestone(it.from, it.to, it.weeks, it.sessions, it.criterion)
            })
        },
        balance = response.balance
    )

    fun toSession(response: PathSessionResponse) = PathSession(
        order = response.order,
        date = response.date,
        minutes = response.minutes,
        points = response.points,
        state = response.state,
        tasks = response.tasks.orEmpty().mapNotNull { task ->
            PathTask(
                id = task.id,
                type = task.type ?: return@mapNotNull null,
                part = task.part,
                points = task.points,
                done = task.done,
                scoring = task.scoring,
                wordCount = task.wordCount,
                question = task.question?.let { PathQuestion(it.id, it.forecastQuestionId, it.content.orEmpty()) },
                mockType = task.mockType,
                attemptId = task.attemptId,
                mockTestId = task.mockTestId,
                result = task.result,
                firstResult = task.first?.result
            )
        }
    )
}

object PaceOptionMapper : BaseMapper<PaceOptionResponse, PaceOption> {
    override fun toDomain(response: PaceOptionResponse) = PaceOption(
        pace = response.pace ?: throw AppException.InvalidServerResponse,
        minutes = response.minutes,
        byDays = response.byDays.orEmpty().mapNotNull { (days, estimate) ->
            days.toIntOrNull()?.let { it to PaceEstimate(estimate.credits, estimate.weeks, estimate.totalWeeks) }
        }.toMap()
    )
}

object LearningProgressMapper : BaseMapper<LearningProgressResponse, LearningProgress> {
    override fun toDomain(response: LearningProgressResponse) = LearningProgress(
        tests = response.tests.orEmpty().mapNotNull { test ->
            test.kind?.let { ProgressTest(test.id, it, test.overall, test.at.orEmpty()) }
        },
        weeks = response.weeks.orEmpty().map {
            ProgressWeek(it.number, it.criteria, it.speechRateWpm, it.pausesPerMinute)
        }
    )
}

object PathHistoryMapper : BaseMapper<PathHistoryWeekResponse, PathHistoryWeek> {
    override fun toDomain(response: PathHistoryWeekResponse) = PathHistoryWeek(
        id = response.id,
        number = response.number,
        startDate = response.startDate,
        endDate = response.endDate,
        focus = response.focus?.criterion,
        sessions = response.sessions.orEmpty().map(LearningPathMapper::toSession)
    )
}
