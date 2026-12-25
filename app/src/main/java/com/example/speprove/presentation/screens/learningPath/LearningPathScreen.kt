package com.example.speprove.presentation.screens.learningPath

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.LevelTest
import com.example.speprove.domain.models.learningPath.LevelTestState
import com.example.speprove.domain.models.learningPath.MilestoneState
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PathMilestone
import com.example.speprove.domain.models.learningPath.PathQuestion
import com.example.speprove.domain.models.learningPath.PathSession
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathStep
import com.example.speprove.domain.models.learningPath.PathStop
import com.example.speprove.domain.models.learningPath.PathTask
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.domain.models.learningPath.PathWeek
import com.example.speprove.domain.models.learningPath.StarterPart
import com.example.speprove.domain.models.learningPath.StopState
import com.example.speprove.domain.models.learningPath.StudyDay
import com.example.speprove.domain.models.learningPath.StudyDayState
import com.example.speprove.domain.models.learningPath.StudyGoal
import com.example.speprove.domain.models.learningPath.TightSchedule
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.common.components.RoundIconButton
import com.example.speprove.presentation.common.components.TabTitle
import com.example.speprove.presentation.common.components.valley
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.common.utils.dayInSentence
import com.example.speprove.presentation.common.utils.dayLabel
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.common.utils.todayIso
import com.example.speprove.presentation.screens.learningPath.components.CreditAmount
import com.example.speprove.presentation.screens.learningPath.components.GoalSheet
import com.example.speprove.presentation.screens.learningPath.components.MilestonePassedDialog
import com.example.speprove.presentation.screens.learningPath.components.NextTaskActions
import com.example.speprove.presentation.screens.learningPath.components.PathButton
import com.example.speprove.presentation.screens.learningPath.components.PathCard
import com.example.speprove.presentation.screens.learningPath.components.PathNoticeCard
import com.example.speprove.presentation.screens.learningPath.components.PathNoticeLine
import com.example.speprove.presentation.screens.learningPath.components.PathNoticeSheet
import com.example.speprove.presentation.screens.learningPath.components.PathOutlinedButton
import com.example.speprove.presentation.screens.learningPath.components.PathRoad
import com.example.speprove.presentation.screens.learningPath.components.PathSheet
import com.example.speprove.presentation.screens.learningPath.components.RoadEnd
import com.example.speprove.presentation.screens.learningPath.components.RoadMark
import com.example.speprove.presentation.screens.learningPath.components.SessionPanel
import com.example.speprove.presentation.screens.learningPath.components.WeekDots
import com.example.speprove.presentation.screens.learningPath.components.actionLabel
import com.example.speprove.presentation.screens.learningPath.components.inSentenceRes
import com.example.speprove.presentation.screens.learningPath.components.open
import com.example.speprove.presentation.screens.learningPath.components.pathNotices
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors
import com.example.speprove.presentation.widget.canOfferLearningPathWidget
import com.example.speprove.presentation.widget.requestLearningPathWidget

internal class LearningPathActions(
    val onSurvey: () -> Unit = {},
    val onForecast: () -> Unit = {},
    val onProgress: () -> Unit = {},
    val onOpenTask: (PathTask) -> Unit = {},
    val onFinishWords: (PathTask) -> Unit = {},
    val onOpenTest: () -> Unit = {},
    val onOpenTestResult: (String) -> Unit = {},
    val onAdjust: (Double?) -> Unit = {},
    val onRetry: () -> Unit = {}
)

