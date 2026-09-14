package com.example.speprove.presentation.screens.practice.suggestion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun SuggestionCard(
    suggestion: Suggestion,
    onPlayAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levelColor = when (suggestion.level) {
        SuggestionLevel.BASIC -> Color(0xFF3B82B6)
        SuggestionLevel.INTERMEDIATE -> Color(0xFF3F9D8A)
        SuggestionLevel.ADVANCED -> Color(0xFF8066B3)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Level
            Surface(
                shape = RoundedCornerShape(50),
                color = levelColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = when (suggestion.level) {
                        SuggestionLevel.BASIC -> "CƠ BẢN"
                        SuggestionLevel.INTERMEDIATE -> "TRUNG CẤP"
                        SuggestionLevel.ADVANCED -> "NÂNG CAO"
                    },
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = levelColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Word + audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = suggestion.word,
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

            Text(
                text = suggestion.type,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = suggestion.meaning,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Text(
                text = suggestion.example,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
private fun suggestionLevelColor(
    level: SuggestionLevel
): Color {
    return when (level) {
        SuggestionLevel.BASIC -> Color(0xFF38BDF8)
        SuggestionLevel.INTERMEDIATE -> Color(0xFF34D399)
        SuggestionLevel.ADVANCED -> Color(0xFFA78BFA)
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
private fun SuggestionCardPreview(){
    val suggestion = Suggestion(
        "1",
        "word",
        "type",
        "meaning",
        "example",
        SuggestionLevel.BASIC
    )
    SpeproveTheme() {
        SuggestionCard(
            suggestion,
            {}
        )
    }
}
data class Suggestion(
    val id: String,
    val word: String,
    val type: String,
    val meaning: String,
    val example: String,
    val level: SuggestionLevel
)

enum class SuggestionLevel {
    BASIC,
    INTERMEDIATE,
    ADVANCED
}