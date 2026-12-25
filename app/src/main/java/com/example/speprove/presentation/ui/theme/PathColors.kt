package com.example.speprove.presentation.ui.theme

import androidx.compose.ui.graphics.Color

data class PathColors(
    val mint: Color,
    val leaf: Color,
    val coin: Color,
    val onCoin: Color,
    val road: Color,
    val roadDash: Color,
    val roadDone: Color,
    val hillFar: Color,
    val hillMiddle: Color,
    val hillNear: Color,
    val pole: Color,
    val notice: Color,
    val onNotice: Color,
    val trees: List<Color>,
    val trunk: Color,
    val pin: Color
)

internal val LightPathColors = PathColors(
    mint = Color(0xFFEFFAF4),
    leaf = Color(0xFF33443B),
    coin = Color(0xFFFFB800),
    onCoin = Color(0xFF451A03),
    road = Color(0xFFFFFFFF),
    roadDash = Color(0xFFB5D5C5),
    roadDone = Color(0xFF10B981),
    hillFar = Color(0xFFD9F2E5),
    hillMiddle = Color(0xFFC4EAD6),
    hillNear = Color(0xFFB4E2CA),
    pole = Color(0xFF065F46),
    notice = Color(0xFFFEF3C7),
    onNotice = Color(0xFF78350F),
    trees = listOf(Color(0xFF34D399), Color(0xFF10B981), Color(0xFF6EE7B7)),
    trunk = Color(0xFF7C6A58),
    pin = Color(0xFFDC2626)
)

internal val DarkPathColors = PathColors(
    mint = Color(0xFF0E1F18),
    leaf = Color(0xFFB9D3C6),
    coin = Color(0xFFFFB800),
    onCoin = Color(0xFF451A03),
    road = Color(0xFF46574E),
    roadDash = Color(0xFF6F8C7D),
    roadDone = Color(0xFF10B981),
    hillFar = Color(0xFF12291F),
    hillMiddle = Color(0xFF183A2B),
    hillNear = Color(0xFF1F4D39),
    pole = Color(0xFF6EE7B7),
    notice = Color(0xFF33260A),
    onNotice = Color(0xFFFDE68A),
    trees = listOf(Color(0xFF1F8A63), Color(0xFF17734F), Color(0xFF2BA577)),
    trunk = Color(0xFF6B5C4D),
    pin = Color(0xFFDC2626)
)
