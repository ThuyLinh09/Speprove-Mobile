package com.example.speprove.presentation.screens.main

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.speprove.presentation.screens.account.AccountVM
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.ScreenName
import com.example.speprove.presentation.screens.account.AccountScreen
import com.example.speprove.presentation.screens.forecast.ForecastsScreen
import com.example.speprove.presentation.screens.mockTest.MockTestSelectionScreen
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomScreen
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun MainScreen(rootNavController: NavController){
    val navController = rememberNavController()

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        topBar = { MainTopBar() },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppDestinations.FORECAST.route,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(AppDestinations.FORECAST.route) {
                    ForecastsScreen(
                        onForecastClick = { forecastId ->
                            rootNavController.navigate(ScreenName.FORECAST_TOPIC_SCREEN.replace("{forecastId}", forecastId))
                        }
                    )
                }
                composable(AppDestinations.MOCK_TEST.route) {
                    MockTestSelectionScreen(
                        onPartClick = { part ->
                            rootNavController.navigate(ScreenName.MOCK_TEST_SCREEN.replace("{part}", part.name))
                        }
                    )
                }
                composable(AppDestinations.VOICE_ROOM.route) {
                    VoiceRoomScreen(
                        onNavigateToRoom = { roomId ->
                            rootNavController.navigate(ScreenName.VOICE_ROOM_SCREEN.replace("{roomId}", Uri.encode(roomId))) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(AppDestinations.PROFILE.route) { entry ->
                    val accountOwner = remember(entry) { rootNavController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
                    val accountVM: AccountVM = hiltViewModel(accountOwner)
                    AccountScreen(
                        accountVM = accountVM,
                        onMockTestHistory = { rootNavController.navigate(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) },
                        onBalanceHistory = { rootNavController.navigate(ScreenName.ACCOUNT_BALANCE_HISTORY) },
                        onPayment = { rootNavController.navigate(ScreenName.PAYMENT) },
                        onLogout = {
                            rootNavController.navigate(ScreenName.LOGIN_SCREEN) {
                                popUpTo(ScreenName.MAIN_SCREEN) {
                                    inclusive = true
                                }
                            }
                        },
                    )
                }
            }
            BottomNavigationBar(navController)
        }
    }
}

@Composable
fun MainTopBar(
    hasUnreadNotifications: Boolean = false,
    onNotificationClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(11.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(23.dp),
                )
            }

            Text(
                text = "Speprove",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(onClick = onNotificationClick),
            contentAlignment = Alignment.Center,
        ) {
            BadgedBox(
                badge = {
                    if (hasUnreadNotifications) {
                        Badge()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsNone,
                    contentDescription = "Thông báo",
                    modifier = Modifier.size(25.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun MainScreenPreview(){
    val navController = rememberNavController()
    SpeproveTheme() {
        MainScreen(rootNavController = rememberNavController())
    }
}
