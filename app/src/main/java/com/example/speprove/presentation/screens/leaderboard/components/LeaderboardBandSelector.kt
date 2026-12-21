package com.example.speprove.presentation.screens.leaderboard.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding

@Composable
internal fun LeaderboardBandSelector(selectedBand: Int, onSelectBand: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val buttonColors = SegmentedButtonDefaults.colors(
        activeContainerColor = colors.primary,
        activeContentColor = colors.onPrimary,
        activeBorderColor = colors.primary,
        inactiveContainerColor = colors.surfaceContainerHigh,
        inactiveContentColor = colors.onSurfaceVariant,
        inactiveBorderColor = colors.outlineVariant
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = ScreenHorizontalPadding)) {
        for (band in 6..8) {
            SegmentedButton(
                selected = selectedBand == band,
                onClick = { onSelectBand(band) },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = SegmentedButtonDefaults.itemShape(index = band - 6, count = 3),
                colors = buttonColors,
                icon = {}
            ) {
                Text(
                    stringResource(R.string.leaderboard_band, band),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
