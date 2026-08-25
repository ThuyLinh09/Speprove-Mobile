package com.example.speprove.presentation.screens.practice

import com.example.speprove.domain.models.forecast.Question

data class PracticeUiState(
    val questions: List<Question> = emptyList(),
    val selectedQuestion: Question ?= null,
    val isQuestionLoading: Boolean = false,
    val isGetListQuestionSuccess: Boolean = false
)