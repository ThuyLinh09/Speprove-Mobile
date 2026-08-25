package com.example.speprove.presentation.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.domain.useCases.auth.CheckAuthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashVM @Inject constructor(
    private val checkAuthUseCase: CheckAuthUseCase
): ViewModel(){
    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState = _uiState.asStateFlow()

    fun checkLoginStatus(){
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true
                )
            }

            val isLoggedIn = checkAuthUseCase()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoggedIn = isLoggedIn
                )
            }
        }
    }
}