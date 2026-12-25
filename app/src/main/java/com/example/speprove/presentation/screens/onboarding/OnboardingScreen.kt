package com.example.speprove.presentation.screens.onboarding

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.BAND_STEP
import com.example.speprove.domain.models.learningPath.DEFAULT_SPEAKING_BAND
import com.example.speprove.domain.models.learningPath.MIN_STUDY_DAYS
import com.example.speprove.domain.models.learningPath.Pace
import com.example.speprove.domain.models.learningPath.PaceOption
import com.example.speprove.domain.models.learningPath.SPEAKING_BANDS
import com.example.speprove.domain.models.learningPath.TARGET_BANDS
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.screens.learningPath.components.BandStepper
import com.example.speprove.presentation.screens.learningPath.components.ChoiceRow
import com.example.speprove.presentation.screens.learningPath.components.ChoiceTile
import com.example.speprove.presentation.screens.learningPath.components.ExamDateField
import com.example.speprove.presentation.screens.learningPath.components.PathButton
import com.example.speprove.presentation.screens.learningPath.components.PathOutlinedButton
import com.example.speprove.presentation.screens.learningPath.components.StudyDayPicker
import com.example.speprove.presentation.screens.learningPath.components.labelRes
import com.example.speprove.presentation.ui.theme.SpeproveTheme

private const val QUESTION_COUNT = 5
private const val TARGETS_PER_ROW = 3

@Composable
fun OnboardingScreen(
    onClose: () -> Unit,
    onOpenLevelTest: (String) -> Unit,
    viewModel: OnboardingVM = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val options by viewModel.paceOptions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close by rememberUpdatedState(onClose)
    val openTest by rememberUpdatedState(onOpenLevelTest)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    OnboardingEvent.Finish -> close()
                    is OnboardingEvent.OpenLevelTest -> openTest(event.id)
                    is OnboardingEvent.ShowMessage ->
                        Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val goBack = {
        if (state.step == SurveyStep.BAND || state.step == SurveyStep.TEST_OFFER) onClose() else viewModel.back()
    }
    BackHandler(onBack = goBack)
    OnboardingBody(state, options, viewModel::change, goBack, viewModel::next, { viewModel.startTest() }, onClose)
}

