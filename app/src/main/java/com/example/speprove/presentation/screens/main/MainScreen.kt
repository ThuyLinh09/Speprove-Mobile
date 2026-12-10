package com.example.speprove.presentation.screens.main

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.speprove.presentation.screens.account.AccountVM
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.speprove.R
import com.example.speprove.presentation.common.components.AppBrand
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
    val context = LocalContext.current

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        topBar = {
            MainTopBar(brandWeight = FontWeight.Medium)
        },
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
                        onResumePractice = { bookmark ->
                            rootNavController.navigate(ScreenName.practice(bookmark.forecastId,
                                part = bookmark.part, questionId = bookmark.forecastQuestionId))
                        },
                        onForecastClick = { forecast ->
                            val title = if (forecast.quarter != null && forecast.year != null) {
                                context.getString(R.string.forecast_short_name, forecast.quarter, forecast.year)
                            } else {
                                forecast.name
                            }
                            rootNavController.navigate(ScreenName.forecastTopics(forecast.id, title))
                        }
                    )
                }
                composable(AppDestinations.MOCK_TEST.route) {
                    MockTestSelectionScreen(
                        onHistory = { rootNavController.navigate(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) },
                        onResume = { sessionId, mode ->
                            rootNavController.navigate(ScreenName.resumeMockTest(sessionId, mode))
                        },
                        onResult = { rootNavController.navigate(ScreenName.mockTestResult(it)) },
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
    brandWeight: FontWeight = FontWeight.SemiBold,
    hasUnreadNotifications: Boolean = false,
    onNotificationClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceBright) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppBrand(modifier = Modifier.weight(1f), compact = true, logoSize = 32.dp, compactNameWeight = brandWeight)
            IconButton(onClick = onNotificationClick, modifier = Modifier.size(48.dp)) {
                BadgedBox(badge = { if (hasUnreadNotifications) Badge() }) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = stringResource(
                            if (hasUnreadNotifications) R.string.notifications_unread else R.string.notifications
                        ),
                        modifier = Modifier.size(24.dp),
                        tint = colors.onSurface
                    )
                }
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
