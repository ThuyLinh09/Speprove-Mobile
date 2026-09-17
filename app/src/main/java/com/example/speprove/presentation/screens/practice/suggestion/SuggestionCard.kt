package com.example.speprove.presentation.screens.practice.suggestion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.domain.models.suggestion.VocabularySuggestion
import com.example.speprove.domain.models.suggestion.VocabularySuggestionKind
import com.example.speprove.domain.models.suggestion.VocabularySuggestionLevel
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun SuggestionCard(
    suggestion: VocabularySuggestion,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levelColor = when (suggestion.level) {
        VocabularySuggestionLevel.BASIC -> Color(0xFF3B82B6)
        VocabularySuggestionLevel.INTERMEDIATE -> Color(0xFF3F9D8A)
        VocabularySuggestionLevel.ADVANCED -> Color(0xFF8066B3)
    }

    Card(
        modifier = modifier
            .dropShadow(
                shape = RoundedCornerShape(24.dp),
                shadow = Shadow(
                    radius = 18.dp,
                    spread = 4.dp,
                    color = levelColor.copy(alpha = 0.25f),
                )
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            4.dp,
            levelColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = suggestion.text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onPlayAudio
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Phát âm",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = levelColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = suggestion.type.value,
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = levelColor
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = suggestion.meaning,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "“${suggestion.example}”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun SuggestionCardPreview(){
    val suggestion = VocabularySuggestion(
        "1",
        "123",
        "document",
        VocabularySuggestionKind.WORD,
        "tài liệu",
        "Ví dụ",
        VocabularySuggestionLevel.BASIC
    )
    SpeproveTheme() {
        SuggestionCard(
            suggestion,
            {}
        )
    }
}