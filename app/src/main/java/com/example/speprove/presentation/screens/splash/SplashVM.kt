package com.example.speprove.presentation.screens.splash

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.useCases.AuthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SplashVM @Inject constructor(
    private val authUseCase: AuthUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<SplashUiState>(SplashUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        checkSession()
    }

    fun retry() {
        if (_uiState.value is SplashUiState.Error) checkSession()
    }

    private fun checkSession() {
        _uiState.value = SplashUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val signedIn = withContext(Dispatchers.IO) { authUseCase.checkAuth() }
                if (signedIn) SplashUiState.Main else SplashUiState.Login
            } catch (error: CancellationException) {
                throw error
            } catch (error: AppException) {
                SplashUiState.Error(error)
            } catch (error: Exception) {
                Log.e("SplashVM", "Failed to check authentication", error)
                SplashUiState.Error(AppException.Unknow)
            }
        }
    }
}
