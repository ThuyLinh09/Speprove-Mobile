package com.example.speprove.presentation.screens.progress

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.LearningProgress
import com.example.speprove.domain.models.learningPath.PathHistoryWeek
import com.example.speprove.domain.useCases.LearningPathUseCase
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.pagination.PagedListStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProgressUiState(
    val progress: LearningProgress? = null,
    val milestoneBand: Double? = null,
    val requestState: UiRequestState = UiRequestState.Idle
)

@HiltViewModel
class ProgressVM @Inject constructor(private val learningPath: LearningPathUseCase) : ViewModel() {
    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState = _uiState.asStateFlow()
    val weeks = PagedListStateHolder<PathHistoryWeek, Unit>(
        scope = viewModelScope,
        initialFilter = Unit,
        itemKey = PathHistoryWeek::id,
        loadPage = { learningPath.getWeeks(it.page, it.limit) },
        pageSize = 8
    )
    private var loadJob: Job? = null

    init {
        load()
        weeks.refresh()
    }

    fun load() {
        if (loadJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(requestState = UiRequestState.Loading)
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                coroutineScope {
                    val path = async { learningPath.getLearningPath() }
                    val progress = learningPath.getProgress()
                    ProgressUiState(progress, path.await().currentMilestone?.band, UiRequestState.Success)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (error !is AppException) Log.e("ProgressVM", "Could not load the progress", error)
                ProgressUiState(requestState = UiRequestState.Error(error as? AppException ?: AppException.Unknow))
            }
        }
    }
}
