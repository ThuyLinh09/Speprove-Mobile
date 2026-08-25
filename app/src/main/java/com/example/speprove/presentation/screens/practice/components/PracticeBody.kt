package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.screens.practice.PracticeUiState
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun PracticeBody(
    questions: List<Question>,
    selectedQuestion: Question?,
    onQuestionSelected: (Question) -> Unit,
){
    var showQuestionList by rememberSaveable{ mutableStateOf(true) }


    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 10.dp
                )
                    .clickable{ showQuestionList = !showQuestionList},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question number",
                    style = MaterialTheme.typography.labelLarge
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Change question",
                )
            }
            Spacer(Modifier.height(20.dp))
            selectedQuestion?.let {
                Text(
                    text = it.content,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()

                )
            }


            Spacer(Modifier.height(20.dp))

            QuestionAudioPlayer()

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary
                    )
                    .clickable{
                        // TODO start recording
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Record",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }


        if (showQuestionList) {
            QuestionListPopup(
                questions = questions,
                onQuestionSelected = { question ->
                    onQuestionSelected(question)
                    showQuestionList = false
                },
                onDismiss = {
                    showQuestionList = false
                }
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun PracticeBodyPreview(){
    val fakeQuestions = listOf(
        Question(
            id = "question-1",
            content = "Where is your hometown?",
            part = 1,
            status = 1
        ),
        Question(
            id = "question-2",
            content = "Do you like your hometown?",
            part = 1,
            status = 1
        ),
        Question(
            id = "question-3",
            content = "What do you like most about your hometown?",
            part = 1,
            status = 1
        ),
        Question(
            id = "question-4",
            content = "Would you like to live in your hometown in the future?",
            part = 1,
            status = 1
        ),
        Question(
            id = "question-5",
            content = "How has your hometown changed in recent years?",
            part = 1,
            status = 1
        )
    )

    val fakePracticeUiState = PracticeUiState(
        questions = fakeQuestions,
        selectedQuestion = fakeQuestions.first(),
        isQuestionLoading = false,
        isGetListQuestionSuccess = true
    )
    SpeproveTheme() {
        PracticeBody(
            questions = fakeQuestions,
            selectedQuestion = fakeQuestions.first(),
            onQuestionSelected = {}
        )
    }
}