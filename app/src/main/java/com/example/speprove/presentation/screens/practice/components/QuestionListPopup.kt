package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import com.example.speprove.domain.models.forecast.Question
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun QuestionListPopup(
    questions: List<Question>,
    onQuestionSelected: (Question) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        QuestionListContent(
            questions = questions,
            onQuestionSelected = onQuestionSelected
        )
    }

}


@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun QuestionListPreview(){
    val question = Question("123","Câu hỏi 1", 1, 0)
    val question2 = Question("124","Câu hỏi 2", 1, 0)
    val questions = listOf(question, question2)
    SpeproveTheme {
        QuestionListPopup(
            questions,
            onQuestionSelected = {},
            onDismiss = {}
        )
    }
}