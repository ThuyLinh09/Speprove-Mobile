package com.example.speprove.presentation.common.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestinations(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    FORECAST("FORECAST","Forecast", Icons.Default.MenuBook),
    MOCK_TEST("MOCK_TEST", "Thi thử", Icons.Default.Mic),
    VOICE_ROOM("VOICE_ROOM", "Phòng nói", Icons.Default.Groups),
    PROFILE("PROFILE","Tài khoản", Icons.Default.Person),
}
