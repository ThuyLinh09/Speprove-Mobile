package com.example.speprove.presentation.common.navigation

import android.net.Uri
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.speprove.presentation.screens.account.AccountVM
import com.example.speprove.presentation.screens.account.AccountMockTestHistoryScreen
import com.example.speprove.presentation.screens.account.AccountBalanceHistoryScreen
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.screens.mockTest.MockTestResultScreen
import com.example.speprove.presentation.screens.mockTest.MockTestScreen
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsScreen
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordScreen
import com.example.speprove.presentation.screens.home.HomeScreen
import com.example.speprove.presentation.screens.login.LoginScreen
import com.example.speprove.presentation.screens.main.MainScreen
import com.example.speprove.presentation.screens.practice.PracticeScreen
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryScreen
import com.example.speprove.presentation.screens.register.RegisterScreen
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordScreen
import com.example.speprove.presentation.screens.splash.SplashScreen
import com.example.speprove.presentation.screens.verify.VerifyForgotPasswordScreen
import com.example.speprove.presentation.screens.verify.VerifyRegisterScreen

@Composable
fun AppNavController(){
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = ScreenName.SPLASH_SCREEN) {
        composable(route = ScreenName.SPLASH_SCREEN) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(route = ScreenName.LOGIN_SCREEN){
                        popUpTo(ScreenName.SPLASH_SCREEN){
                            inclusive = true
                        }
                    }
                },
                onNavigateToMain = {
                    navController.navigate(ScreenName.MAIN_SCREEN){
                        popUpTo(ScreenName.SPLASH_SCREEN){
                            inclusive = true
                        }
                    }
                }
            )
        }
        composable(route = ScreenName.LOGIN_SCREEN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(ScreenName.MAIN_SCREEN) {
                        popUpTo(ScreenName.LOGIN_SCREEN) {
                            inclusive = true
                        }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(ScreenName.REGISTER_SCREEN)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(ScreenName.FORGOT_PASSWORD_SCREEN)
                }
            )
        }

        composable(route = ScreenName.REGISTER_SCREEN) {
            RegisterScreen(
                onRegisterSuccess = { email ->
                    navController.navigate("verify_register_screen/${Uri.encode(email)}") {
                        popUpTo(ScreenName.REGISTER_SCREEN) {
                            inclusive = true
                        }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = ScreenName.VERIFY_REGISTER_SCREEN,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            VerifyRegisterScreen(
                email = email,
                onVerifyRegisterSuccess = {
                    navController.navigate(ScreenName.LOGIN_SCREEN) {
                        popUpTo(ScreenName.VERIFY_REGISTER_SCREEN) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(route = ScreenName.FORGOT_PASSWORD_SCREEN) {
            ForgotPasswordScreen(
                onSendSuccess = { email ->
                    navController.navigate("verify_forgot_password_screen/${Uri.encode(email)}"){
                        popUpTo(ScreenName.FORGOT_PASSWORD_SCREEN)
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = ScreenName.VERIFY_FORGOT_PASSWORD_SCREEN,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            VerifyForgotPasswordScreen(
                email = email,
                onVerifySuccess = { resetToken ->
                    navController.navigate("reset_password_screen/${Uri.encode(resetToken)}") {
                        popUpTo(ScreenName.VERIFY_FORGOT_PASSWORD_SCREEN) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(route = ScreenName.RESET_PASSWORD_SCREEN,
            arguments = listOf(
                navArgument("resetToken"){
                    type = NavType.StringType
                }
            )
        ){backStackEntry ->
            val resetToken = backStackEntry.arguments?.getString("resetToken") ?: ""
            ResetPasswordScreen(
                resetToken = resetToken,
                onResetPasswordSuccess = {
                    navController.navigate(ScreenName.LOGIN_SCREEN){
                        popUpTo(ScreenName.RESET_PASSWORD_SCREEN){
                            inclusive = true
                        }
                    }
                }
            )

        }

        composable(route = ScreenName.FORECAST_TOPIC_SCREEN,
            arguments = listOf(
                navArgument("forecastId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val forecastId = backStackEntry.arguments?.getString("forecastId") ?: ""
            ForecastTopicsScreen(
                forecastId = forecastId,
                onPart1TopicClick = { part1TopicId ->
                    navController.navigate(ScreenName.PRACTICE_SCREEN
                        .replace("{forecastId}", forecastId)
                        .replace("{forecastTopicId}", part1TopicId)
                        .replace("{part}", "1"))

                },
                onPart2CategoryClick = {category ->
                    navController.navigate(ScreenName.PRACTICE_SCREEN
                        .replace("{forecastId}", forecastId)
                        .replace("{category}", category)
                        .replace("{part}", "2")
                    )
                }
            )
        }

        composable(route = ScreenName.PRACTICE_SCREEN,
            arguments = listOf(
                navArgument("forecastId"){
                    type = NavType.StringType
                },
                navArgument("forecastTopicId"){
                    type = NavType.StringType
                },
                navArgument("category"){
                    type = NavType.StringType
                },
                navArgument("part"){
                    type = NavType.StringType
                }
            )
        ){backStackEntry ->
            val forecastId = backStackEntry.arguments?.getString("forecastId").orEmpty()
            val part1TopicId = backStackEntry.arguments?.getString("forecastTopicId")
            val part2Category = backStackEntry.arguments?.getString("category")
            val part = backStackEntry.arguments?.getString("part")

            PracticeScreen(
                forecastId = forecastId,
                part1TopicId = part1TopicId,
                part2Category = part2Category ,
                part = part,
                onHistoryClick = { forecastQuestionId ->
                    navController.navigate(ScreenName.ATTEMPT_SCREEN
                        .replace("{forecastQuestionId}", forecastQuestionId))
                }
            )
        }
        composable(route = ScreenName.ATTEMPT_SCREEN,
            arguments = listOf(
                navArgument("forecastQuestionId"){
                    type = NavType.StringType
                }
            )
        ){ backStackEntry ->
            val forecastQuestionId = backStackEntry.arguments?.getString("forecastQuestionId") ?: ""

            PracticeHistoryScreen(
                forecastQuestionId = forecastQuestionId,
                onBackClick ={
                    navController.popBackStack()
                }
            )
        }

        composable(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) { entry ->
            val accountOwner = remember(entry) { navController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
            val accountVM: AccountVM = hiltViewModel(accountOwner)
            AccountMockTestHistoryScreen(accountVM = accountVM, onBack = { navController.popBackStack() })
        }
        composable(ScreenName.ACCOUNT_BALANCE_HISTORY) { entry ->
            val accountOwner = remember(entry) { navController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
            val accountVM: AccountVM = hiltViewModel(accountOwner)
            AccountBalanceHistoryScreen(accountVM = accountVM, onBack = { navController.popBackStack() })
        }

        composable(ScreenName.MAIN_SCREEN){
            MainScreen(navController)
        }

        composable(
            route = ScreenName.MOCK_TEST_SCREEN,
            arguments = listOf(
                navArgument("part") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val partValue = backStackEntry.arguments
                ?.getString("part")
                .orEmpty()

            val part = SpeakingSessionType.valueOf(partValue)

            MockTestScreen(
                part = part,
            )
        }

        composable(
            route = ScreenName.MOCK_TEST_RESULT_SCREEN,
            arguments = listOf(
                navArgument("speakingSessionId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            MockTestResultScreen(
                speakingSessionId = backStackEntry.arguments
                    ?.getString("speakingSessionId")
                    .orEmpty(),
                onBackToHome = {
                    navController.navigate(ScreenName.MAIN_SCREEN) {
                        popUpTo(ScreenName.MAIN_SCREEN) { inclusive = true }
                    }
                }
            )
        }

        composable(route = ScreenName.HOME_SCREEN){
            HomeScreen{ id ->
                navController.navigate(ScreenName.DETAIL_SCREEN + "/$id")
            }
        }

    }
}