package com.example.speprove.presentation.screens.onboarding

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PathStage
import com.example.speprove.domain.models.learningPath.suggestTargetBand
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.presentation.common.PaceOptionsLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SurveyStep { BAND, TARGET, EXAM, DAYS, PACE, TEST_OFFER }

data class OnboardingUiState(
    val step: SurveyStep = SurveyStep.BAND,
    /** Null when the learner does not know it */
    val speakingBand: Double? = null,
    /** Null until another one than the suggested target is chosen */
    val chosenTarget: Double? = null,
    val hasExamDate: Boolean = false,
    val examDate: String? = null,
    val studyDays: List<Int> = listOf(1, 3, 5),
    val pace: Pace = Pace.NORMAL,
    val isBusy: Boolean = false
) {
    val targetBand: Double get() = chosenTarget ?: suggestTargetBand(speakingBand)
    val canContinue: Boolean
        get() = !isBusy && !(step == SurveyStep.EXAM && hasExamDate && examDate == null)
}

sealed interface OnboardingEvent {
    data object Finish : OnboardingEvent
    data class OpenLevelTest(val id: String) : OnboardingEvent
    data class ShowMessage(@param:StringRes val message: Int) : OnboardingEvent
}

@HiltViewModel
class OnboardingVM @Inject constructor(private val learningPath: LearningPathUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState = _uiState.asStateFlow()
    private val _events = Channel<OnboardingEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val paceLoader = PaceOptionsLoader(viewModelScope, learningPath)
    val paceOptions = paceLoader.options

    fun change(transform: (OnboardingUiState) -> OnboardingUiState) {
        if (!_uiState.value.isBusy) _uiState.update(transform)
    }

    fun back() = change { it.copy(step = SurveyStep.entries[(it.step.ordinal - 1).coerceAtLeast(0)]) }

    fun next() {
        val state = _uiState.value
        if (!state.canContinue) return
        if (state.step == SurveyStep.PACE) return save()
        val step = SurveyStep.entries[state.step.ordinal + 1]
        _uiState.update { it.copy(step = step) }
        if (step == SurveyStep.PACE) paceLoader.load(state.speakingBand, state.targetBand)
    }

    private fun save() = run(R.string.survey_save_failed) {
        val state = _uiState.value
        val path = learningPath.saveGoal(
            SaveGoalParams(
                targetBand = state.targetBand,
                examDate = state.examDate.takeIf { state.hasExamDate },
                studyDays = state.studyDays,
                pace = state.pace,
                speakingBand = state.speakingBand
            )
        )
        // Without a band there is no path yet, so the free test is offered
        if (path.stage == PathStage.STARTER) _uiState.update { it.copy(step = SurveyStep.TEST_OFFER) }
        else _events.send(OnboardingEvent.Finish)
    }

    fun startTest() = run(R.string.level_test_open_failed) {
        _events.send(OnboardingEvent.OpenLevelTest(learningPath.startLevelTest()))
    }

    private fun run(@StringRes failure: Int, action: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                Log.w("OnboardingVM", "Survey request failed", error)
                _events.send(OnboardingEvent.ShowMessage(failure))
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }
}