@Composable
fun LearningPathScreen(
    onEvent: (LearningPathEvent) -> Unit,
    onForecast: () -> Unit,
    onProgress: () -> Unit,
    onOpenTestResult: (String) -> Unit,
    onNextTaskStarted: (() -> Unit)? = null,
    viewModel: LearningPathVM = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val paceOptions by viewModel.paceOptions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    LifecycleResumeEffect(viewModel) {
        viewModel.startRefreshing()
        onPauseOrDispose { viewModel.stopRefreshing() }
    }
    LaunchedEffect(viewModel, onNextTaskStarted != null) {
        if (onNextTaskStarted == null) return@LaunchedEffect
        viewModel.startNextTask()
        onNextTaskStarted()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                if (event is LearningPathEvent.ShowMessage) {
                    val text = event.number?.let { resources.getString(event.message, it) }
                        ?: resources.getString(event.message)
                    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                } else {
                    currentOnEvent(event)
                }
            }
        }
    }
    LearningPathBody(
        state,
        LearningPathActions(
            onSurvey = { onEvent(LearningPathEvent.OpenSurvey) },
            onForecast = onForecast,
            onProgress = onProgress,
            onOpenTask = viewModel::openTask,
            onFinishWords = { viewModel.finishWords(it) },
            onOpenTest = { viewModel.openLevelTest() },
            onOpenTestResult = onOpenTestResult,
            onAdjust = viewModel::editGoal,
            onRetry = viewModel::startRefreshing
        )
    )
    state.goalDraft?.let { draft ->
        GoalSheet(
            draft, paceOptions, state.isSavingGoal, viewModel::changeGoal, viewModel::saveGoal, viewModel::closeGoal,
            onCheckBand = if (state.path?.canCheckBand != true) null else ({
                viewModel.closeGoal()
                viewModel.openLevelTest()
            })
        )
    }
    if (state.offersWidget && state.passedMilestone == null) WidgetOffer(viewModel::closeWidgetOffer)
    state.passedMilestone?.let { news ->
        MilestonePassedDialog(
            news = news,
            name = state.givenName,
            nextBand = state.path?.currentMilestone?.band,
            onClose = viewModel::closeMilestone,
            onNewGoal = {
                viewModel.closeMilestone()
                viewModel.editGoal()
            },
            onProgress = {
                viewModel.closeMilestone()
                onProgress()
            }
        )
    }
}

@Composable
private fun WidgetOffer(onClose: () -> Unit) {
    val context = LocalContext.current
    val canAdd = remember { canOfferLearningPathWidget(context) }
    if (!canAdd) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    WidgetOfferDialog(
        onAdd = {
            requestLearningPathWidget(context)
            onClose()
        },
        onClose = onClose
    )
}

@Composable
private fun WidgetOfferDialog(onAdd: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.widget_offer_title)) },
        text = { Text(stringResource(R.string.widget_offer_message)) },
        confirmButton = {
            Button(onClick = onAdd) { Text(stringResource(R.string.widget_offer_add)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.widget_offer_later)) } }
    )
}

@Preview(name = "Widget offer", widthDp = 393, heightDp = 852)
@Composable
private fun WidgetOfferPreview() {
    SpeproveTheme { WidgetOfferDialog(onAdd = {}, onClose = {}) }
}

@Composable
internal fun GuestLearningPath(onLogin: () -> Unit) {
    Invitation(
        name = null,
        stringResource(R.string.path_guest_title),
        stringResource(R.string.path_guest_message),
        stringResource(R.string.guest_login),
        onLogin
    )
}

@Composable
private fun Invitation(name: String?, title: String, message: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().valley()) {
        PathHeader(name, stringResource(R.string.path_greeting_welcome))
        Box(
            Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, bottom = MainTabBottomPadding),
            contentAlignment = Alignment.Center
        ) {
            PathCard {
                Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(message, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                PathButton(action, onClick = onAction)
            }
        }
    }
}

@Composable
internal fun LearningPathBody(state: LearningPathUiState, actions: LearningPathActions) {
    val path = state.path
    when {
        path == null -> Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            val failure = state.requestState as? UiRequestState.Error
            if (failure == null) CircularProgressIndicator()
            else ListStateMessage(
                stringResource(R.string.path_load_failed) + "\n" +
                    stringResource(ErrorMessageProvider.get(failure.exception)),
                stringResource(R.string.retry),
                actions.onRetry,
                isError = true
            )
        }
        path.goal == null -> Invitation(
            state.givenName,
            stringResource(R.string.path_survey_title),
            stringResource(R.string.path_survey_message),
            stringResource(R.string.path_survey_start),
            actions.onSurvey
        )
        path.starterParts != null -> StarterPath(path, path.starterParts, state.givenName, state.isBusy, actions)
        else -> ActivePath(path, state.givenName, state.isBusy, actions)
    }
}

