package com.example.speprove.presentation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ExtendedColors(
    // Issue
    val issueMajorBackground: Color,
    val issueMajorText: Color,
    val issueMinorBackground: Color,
    val issueMinorText: Color,

    // Evaluation band
    val bandHighBackground: Color,
    val bandHighText: Color,
    val bandMediumBackground: Color,
    val bandMediumText: Color,
    val bandLowBackground: Color,
    val bandLowText: Color,

    // Status
    val preparingBackground: Color,
    val preparingText: Color,
    val processingBackground: Color,
    val processingText: Color,
    val completedBackground: Color,
    val completedText: Color,
    val failedBackground: Color,
    val failedText: Color,

    val accentBlue: Color,
    val accentIndigo: Color,
    val accentViolet: Color,

    val suggestionOnScrim: Color,

    // Mock test cards
    val mockFullTestAccent: Color,
    val mockFullTestStripStart: Color,
    val mockFullTestStripEnd: Color,

    // Learning path
    val path: PathColors,
)

private val SuccessBackgroundLight = Color(0xFFD1FAE5)
private val SuccessTextLight = Color(0xFF047857)
private val SuccessBackgroundDark = Color(0xFF12402E)
private val SuccessTextDark = Color(0xFF34D399)

val LightExtendedColors = ExtendedColors(
    issueMajorBackground = IssueMajorBackgroundLight,
    issueMajorText = IssueMajorTextLight,
    issueMinorBackground = IssueMinorBackgroundLight,
    issueMinorText = IssueMinorTextLight,

    bandHighBackground = SuccessBackgroundLight,
    bandHighText = SuccessTextLight,
    bandMediumBackground = IssueMinorBackgroundLight,
    bandMediumText = IssueMinorTextLight,
    bandLowBackground = ErrorContainerLight,
    bandLowText = OnErrorContainerLight,

    preparingBackground = IssueMinorBackgroundLight,
    preparingText = IssueMinorTextLight,
    processingBackground = PrimaryContainerLight,
    processingText = OnPrimaryContainerLight,
    completedBackground = SuccessBackgroundLight,
    completedText = SuccessTextLight,
    failedBackground = ErrorContainerLight,
    failedText = OnErrorContainerLight,

    accentBlue = Color(0xFF047857),
    accentIndigo = Color(0xFF92400E),
    accentViolet = Color(0xFF991B1B),
    suggestionOnScrim = Color.White,

    mockFullTestAccent = Color(0xFF065F46),
    mockFullTestStripStart = Color(0xFF10B981),
    mockFullTestStripEnd = Color(0xFFFFB800),
    path = LightPathColors,
)

val DarkExtendedColors = ExtendedColors(
    issueMajorBackground = IssueMajorBackgroundDark,
    issueMajorText = IssueMajorTextDark,
    issueMinorBackground = IssueMinorBackgroundDark,
    issueMinorText = IssueMinorTextDark,

    bandHighBackground = SuccessBackgroundDark,
    bandHighText = SuccessTextDark,
    bandMediumBackground = IssueMinorBackgroundDark,
    bandMediumText = IssueMinorTextDark,
    bandLowBackground = ErrorContainerDark,
    bandLowText = OnErrorContainerDark,

    preparingBackground = IssueMinorBackgroundDark,
    preparingText = IssueMinorTextDark,
    processingBackground = PrimaryContainerDark,
    processingText = OnPrimaryContainerDark,
    completedBackground = SuccessBackgroundDark,
    completedText = SuccessTextDark,
    failedBackground = ErrorContainerDark,
    failedText = OnErrorContainerDark,

    accentBlue = Color(0xFF34D399),
    accentIndigo = Color(0xFFFCD34D),
    accentViolet = Color(0xFFFCA5A5),
    suggestionOnScrim = Color.White,

    mockFullTestAccent = Color(0xFF6EE7B7),
    mockFullTestStripStart = Color(0xFF34D399),
    mockFullTestStripEnd = Color(0xFFFFB800),
    path = DarkPathColors,
)

val LocalExtendedColors = staticCompositionLocalOf {
    LightExtendedColors
}

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
