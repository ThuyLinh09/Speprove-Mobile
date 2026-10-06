package com.example.speprove.presentation.screens.practice.questionList

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
fun QuestionItem(
    index: Int,
    question: Question,
    onClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(){
                scope.launch {
                    delay(240)
                    onClick()

                }

            },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.inversePrimary.copy(0.3f)
    ) {
        Row(
            modifier = Modifier.padding(10.dp)
        ) {

            Text(
                text = "${index + 1}. ${question.content}",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
@Preview (showBackground = true, showSystemUi = true)
private fun QuestionItemPreview(){
//    val question = Question("123","124","content", 1,0,1,1)
//    SpeproveTheme{
//        QuestionItem(
//            0,
//            question,
//            onClick = {}
//        )
//    }
}