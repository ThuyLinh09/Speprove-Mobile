package com.example.speprove.presentation.screens.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.screens.practice.components.PracticeBody
import com.example.speprove.presentation.screens.practice.components.QuestionListPopup

@Composable
fun PracticeScreen(
    practiceVM: PracticeVM = hiltViewModel(),
    topicId: String,
) {
    LaunchedEffect(topicId) {
        practiceVM.getListQuestion(topicId)
    }
    val uiState by practiceVM.uiState.collectAsStateWithLifecycle()
    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            PracticeBody(
                questions = uiState.questions,
                selectedQuestion = uiState.selectedQuestion,
                onQuestionSelected = {question ->
                    practiceVM.selectQuestion(question)
                }
            )

        }
    }
}