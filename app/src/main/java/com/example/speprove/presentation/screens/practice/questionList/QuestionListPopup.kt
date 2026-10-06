package com.example.speprove.presentation.screens.practice.questionList

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.domain.models.question.Question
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
//    val question = Question("123","125","Câu hỏi 1", 1, 0,1,2)
//    val question2 = Question("124","126","Câu hỏi 2", 1, 0,1,2)
//    val questions = listOf(question, question2)
//    SpeproveTheme {
//        QuestionListPopup(
//            questions,
//            onQuestionSelected = {},
//            onDismiss = {}
//        )
//    }
}