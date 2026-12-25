package com.example.speprove.presentation.screens.learningPath

import androidx.annotation.StringRes
import com.example.speprove.domain.models.learningPath.LearningPath
import com.example.speprove.domain.models.learningPath.PathNews
import com.example.speprove.domain.models.learningPath.StudyGoal
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.UiRequestState

data class GoalDraft(val goal: StudyGoal, val speakingBand: Double?)

data class LearningPathUiState(
    val path: LearningPath? = null,
    val requestState: UiRequestState = UiRequestState.Idle,
    val givenName: String? = null,
    val isBusy: Boolean = false,
    val goalDraft: GoalDraft? = null,
    val isSavingGoal: Boolean = false,
    val passedMilestone: PathNews? = null,
    val offersWidget: Boolean = false
)

sealed interface LearningPathEvent {
    data object OpenSurvey : LearningPathEvent
    data class OpenQuestion(
        val forecastId: String,
        val questionId: String,
        val part: Int,
        val showWords: Boolean
    ) : LearningPathEvent
    data class OpenMockTest(val type: SpeakingSessionType) : LearningPathEvent
    data class OpenLevelTest(val id: String, val kind: SpeakingSessionType) : LearningPathEvent
    data class ShowMessage(@param:StringRes val message: Int, val number: Int? = null) : LearningPathEvent
}
