package com.example.speprove.presentation.screens.progress

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.screens.progress.components.PathDiary
import com.example.speprove.presentation.screens.progress.components.ProgressFigures
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding

@Composable
fun ProgressScreen(
    onBack: () -> Unit,
    onOpenTest: (String) -> Unit,
    onOpenAnswers: (questionId: String) -> Unit,
    viewModel: ProgressVM = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val weeks by viewModel.weeks.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { ToolBarComponent(stringResource(R.string.progress_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PillTabs(
                labels = listOf(stringResource(R.string.progress_figures), stringResource(R.string.progress_diary)),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = ScreenHorizontalPadding)
            )
            val progress = state.progress
            val failure = state.requestState as? UiRequestState.Error
            when {
                tab == 1 -> PathDiary(weeks, viewModel.weeks::refresh, viewModel.weeks::loadMore) { task ->
                    if (task.mockTestId != null) onOpenTest(task.mockTestId)
                    else task.question?.let { onOpenAnswers(it.id) }
                }
                progress != null -> ProgressFigures(progress, state.milestoneBand, onOpenTest)
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (failure == null) CircularProgressIndicator()
                    else ListStateMessage(
                        stringResource(R.string.progress_load_failed) + "\n" +
                            stringResource(ErrorMessageProvider.get(failure.exception)),
                        stringResource(R.string.retry),
                        viewModel::load,
                        isError = true
                    )
                }
            }
        }
    }
}
