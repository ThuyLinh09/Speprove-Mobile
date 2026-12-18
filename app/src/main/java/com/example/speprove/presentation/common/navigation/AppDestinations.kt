package com.example.speprove.presentation.common.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.speprove.R

enum class AppDestinations(
    val route: String,
    @get:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    FORECAST("FORECAST", R.string.tab_forecast, Icons.Default.MenuBook),
    MOCK_TEST("MOCK_TEST", R.string.mock_selection_title, Icons.Default.Mic),
    VOICE_ROOM("VOICE_ROOM", R.string.voice_room_title, Icons.Default.Groups),
    PROFILE("PROFILE", R.string.account, Icons.Default.Person)
}
