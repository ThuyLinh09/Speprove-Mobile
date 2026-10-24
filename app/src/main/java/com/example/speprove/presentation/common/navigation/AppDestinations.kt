package com.example.speprove.presentation.common.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestinations(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("HOME","Home", Icons.Default.Home),
    FORECAST("FORECAST","Forecast", Icons.Default.MenuBook),
    MOCK_TEST("MOCK_TEST", "Thi thử", Icons.Default.Mic),
    PROFILE("PROFILE","Profile", Icons.Default.Settings),
}