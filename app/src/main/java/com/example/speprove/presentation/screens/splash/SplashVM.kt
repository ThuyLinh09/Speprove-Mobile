package com.example.speprove.presentation.screens.splash

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import com.example.speprove.presentation.common.UiRequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashVM @Inject constructor(
    private val authUseCase: AuthUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState = _uiState.asStateFlow()
    private var authCheckJob: Job? = null

    fun checkLoginStatus() {
        if (authCheckJob?.isActive == true ||
            _uiState.value.authState == UiRequestState.Loading ||
            _uiState.value.authState == UiRequestState.Success
        ) return
        _uiState.update { it.copy(authState = UiRequestState.Loading, isLoggedIn = null) }

        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val isLoggedIn = authUseCase.checkAuth()
                ensureActive()
                _uiState.update {
                    it.copy(authState = UiRequestState.Success, isLoggedIn = isLoggedIn)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                if (error !is AppException) Log.e("SplashVM", "Failed to check authentication", error)
                _uiState.update {
                    it.copy(
                        authState = UiRequestState.Error(error as? AppException ?: AppException.Unknow),
                        isLoggedIn = null
                    )
                }
            }
        }
        authCheckJob = job
        job.invokeOnCompletion {
            if (authCheckJob === job) {
                authCheckJob = null
                _uiState.update {
                    if (it.authState == UiRequestState.Loading) it.copy(authState = UiRequestState.Idle) else it
                }
            }
        }
        job.start()
    }
}
