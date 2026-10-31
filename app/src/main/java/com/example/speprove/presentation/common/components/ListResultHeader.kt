package com.example.speprove.presentation.common.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.R

@Composable
fun ListResultHeader(
    resultText: String?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    refreshEnabled: Boolean = true,
    refreshLabel: String = stringResource(R.string.refresh)
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (resultText != null) {
            Text(resultText, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        } else Spacer(Modifier.weight(1f))
        TextButton(enabled = refreshEnabled, onClick = onRefresh) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(refreshLabel)
        }
    }
}

@Preview(name = "List result header", widthDp = 360, showBackground = true)
@Composable
private fun ListResultHeaderPreview() {
    SpeproveTheme {
        ListResultHeader(resultText = "20 kết quả", onRefresh = {}, modifier = Modifier.padding(16.dp))
    }
}
