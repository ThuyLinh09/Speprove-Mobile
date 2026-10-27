package com.example.speprove.presentation.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.speprove.presentation.screens.account.AccountVM
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.example.speprove.presentation.screens.home.HomeScreen
import com.example.speprove.presentation.screens.mockTest.MockTestSelectionScreen
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun MainScreen(rootNavController: NavController){
    val navController = rememberNavController()

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        NavHost(
            navController = navController,
            startDestination = AppDestinations.HOME.route,
        ) {
            composable(AppDestinations.HOME.route){
                HomeScreen(onClick = {})
            }
            composable(AppDestinations.FORECAST.route){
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
            composable(AppDestinations.PROFILE.route) { entry ->
                val accountOwner = remember(entry) { rootNavController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
                val accountVM: AccountVM = hiltViewModel(accountOwner)
                AccountScreen(
                    accountVM = accountVM,
                    onMockTestHistory = { rootNavController.navigate(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) },
                    onBalanceHistory = { rootNavController.navigate(ScreenName.ACCOUNT_BALANCE_HISTORY) },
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

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun MainScreenPreview(){
    val navController = rememberNavController()
    SpeproveTheme() {
        MainScreen(rootNavController = rememberNavController())
    }
}