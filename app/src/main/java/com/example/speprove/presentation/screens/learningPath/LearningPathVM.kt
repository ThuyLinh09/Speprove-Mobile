package com.example.speprove.presentation.screens.learningPath

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.PathNewsType
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.PathTask
import com.example.speprove.domain.models.learningPath.PathTaskType
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.domain.useCases.AccountUseCase
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.domain.useCases.QuestionUseCase
import com.example.speprove.presentation.common.PaceOptionsLoader
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.utils.todayIso
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val SCORING_REFRESH_MS = 8_000L

@HiltViewModel
class LearningPathVM @Inject constructor(
    private val learningPath: LearningPathUseCase,
    private val questions: QuestionUseCase,
    private val account: AccountUseCase,
    private val store: LearningPathStore
) : ViewModel() {
    private val _uiState = MutableStateFlow(LearningPathUiState())
    val uiState = _uiState.asStateFlow()
    private val _events = Channel<LearningPathEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val paceLoader = PaceOptionsLoader(viewModelScope, learningPath)
    val paceOptions = paceLoader.options

    private var refreshJob: Job? = null
    private var surveyOffered = false
    private var startsNextTask = false

    init {
        viewModelScope.launch {
            try {
                val name = account.getProfile().fullName.trim().split(' ').last()
                _uiState.update { it.copy(givenName = name.ifBlank { null }) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("LearningPathVM", "Could not load the name", error)
            }
        }
    }

    fun startRefreshing() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (true) {
                if (!refresh() && _uiState.value.path == null) return@launch
                if (_uiState.value.path?.isWaitingForScore != true) return@launch
                delay(SCORING_REFRESH_MS)
            }
        }
    }

    fun startNextTask() {
        startsNextTask = true
        startRefreshing()
    }

    fun stopRefreshing() {
        refreshJob?.cancel()
    }

    private suspend fun refresh(): Boolean {
        _uiState.update {
            if (it.path == null) it.copy(requestState = UiRequestState.Loading) else it
        }
        return try {
            showPath(learningPath.getLearningPath())
            openRequestedTask()
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            startsNextTask = false
            if (error !is AppException) Log.e("LearningPathVM", "Could not load the learning path", error)
            _uiState.update {
                it.copy(requestState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
            }
            false
        }
    }

    private fun openRequestedTask() {
        if (!startsNextTask) return
        startsNextTask = false
        val session = _uiState.value.path?.session?.takeIf { it.date <= todayIso() } ?: return
        session.nextTask?.let(::openTask)
    }

    private fun showPath(path: LearningPath) {
        _uiState.update {
            it.copy(path = path, requestState = UiRequestState.Success, offersWidget = store.shouldOfferWidget)
        }
        if (path.stage == PathStage.SURVEY && !surveyOffered) {
            surveyOffered = true
            _events.trySend(LearningPathEvent.OpenSurvey)
        }
        tellNews(path)
    }

    private fun tellNews(path: LearningPath) {
        if (_uiState.value.passedMilestone != null) return
        val seen = store.readSeenNews()
        val unseen = path.news.filter { it.key !in seen }.sortedByDescending { it.at }
        if (unseen.isEmpty()) return
        val milestone = unseen.firstOrNull { it.type == PathNewsType.MILESTONE_PASSED && it.passed != null }
        if (milestone != null) {
            _uiState.update { it.copy(passedMilestone = milestone) }
            return
        }
        store.saveSeenNews(path.news.map { it.key }.toSet())
        unseen.firstOrNull { it.type == PathNewsType.STEP_DONE }?.let { step ->
            _events.trySend(LearningPathEvent.ShowMessage(R.string.path_step_reward, step.points))
        }
    }

    fun closeWidgetOffer() {
        store.closeWidgetOffer()
        _uiState.update { it.copy(offersWidget = false) }
    }

    fun closeMilestone() {
        _uiState.value.path?.let { path -> store.saveSeenNews(path.news.map { it.key }.toSet()) }
        _uiState.update { it.copy(passedMilestone = null) }
    }

    fun openTask(task: PathTask) {
        if (task.type == PathTaskType.MOCK) {
            task.mockType?.let { _events.trySend(LearningPathEvent.OpenMockTest(it)) }
            return
        }
        val id = task.question?.forecastQuestionId ?: return
        runAction(R.string.path_open_failed) {
            val detail = questions.getPracticeQuestionDetail(id)
            _events.send(
                LearningPathEvent.OpenQuestion(
                    forecastId = detail.forecastId,
                    questionId = id,
                    part = task.part,
                    showWords = task.type == PathTaskType.VOCAB
                )
            )
        }
    }

    fun finishWords(task: PathTask) = runAction(R.string.path_words_failed) {
        showPath(learningPath.completeTask(task.id))
    }

    fun openLevelTest() = runAction(R.string.level_test_open_failed) {
        val kind = _uiState.value.path?.test?.kind ?: SpeakingSessionType.PLACEMENT
        _events.send(LearningPathEvent.OpenLevelTest(learningPath.startLevelTest(), kind))
    }

    private fun runAction(@StringRes failure: Int, action: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                Log.w("LearningPathVM", "Learning path action failed", error)
                _events.send(LearningPathEvent.ShowMessage(failure))
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun editGoal(suggestedBand: Double? = null) {
        val path = _uiState.value.path ?: return
        val goal = path.goal ?: return
        val examDate = goal.examDate?.takeIf { it >= todayIso() }
        changeGoal(GoalDraft(goal.copy(examDate = examDate), suggestedBand ?: path.level?.overall))
    }

    fun changeGoal(draft: GoalDraft) {
        _uiState.update { it.copy(goalDraft = draft) }
        paceLoader.load(draft.speakingBand, draft.goal.targetBand)
    }

    fun closeGoal() {
        if (!_uiState.value.isSavingGoal) _uiState.update { it.copy(goalDraft = null) }
    }

    fun saveGoal() {
        val state = _uiState.value
        val draft = state.goalDraft ?: return
        if (state.isSavingGoal) return
        _uiState.update { it.copy(isSavingGoal = true) }
        viewModelScope.launch {
            try {
                val path = learningPath.saveGoal(
                    SaveGoalParams(
                        targetBand = draft.goal.targetBand,
                        examDate = draft.goal.examDate,
                        studyDays = draft.goal.studyDays,
                        pace = draft.goal.pace,
                        speakingBand = draft.speakingBand.takeIf { it != state.path?.level?.overall }
                    )
                )
                ensureActive()
                _uiState.update { it.copy(goalDraft = null) }
                showPath(path)
                _events.send(LearningPathEvent.ShowMessage(R.string.goal_saved))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                Log.w("LearningPathVM", "Could not save the goal", error)
                _events.send(LearningPathEvent.ShowMessage(R.string.goal_save_failed))
            } finally {
                _uiState.update { it.copy(isSavingGoal = false) }
            }
        }
    }
}
