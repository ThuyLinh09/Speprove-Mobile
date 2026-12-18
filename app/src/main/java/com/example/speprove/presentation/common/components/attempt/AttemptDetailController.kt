package com.example.speprove.presentation.common.components.attempt

import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.domain.useCases.AttemptUseCase
import com.example.speprove.presentation.common.UiRequestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AttemptDetailState(
    val expandedId: String? = null,
    val selectedAttempt: Attempt? = null,
    val request: UiRequestState = UiRequestState.Idle
)

class AttemptDetailController(
    private val scope: CoroutineScope,
    private val attemptUseCase: AttemptUseCase,
    private val canReuse: (Attempt) -> Boolean = { true },
    private val onLoaded: (Attempt) -> Unit = {}
) {
    private val _state = MutableStateFlow(AttemptDetailState())
    val state = _state.asStateFlow()
    private var detailJob: Job? = null

    val currentAttempt: Attempt?
        get() = state.value.run { selectedAttempt?.takeIf { it.id == expandedId } }

    suspend fun awaitLoad(id: String) {
        if (state.value.expandedId == id) detailJob?.join()
    }

    private fun isLoading(id: String) = state.value.expandedId == id && detailJob?.isActive == true

    fun expandItem(id: String) {
        detailJob?.cancel()
        val current = state.value
        val cached = current.selectedAttempt
        when {
            current.expandedId == id -> _state.value = AttemptDetailState(selectedAttempt = cached)
            cached?.id == id && canReuse(cached) ->
                _state.value = AttemptDetailState(id, cached, UiRequestState.Success)
            else -> load(id)
        }
    }

    fun retry(id: String) {
        if (state.value.expandedId == id && state.value.request is UiRequestState.Error) load(id)
    }

    fun refreshQuietly(id: String) {
        if (currentAttempt?.id == id && !isLoading(id)) load(id, quietly = true)
    }

    fun updateIfExpanded(attempt: Attempt) {
        if (state.value.expandedId == attempt.id) {
            _state.value = AttemptDetailState(attempt.id, attempt, UiRequestState.Success)
        }
    }

    fun reset() {
        detailJob?.cancel()
        _state.value = AttemptDetailState()
    }

    private fun load(id: String, quietly: Boolean = false) {
        if (!quietly) _state.value = AttemptDetailState(expandedId = id, request = UiRequestState.Loading)
        detailJob = scope.launch {
            try {
                val attempt = attemptUseCase.getAttemptDetail(id)
                ensureActive()
                if (attempt.id != id) throw AppException.InvalidServerResponse
                updateIfExpanded(attempt)
                onLoaded(attempt)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (!quietly && state.value.expandedId == id) {
                    _state.value = AttemptDetailState(
                        expandedId = id,
                        request = UiRequestState.Error(error as? AppException ?: AppException.Unknow)
                    )
                }
            }
        }
    }
}
