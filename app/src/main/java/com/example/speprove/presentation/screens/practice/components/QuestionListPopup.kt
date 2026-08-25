package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionListPopup(
    questions: List<Question>,
    onQuestionSelected: (Question) -> Unit,
    onDismiss: () -> Unit
) {
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
    ) {
        Card(
            modifier = Modifier
                .width(300.dp)
                .height(500.dp)
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )
        ) {

            Text(
                text = "List Question",
                textAlign = TextAlign.Center
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    items = questions
                ){ question ->
                    QuestionItem(
                        question = question,
                        onClick = {
                            onQuestionSelected(question)
                        }
                    )
                }
            }
        }
    }

}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun QuestionListPreview(){
//    val question = Question("Câu hỏi 1", 1, 0)
//    val question2 = Question("Câu hỏi 2", 1, 0)
//    val questions = listOf(question, question2)
//    SpeproveTheme {
////        QuestionListPopup(
////            questions,
////            onQuestionSelected = {}
////        )
//    }
}