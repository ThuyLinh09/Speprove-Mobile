package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionListContent(
    questions: List<Question>,
    onQuestionSelected: (Question) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(9f / 16f)
            .padding(20.dp)
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(10.dp),
                clip = false
            )
            .background(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(10.dp),
            ),


    ){
        Card(
            modifier = Modifier
                .fillMaxSize(),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
            ),

        ) {
            Text(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                text = "List Question",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp,horizontal = 5.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = questions
                ){ index, question ->
                    QuestionItem(
                        index = index,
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
private fun QuestionListContentPreview(){
    val question = Question("123","Câu hỏi 1", 1, 0)
    val question2 = Question("124","Câu hỏi 2", 1, 0)
    val questions = listOf(question, question2)
    SpeproveTheme {
        QuestionListContent(
            questions,
            onQuestionSelected = {},
        )
    }
}