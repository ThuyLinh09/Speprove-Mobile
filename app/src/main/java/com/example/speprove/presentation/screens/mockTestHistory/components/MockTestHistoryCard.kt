package com.example.speprove.presentation.screens.mockTestHistory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.api.mockTest.SpeakingSessionResponse
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun MockTestHistoryCard(session: SpeakingSessionResponse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(session.typeLabel(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                session.startedAt?.let {
                    Text(formatHistoryDate(it), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            SessionStatus(session)
        }
    }
}


@Composable
private fun SessionStatus(session: SpeakingSessionResponse) {
    val (text, color) = when (session.status) {
        0, 1 -> stringResource(R.string.mock_test_history_in_progress) to MaterialTheme.colorScheme.onSecondaryContainer
        2 -> stringResource(R.string.mock_test_history_processing) to MaterialTheme.colorScheme.onTertiaryContainer
        3 -> (session.result?.overall?.let { stringResource(R.string.mock_test_history_band, it) }
            ?: stringResource(R.string.mock_test_history_completed)) to MaterialTheme.colorScheme.primary
        4 -> stringResource(if (session.refundedAt == null) R.string.mock_test_history_failed
        else R.string.mock_test_history_refunded) to MaterialTheme.colorScheme.error
        else -> stringResource(R.string.mock_test_history_processing) to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(text = text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color)
}

private fun formatHistoryDate(isoDate: String): String = try {
    val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX", Locale.US).parse(isoDate)
        ?: SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX", Locale.US).parse(isoDate)
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    }.format(parsed)
} catch (_: Exception) {
    isoDate
}

private fun SpeakingSessionResponse.typeLabel(): String = when (type) {
    "mock_p1" -> "Part 1"
    "mock_p2" -> "Part 2"
    "mock_p3" -> "Part 3"
    "full_test" -> "Full Test"
    else -> type
}

