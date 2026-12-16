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

    // Vocabulary suggestion levels
    val suggestionBasic: Color,
    val suggestionIntermediate: Color,
    val suggestionAdvanced: Color,
    val suggestionOnScrim: Color,

    // Mock test cards
    val mockPart1Accent: Color,
    val mockPart2Accent: Color,
    val mockPart3Accent: Color,
    val mockFullTestAccent: Color,
    val mockFullTestStripStart: Color,
    val mockFullTestStripEnd: Color,
)

private val SuccessBackgroundLight = Color(0xFFDDF7EC)
private val SuccessTextLight = Color(0xFF047252)
private val SuccessBackgroundDark = Color(0xFF16382B)
private val SuccessTextDark = Color(0xFF6EE7B7)

private val AccentBlueLight = Color(0xFF196BB5)
private val AccentIndigoLight = Color(0xFF495DB8)
private val AccentVioletLight = Color(0xFF7146BE)
private val AccentBlueDark = Color(0xFF72B7F5)
private val AccentIndigoDark = Color(0xFF98A6F5)
private val AccentVioletDark = Color(0xFFBE9BF4)

private val MockFullTestAccentLight = Color(0xFF6746BB)
private val MockFullTestStripStartLight = Color(0xFF2F63C7)
private val MockFullTestStripEndLight = Color(0xFFB43C8B)
private val MockFullTestAccentDark = Color(0xFFB39AF3)
private val MockFullTestStripStartDark = Color(0xFF7DABFF)
private val MockFullTestStripEndDark = Color(0xFFEC9BCF)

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

    suggestionBasic = AccentBlueLight,
    suggestionIntermediate = AccentIndigoLight,
    suggestionAdvanced = AccentVioletLight,
    suggestionOnScrim = Color.White,

    mockPart1Accent = AccentBlueLight,
    mockPart2Accent = AccentIndigoLight,
    mockPart3Accent = AccentVioletLight,
    mockFullTestAccent = MockFullTestAccentLight,
    mockFullTestStripStart = MockFullTestStripStartLight,
    mockFullTestStripEnd = MockFullTestStripEndLight,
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

    suggestionBasic = AccentBlueDark,
    suggestionIntermediate = AccentIndigoDark,
    suggestionAdvanced = AccentVioletDark,
    suggestionOnScrim = Color.White,

    mockPart1Accent = AccentBlueDark,
    mockPart2Accent = AccentIndigoDark,
    mockPart3Accent = AccentVioletDark,
    mockFullTestAccent = MockFullTestAccentDark,
    mockFullTestStripStart = MockFullTestStripStartDark,
    mockFullTestStripEnd = MockFullTestStripEndDark,
)

val LocalExtendedColors = staticCompositionLocalOf {
    LightExtendedColors
}

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
