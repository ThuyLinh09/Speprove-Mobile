package com.example.speprove.presentation.screens.leaderboard.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.speprove.R
import com.example.speprove.presentation.common.components.PillTabs
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding

@Composable
internal fun LeaderboardBandSelector(selectedBand: Int, onSelectBand: (Int) -> Unit) {
    val bands = 6..8
    PillTabs(
        labels = bands.map { stringResource(R.string.leaderboard_band, it) },
        selected = selectedBand - bands.first,
        onSelect = { onSelectBand(bands.first + it) },
        modifier = Modifier.padding(horizontal = ScreenHorizontalPadding)
    )
}