@Composable
private fun PathHeader(name: String?, message: String, trailing: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        TabTitle(
            if (name == null) stringResource(R.string.path_greeting_no_name) else stringResource(R.string.path_greeting, name),
            message,
            trailing
        )
    }
}

@Composable
private fun PathPage(
    header: @Composable ColumnScope.() -> Unit,
    panel: @Composable ColumnScope.() -> Unit,
    road: @Composable () -> Unit
) {
    val palette = MaterialTheme.extendedColors.path
    Column(Modifier.fillMaxSize().background(palette.hillNear)) {
        Column(Modifier.background(palette.mint), content = header)
        Box(Modifier.weight(1f).fillMaxWidth().background(palette.mint)) { road() }
        Column(content = panel)
    }
}

@Composable
private fun ActivePath(path: LearningPath, name: String?, isBusy: Boolean, actions: LearningPathActions) {
    val resources = LocalResources.current
    var showJourney by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    val stops = path.step?.stops.orEmpty()
    val nextStop = stops.firstOrNull { it.state == StopState.NEXT }
    val selected = stops.firstOrNull { it.number == picked } ?: nextStop
    val isJourney = path.milestones.isNotEmpty() && (showJourney || stops.isEmpty())
    val notices = pathNotices(path, isBusy, actions.onAdjust, actions.onOpenTest, actions.onOpenTestResult)
    val mainNotice = notices.firstOrNull().takeIf { selected == null && path.session == null }
    val otherNotices = notices.filter { it !== mainNotice }
    var showNotices by rememberSaveable { mutableStateOf(false) }
    if (showNotices && otherNotices.isNotEmpty()) PathNoticeSheet(otherNotices) { showNotices = false }

    PathPage(
        header = {
            PathHeader(name, stringResource(R.string.path_greeting_continue)) {
                RoundIconButton(
                    Icons.AutoMirrored.Rounded.ShowChart, stringResource(R.string.path_progress_open), actions.onProgress
                )
                RoundIconButton(Icons.Rounded.Tune, stringResource(R.string.path_adjust), { actions.onAdjust(null) })
            }
            path.week?.let { WeekDots(it, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) }
            otherNotices.firstOrNull()?.let { notice ->
                PathNoticeLine(
                    if (otherNotices.size == 1) notice.title
                    else stringResource(R.string.path_notice_more, notice.title, otherNotices.size - 1)
                ) { showNotices = true }
            }
            if (path.milestones.isNotEmpty()) {
                PillTabs(
                    listOf(stringResource(R.string.path_view_step), stringResource(R.string.path_view_journey)),
                    selected = if (isJourney) 1 else 0,
                    onSelect = { showJourney = it == 1 },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        },
        panel = {
            val panel = Modifier.padding(start = 12.dp, end = 12.dp, bottom = MainTabBottomPadding - 12.dp)
            val isOther = selected != nextStop
            val session = if (isOther) selected?.session else path.session
            val focus = path.week?.focus
            when {
                session != null && isOther -> SessionPanel(
                    stringResource(R.string.path_session_on, session.order, session.date.dayInSentence(resources)),
                    session, focus = null, modifier = panel
                ) {
                    PathOutlinedButton(stringResource(R.string.path_session_next)) { picked = null }
                }
                session != null -> SessionPanel(
                    if (session.date <= todayIso()) stringResource(R.string.path_session_today)
                    else stringResource(R.string.path_session_on, session.order, session.date.dayInSentence(resources)),
                    session, focus, panel,
                    reason = focus?.let { stringResource(R.string.path_focus_reason, stringResource(it.inSentenceRes())) }
                        ?: stringResource(R.string.path_no_focus_reason)
                ) {
                    NextTaskActions(session, isBusy, actions.onOpenTask, actions.onFinishWords)
                }
                selected != null -> PathCard(panel) {
                    Text(
                        selected.date?.let {
                            stringResource(R.string.path_session_on, selected.number, it.dayInSentence(resources))
                        } ?: stringResource(R.string.path_session_number, selected.number),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        stringResource(
                            if (selected.state == StopState.DONE) R.string.path_session_done else R.string.path_session_later
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (isOther) PathOutlinedButton(stringResource(R.string.path_session_next)) { picked = null }
                }
                mainNotice != null -> PathNoticeCard(mainNotice, panel)
                else -> Box(Modifier.padding(bottom = MainTabBottomPadding - 24.dp))
            }
        }
    ) {
        if (isJourney) {
            PathRoad(journeyMarks(path), isJourney = true)
        } else if (stops.isNotEmpty()) {
            PathRoad(
                marks = stops.map { stop ->
                    RoadMark(
                        state = stop.state,
                        label = stop.number.toString(),
                        title = stringResource(R.string.path_session_number, stop.number),
                        caption = if (stop.state == StopState.DONE) stringResource(R.string.path_done)
                            else stop.date?.dayLabel(resources),
                        isSelected = stop.number == selected?.number,
                        onSelect = { picked = stop.number }
                    )
                },
                end = RoadEnd(
                    Icons.Rounded.CardGiftcard,
                    stringResource(R.string.path_reward),
                    path.step?.reward ?: 0
                )
            )
        }
    }
}

@Composable
private fun journeyMarks(path: LearningPath): List<RoadMark> {
    val start = RoadMark(
        state = StopState.DONE,
        label = (path.milestones.first().band - BAND_STEP).toBand(),
        title = stringResource(R.string.path_start),
        usesIcon = false
    )
    return listOf(start) + path.milestones.map { milestone ->
        val isGoal = milestone.band == path.goal?.targetBand
        val isPassed = milestone.state == MilestoneState.PASSED
        RoadMark(
            state = when (milestone.state) {
                MilestoneState.PASSED -> StopState.DONE
                MilestoneState.CURRENT -> StopState.NEXT
                MilestoneState.LATER -> StopState.LATER
            },
            label = milestone.band.toBand(),
            title = if (isGoal) stringResource(R.string.path_goal)
                else stringResource(R.string.path_milestone, milestone.band.toBand()),
            caption = if (isPassed) stringResource(R.string.path_passed)
                else stringResource(R.string.path_weeks, milestone.weeks),
            reward = if (isPassed) 0 else milestone.reward,
            usesIcon = false,
            isGoal = isGoal
        )
    }
}

@Composable
private fun partName(part: Int): String =
    if (part == 2) stringResource(R.string.path_cue_card) else "Part $part"

@Composable
private fun StarterPath(
    path: LearningPath,
    starterParts: List<StarterPart>,
    name: String?,
    isBusy: Boolean,
    actions: LearningPathActions
) {
    val parts = starterParts.sortedByDescending { it.done }
    val doneCount = parts.count { it.done }
    val task = path.session?.nextTask
    var showFaster by rememberSaveable { mutableStateOf(false) }
    if (showFaster) FasterStartSheet(path.test, isBusy, actions) { showFaster = false }
    PathPage(
        header = {
            PathHeader(
                name,
                if (doneCount < parts.size) stringResource(R.string.path_starter_message, parts.size - doneCount)
                else stringResource(R.string.path_starter_no_question)
            ) {
                RoundIconButton(Icons.Rounded.Tune, stringResource(R.string.path_adjust), { actions.onAdjust(null) })
            }
            PathNoticeLine(stringResource(R.string.path_starter_faster)) { showFaster = true }
        },
        panel = {
            PathCard(Modifier.padding(start = 12.dp, end = 12.dp, bottom = MainTabBottomPadding - 12.dp)) {
                if (task != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.path_starter_next_question, partName(task.part)),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        CreditAmount(task.points)
                    }
                    Text(
                        task.question?.content.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    PathButton(stringResource(R.string.path_starter_answer, doneCount + 1), !isBusy) {
                        actions.onOpenTask(task)
                    }
                } else {
                    Text(
                        stringResource(
                            if (path.isWaitingForScore) R.string.path_scoring_last else R.string.path_starter_no_question
                        ),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        stringResource(R.string.path_starter_free_choice, parts.size),
                        style = MaterialTheme.typography.bodySmall
                    )
                    PathButton(stringResource(R.string.path_starter_forecast), onClick = actions.onForecast)
                }
            }
        }
    ) {
        PathRoad(
            marks = parts.mapIndexed { index, part ->
                RoadMark(
                    state = when {
                        part.done -> StopState.DONE
                        index == doneCount -> StopState.NEXT
                        else -> StopState.LATER
                    },
                    label = (index + 1).toString(),
                    title = stringResource(R.string.path_starter_question, index + 1),
                    caption = when {
                        part.done -> stringResource(R.string.path_starter_answered)
                        index == doneCount -> stringResource(R.string.path_starter_next)
                        else -> partName(part.part)
                    }
                )
            },
            end = RoadEnd(Icons.Rounded.Flag, stringResource(R.string.path_starter_end))
        )
    }
}

@Composable
private fun FasterStartSheet(test: LevelTest?, isBusy: Boolean, actions: LearningPathActions, onDismiss: () -> Unit) {
    PathSheet(onDismiss) {
        Text(stringResource(R.string.path_starter_faster), style = MaterialTheme.typography.titleMedium)
        if (test != null) {
            when (test.state) {
                LevelTestState.SCORING -> R.string.path_starter_test_scoring
                LevelTestState.FAILED -> R.string.path_starter_test_failed
                LevelTestState.SILENT -> R.string.path_starter_test_silent
                else -> null
            }?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            PathButton(test.actionLabel(stringResource(R.string.path_starter_test)), !isBusy) {
                onDismiss()
                test.open(actions.onOpenTest, actions.onOpenTestResult)
            }
        }
        PathOutlinedButton(stringResource(R.string.path_starter_enter_band)) {
            onDismiss()
            actions.onAdjust(null)
        }
    }
}

@Preview(name = "Learning path · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Learning path · Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StarterPathPreview() {
    SpeproveTheme {
        LearningPathBody(
            LearningPathUiState(
                path = LearningPath(
                    stage = PathStage.STARTER,
                    goal = previewGoal,
                    starterParts = listOf(1, 1, 2, 3, 3).mapIndexed { index, part -> StarterPart(part, index < 2) }
                )
            ),
            LearningPathActions()
        )
    }
}

@Preview(name = "Active path · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Active path · Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Active path · Small", widthDp = 360, heightDp = 640)
@Composable
private fun ActivePathPreview() {
    val stops = List(7) { index ->
        PathStop(
            number = index + 1,
            state = when {
                index < 2 -> StopState.DONE
                index == 2 -> StopState.NEXT
                else -> StopState.LATER
            },
            date = "2027-01-${(4 + index * 2).toString().padStart(2, '0')}",
            session = null
        )
    }
    SpeproveTheme {
        LearningPathBody(
            LearningPathUiState(
                path = LearningPath(
                    stage = PathStage.ACTIVE,
                    goal = previewGoal,
                    session = PathSession(order = 3, date = "2027-01-08", minutes = 15, points = 10, tasks = listOf(previewTask)),
                    week = PathWeek(
                        sessionsDone = 2,
                        sessionsPlanned = 3,
                        focus = null,
                        days = listOf(
                            StudyDay("2027-01-04", StudyDayState.DONE),
                            StudyDay("2027-01-06", StudyDayState.DONE),
                            StudyDay("2027-01-08", StudyDayState.NEXT)
                        )
                    ),
                    step = PathStep(number = 1, sessionsDone = 2, sessionsPlanned = 7, reward = 20, stops = stops),
                    milestones = listOf(PathMilestone(6.5, weeks = 6, state = MilestoneState.CURRENT, reward = 20)),
                    tight = TightSchedule(reachableBand = null)
                )
            ),
            LearningPathActions()
        )
    }
}

private val previewTask = PathTask(
    id = "task",
    type = PathTaskType.ANSWER,
    part = 1,
    points = 10,
    done = false,
    scoring = false,
    wordCount = 0,
    question = PathQuestion("question", "forecastQuestion", "Are there many tall buildings where you live?"),
    mockType = null,
    attemptId = null,
    mockTestId = null,
    result = null,
    firstResult = null
)

private val previewGoal = StudyGoal(
    targetBand = 6.5,
    examDate = null,
    studyDays = listOf(1, 3, 5),
    pace = Pace.NORMAL
)
