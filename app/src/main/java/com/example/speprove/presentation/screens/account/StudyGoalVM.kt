package com.example.speprove.presentation.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.speprove.domain.useCases.LearningPathUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StudyGoalVM @Inject constructor(private val useCase: LearningPathUseCase) : ViewModel() {
    private val _targetBand = MutableStateFlow<Double?>(null)
    val targetBand = _targetBand.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _targetBand.value = try {
                useCase.getLearningPath().goal?.targetBand
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _targetBand.value
            }
        }
    }
}