@Composable
private fun OnboardingBody(
    state: OnboardingUiState,
    options: List<PaceOption>,
    onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onStartTest: () -> Unit,
    onLater: () -> Unit
) {
    val isOffer = state.step == SurveyStep.TEST_OFFER
    Scaffold(
        topBar = {
            Column {
                ToolBarComponent(
                    if (isOffer) stringResource(R.string.survey_title)
                    else stringResource(R.string.survey_step, state.step.ordinal + 1, QUESTION_COUNT),
                    onBackPress = onBack
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val colors = MaterialTheme.colorScheme
                    repeat(QUESTION_COUNT) { index ->
                        val color = if (index <= state.step.ordinal) colors.primary else colors.surfaceContainerHighest
                        Box(Modifier.weight(1f).height(8.dp).background(color, CircleShape))
                    }
                }
            }
        },
        bottomBar = {
            if (!isOffer) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.step != SurveyStep.BAND) {
                        OutlinedButton(onBack, Modifier.heightIn(min = 52.dp), enabled = !state.isBusy) {
                            Text(stringResource(R.string.survey_previous))
                        }
                    }
                    Button(onNext, Modifier.weight(1f).heightIn(min = 52.dp), enabled = state.canContinue) {
                        Text(stringResource(
                            if (state.step == SurveyStep.PACE && state.speakingBand != null) R.string.survey_finish
                            else R.string.survey_next
                        ))
                    }
                }
            }
        }
    ) { padding ->
        key(state.step) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.step) {
                    SurveyStep.BAND -> BandQuestion(state, onChange)
                    SurveyStep.TARGET -> TargetQuestion(state, onChange)
                    SurveyStep.EXAM -> ExamQuestion(state, onChange)
                    SurveyStep.DAYS -> DaysQuestion(state, onChange)
                    SurveyStep.PACE -> PaceQuestion(state, options, onChange)
                    SurveyStep.TEST_OFFER -> {
                        Question(R.string.survey_test_title, stringResource(R.string.survey_test_message))
                        PathButton(stringResource(R.string.survey_test_start), !state.isBusy, onStartTest)
                        PathOutlinedButton(stringResource(R.string.survey_test_later), !state.isBusy, onLater)
                        Text(
                            stringResource(R.string.survey_test_later_message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(title: Int, message: String) {
    Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    Text(
        message,
        Modifier.padding(bottom = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BandQuestion(state: OnboardingUiState, onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit) {
    Question(R.string.survey_band_title, stringResource(R.string.survey_band_message))
    val isKnown = state.speakingBand != null
    ChoiceRow(stringResource(R.string.survey_band_unknown), !isKnown, { onChange { it.copy(speakingBand = null) } })
    ChoiceRow(stringResource(R.string.survey_band_known), isKnown, {
        onChange { it.copy(speakingBand = it.speakingBand ?: DEFAULT_SPEAKING_BAND) }
    })
    if (isKnown) {
        BandStepper(stringResource(R.string.survey_band_value), state.speakingBand, SPEAKING_BANDS) { band ->
            onChange { it.copy(speakingBand = band) }
        }
    }
}

@Composable
private fun TargetQuestion(state: OnboardingUiState, onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit) {
    Question(R.string.survey_target_title, stringResource(R.string.survey_target_message))
    generateSequence(TARGET_BANDS.start) { it + BAND_STEP }.takeWhile { it <= TARGET_BANDS.endInclusive }
        .chunked(TARGETS_PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { band ->
                    ChoiceTile(
                        selected = band == state.targetBand,
                        onClick = { onChange { it.copy(chosenTarget = band) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(band.toBand(), Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
                repeat(TARGETS_PER_ROW - row.size) { Row(Modifier.weight(1f)) {} }
            }
        }
}

@Composable
private fun ExamQuestion(state: OnboardingUiState, onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit) {
    Question(R.string.survey_exam_title, stringResource(R.string.survey_exam_message))
    ChoiceRow(stringResource(R.string.survey_exam_open), !state.hasExamDate, { onChange { it.copy(hasExamDate = false) } })
    ChoiceRow(stringResource(R.string.survey_exam_dated), state.hasExamDate, { onChange { it.copy(hasExamDate = true) } })
    if (state.hasExamDate) {
        ExamDateField(state.examDate, { date -> onChange { it.copy(examDate = date) } }, canClear = false)
    }
}

@Composable
private fun DaysQuestion(state: OnboardingUiState, onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit) {
    Question(R.string.survey_days_title, stringResource(R.string.survey_days_message))
    StudyDayPicker(state.studyDays) { days -> onChange { it.copy(studyDays = days) } }
    Text(
        stringResource(
            if (state.studyDays.size == MIN_STUDY_DAYS) R.string.survey_days_minimum else R.string.survey_days_count,
            state.studyDays.size
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PaceQuestion(
    state: OnboardingUiState,
    options: List<PaceOption>,
    onChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit
) {
    Question(R.string.survey_pace_title, stringResource(R.string.survey_pace_message, state.studyDays.size))
    Pace.entries.forEach { pace ->
        val option = options.firstOrNull { it.pace == pace }
        ChoiceRow(
            title = stringResource(pace.labelRes()),
            selected = pace == state.pace,
            onClick = { onChange { it.copy(pace = pace) } },
            description = option?.byDays?.get(state.studyDays.size)?.let {
                stringResource(R.string.survey_pace_estimate, option.minutes, it.weeks, it.credits)
            }
        )
    }
}

@Preview(name = "Survey · Light", widthDp = 393, heightDp = 852)
@Preview(name = "Survey · Dark", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingPreview() {
    SpeproveTheme { OnboardingBody(OnboardingUiState(step = SurveyStep.TARGET), emptyList(), {}, {}, {}, {}, {}) }
}
