package com.example.speprove.domain.models.learningPath

import com.example.speprove.domain.models.speakingSession.SpeakingSessionType

enum class PathStage { SURVEY, STARTER, ACTIVE, PAUSED, COMPLETED }
enum class Pace { LIGHT, NORMAL, FAST }
enum class LevelSource { ENTERED, PLACEMENT, SAMPLE, MILESTONE }
enum class PathTaskType { ANSWER, REDO, VOCAB, MOCK }
enum class StopState { DONE, NEXT, LATER }
enum class StudyDayState { DONE, NEXT, WAITING }
enum class MilestoneState { PASSED, CURRENT, LATER }
enum class LevelTestState { AVAILABLE, IN_PROGRESS, SCORING, FAILED, SILENT }
enum class PathNewsType { STEP_DONE, MILESTONE_PASSED }
enum class PathSessionState { DONE, STARTED, MISSED, OPEN }

enum class Criterion(val value: String) {
    FLUENCY("fluency"),
    LEXICAL("lexical"),
    GRAMMAR("grammar"),
    PRONUNCIATION("pronunciation")
}

data class CriteriaBands(
    val fluency: Double?,
    val lexical: Double?,
    val grammar: Double?,
    val pronunciation: Double?,
    val overall: Double? = null
) {
    operator fun get(criterion: Criterion): Double? = when (criterion) {
        Criterion.FLUENCY -> fluency
        Criterion.LEXICAL -> lexical
        Criterion.GRAMMAR -> grammar
        Criterion.PRONUNCIATION -> pronunciation
    }
}

data class PathQuestion(val id: String, val forecastQuestionId: String?, val content: String)

data class PathTask(
    val id: String,
    val type: PathTaskType,
    val part: Int,
    val points: Int,
    val done: Boolean,
    val scoring: Boolean,
    val wordCount: Int,
    val question: PathQuestion?,
    val mockType: SpeakingSessionType?,
    val attemptId: String?,
    val mockTestId: String?,
    val result: CriteriaBands?,
    val firstResult: CriteriaBands?
) {
    /** False when the question has left the forecast. */
    val canOpen: Boolean
        get() = if (type == PathTaskType.MOCK) mockType != null else question?.forecastQuestionId != null
}

data class PathSession(
    val order: Int,
    val date: String,
    val minutes: Int,
    val points: Int,
    val tasks: List<PathTask>,
    val state: PathSessionState? = null
) {
    val hasStarted: Boolean get() = tasks.any { it.done || it.scoring }

    /** The first task that can be started. A repeat waits for the score of the first answer. */
    val nextTask: PathTask?
        get() = tasks.firstOrNull { task ->
            !task.done && !task.scoring && task.canOpen &&
                !(task.type == PathTaskType.REDO && tasks.any {
                    it.type == PathTaskType.ANSWER && !it.done && it.question?.id == task.question?.id
                })
        }
}

data class StudyGoal(
    val targetBand: Double,
    val examDate: String?,
    val studyDays: List<Int>,
    val pace: Pace
)

data class PathLevel(val overall: Double, val source: LevelSource?)
data class StarterPart(val part: Int, val done: Boolean)

data class LevelTest(val kind: SpeakingSessionType, val state: LevelTestState, val mockTestId: String?)

data class StudyDay(val date: String, val state: StudyDayState)

data class PathWeek(
    val sessionsDone: Int,
    val sessionsPlanned: Int,
    val focus: Criterion?,
    val days: List<StudyDay>
)

data class PathStop(val number: Int, val state: StopState, val date: String?, val session: PathSession?)

data class PathStep(
    val number: Int,
    val sessionsDone: Int,
    val sessionsPlanned: Int,
    val reward: Int,
    val stops: List<PathStop>
)

data class PathMilestone(val band: Double, val weeks: Int, val state: MilestoneState, val reward: Int)

/** The band is null when no milestone can be reached before the exam. */
data class TightSchedule(val reachableBand: Double?)

data class PassedMilestone(
    val from: Double,
    val to: Double,
    val weeks: Int,
    val sessions: Int,
    val criterion: Criterion?
)

data class PathNews(
    val key: String,
    val type: PathNewsType,
    val points: Int,
    val at: String,
    val passed: PassedMilestone?
)

data class LearningPath(
    val stage: PathStage,
    val goal: StudyGoal? = null,
    val level: PathLevel? = null,
    val suggestedBand: Double? = null,
    val starterParts: List<StarterPart>? = null,
    val test: LevelTest? = null,
    val session: PathSession? = null,
    val week: PathWeek? = null,
    val step: PathStep? = null,
    val milestones: List<PathMilestone> = emptyList(),
    val tight: TightSchedule? = null,
    val news: List<PathNews> = emptyList(),
    val balance: Int = 0
) {
    val currentMilestone: PathMilestone? get() = milestones.firstOrNull { it.state == MilestoneState.CURRENT }

    val isWaitingForScore: Boolean
        get() = test?.state == LevelTestState.SCORING || session?.tasks?.any { it.scoring } == true
}

data class PaceEstimate(val credits: Int, val weeks: Int, val totalWeeks: Int?)

data class PaceOption(val pace: Pace, val minutes: Int, val byDays: Map<Int, PaceEstimate>)

data class ProgressTest(val id: String, val kind: SpeakingSessionType, val overall: Double, val at: String)

data class ProgressWeek(
    val number: Int,
    val criteria: CriteriaBands?,
    val speechRateWpm: Double?,
    val pausesPerMinute: Double?
)

data class LearningProgress(val tests: List<ProgressTest>, val weeks: List<ProgressWeek>)

/** The number is null for a starter week. */
data class PathHistoryWeek(
    val id: String,
    val number: Int?,
    val startDate: String,
    val endDate: String,
    val focus: Criterion?,
    val sessions: List<PathSession>
)

const val BAND_STEP = 0.5
const val MIN_STUDY_DAYS = 3
val SPEAKING_BANDS = 1.0..9.0
val TARGET_BANDS = 4.0..9.0
const val DEFAULT_SPEAKING_BAND = 5.0
private const val DEFAULT_TARGET_BAND = 6.5

/** One band above the current one, or the usual target when it is unknown. */
fun suggestTargetBand(speakingBand: Double?): Double =
    speakingBand?.plus(1)?.coerceIn(TARGET_BANDS) ?: DEFAULT_TARGET_BAND
