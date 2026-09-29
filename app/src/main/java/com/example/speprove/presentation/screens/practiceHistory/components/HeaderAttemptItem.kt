package com.example.speprove.presentation.screens.practiceHistory.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.attempt.Attempt
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun HeaderAttemptItem(
    attempt: Attempt,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = 20.dp,
                vertical = 18.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth()
            ){
                Text(
                    text = attempt.createdAt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "Band ${attempt.scores?.overall}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }


            if(!isExpanded){
                Row(
                    modifier = Modifier.fillMaxWidth()
                ){
                    Text(
                        modifier = Modifier.weight(1f),
                        text = attempt.transcriptPreview?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,

                        )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun HeaderAttemptItemPreview(){
//    val result = Attempt(
//        id = "attempt-001",
//        audioUrl = "https://example.com/audio/attempt-001.mp3",
//        isPublic = false,
//        analysisProfile = null,
//        transcriptPreview = """
//            I think learning English is important because it gives
//            people more opportunities to communicate with others.
//        """.trimIndent(),
//        scores = null,
//        analysisMeta = null,
//        createdAt = "2026-09-25T08:30:00Z",
//        updatedAt = "2026-09-25T08:35:00Z"
//    )
//    SpeproveTheme() {
//        HeaderAttemptItem(
//            attempt = result,
//            isExpanded = false,
//            onClick = {}
//        )
//    }

}