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

    // Mock test cards
    val mockPart1Accent: Color,
    val mockPart2Accent: Color,
    val mockPart3Accent: Color,
    val mockFullTestAccent: Color,
    val mockFullTestStripStart: Color,
    val mockFullTestStripEnd: Color,
)

val LightExtendedColors = ExtendedColors(
    issueMajorBackground = IssueMajorBackgroundLight,
    issueMajorText = IssueMajorTextLight,
    issueMinorBackground = IssueMinorBackgroundLight,
    issueMinorText = IssueMinorTextLight,

    bandHighBackground = Color(0xFFDDF7EC),
    bandHighText = Color(0xFF047857),

    bandMediumBackground = Color(0xFFFFF0C7),
    bandMediumText = Color(0xFFB45309),

    bandLowBackground = Color(0xFFFFE2E0),
    bandLowText = Color(0xFFB91C1C),

    preparingBackground = Color(0xFFFFF1D6),
    preparingText = Color(0xFFA16207),

    processingBackground = Color(0xFFE1F0FF),
    processingText = Color(0xFF1769AA),

    completedBackground = Color(0xFFDDF7EC),
    completedText = Color(0xFF047857),

    failedBackground = Color(0xFFFFE2E0),
    failedText = Color(0xFFB91C1C),

    mockPart1Accent = Color(0xFF196BB5),
    mockPart2Accent = Color(0xFF495DB8),
    mockPart3Accent = Color(0xFF7146BE),
    mockFullTestAccent = Color(0xFF6746BB),
    mockFullTestStripStart = Color(0xFF2F63C7),
    mockFullTestStripEnd = Color(0xFFB43C8B),
)

val DarkExtendedColors = ExtendedColors(
    issueMajorBackground = IssueMajorBackgroundDark,
    issueMajorText = IssueMajorTextDark,
    issueMinorBackground = IssueMinorBackgroundDark,
    issueMinorText = IssueMinorTextDark,

    bandHighBackground = Color(0xFF16382B),
    bandHighText = Color(0xFF6EE7B7),

    bandMediumBackground = Color(0xFF3D3217),
    bandMediumText = Color(0xFFFCD34D),

    bandLowBackground = Color(0xFF452125),
    bandLowText = Color(0xFFFCA5A5),

    preparingBackground = Color(0xFF3D3217),
    preparingText = Color(0xFFFCD34D),

    processingBackground = Color(0xFF17334A),
    processingText = Color(0xFF93C5FD),

    completedBackground = Color(0xFF16382B),
    completedText = Color(0xFF6EE7B7),

    failedBackground = Color(0xFF452125),
    failedText = Color(0xFFFCA5A5),

    mockPart1Accent = Color(0xFF72B7F5),
    mockPart2Accent = Color(0xFF98A6F5),
    mockPart3Accent = Color(0xFFBE9BF4),
    mockFullTestAccent = Color(0xFFB39AF3),
    mockFullTestStripStart = Color(0xFF7DABFF),
    mockFullTestStripEnd = Color(0xFFEC9BCF),
)

val LocalExtendedColors = staticCompositionLocalOf {
    LightExtendedColors
}

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
