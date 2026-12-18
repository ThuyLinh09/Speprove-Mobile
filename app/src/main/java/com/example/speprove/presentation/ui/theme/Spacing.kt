package com.example.speprove.presentation.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val ScreenHorizontalPadding = 12.dp
internal val CardPadding = 12.dp
internal val DialogMargin = 12.dp
internal val HistoryItemSpacing = 12.dp

internal fun screenListPadding(top: Dp = 12.dp, bottom: Dp = 24.dp) = PaddingValues(
    start = ScreenHorizontalPadding,
    end = ScreenHorizontalPadding,
    top = top,
    bottom = bottom
)
