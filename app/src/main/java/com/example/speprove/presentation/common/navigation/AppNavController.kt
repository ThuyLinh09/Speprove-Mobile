package com.example.speprove.presentation.common.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.speprove.R
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.socket.SessionSocketClient
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.auth.OtpType
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.screens.balanceHistory.BalanceHistoryScreen
import com.example.speprove.presentation.screens.forecastTopic.ForecastTopicsScreen
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordScreen
import com.example.speprove.presentation.screens.forgotPassword.ForgotPasswordVM
import com.example.speprove.presentation.screens.leaderboard.LeaderboardScreen
import com.example.speprove.presentation.screens.login.LoginScreen
import com.example.speprove.presentation.screens.login.LoginVM
import com.example.speprove.presentation.screens.main.MainScreen
import com.example.speprove.presentation.screens.mockTest.MockTestScreen
import com.example.speprove.presentation.screens.mockTestHistory.MockTestHistoryScreen
import com.example.speprove.presentation.screens.mockTestResult.MockTestResultScreen
import com.example.speprove.presentation.screens.notification.NotificationScreen
import com.example.speprove.presentation.screens.onboarding.OnboardingScreen
import com.example.speprove.presentation.screens.payment.PaymentScreen
import com.example.speprove.presentation.screens.practice.PracticeScreen
import com.example.speprove.presentation.screens.practiceHistory.PracticeHistoryScreen
import com.example.speprove.presentation.screens.progress.ProgressScreen
import com.example.speprove.presentation.screens.register.RegisterScreen
import com.example.speprove.presentation.screens.register.RegisterVM
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordScreen
import com.example.speprove.presentation.screens.resetPassword.ResetPasswordVM
import com.example.speprove.presentation.screens.splash.SplashScreen
import com.example.speprove.presentation.screens.verify.VerifyScreen
import com.example.speprove.presentation.screens.verify.VerifyVM
import com.example.speprove.presentation.screens.voiceRoomDetail.VoiceRoomDetailScreen
import com.example.speprove.presentation.widget.LearningPathRequest
import kotlinx.coroutines.flow.filterNotNull

private const val REGISTERED_EMAIL = "registeredEmail"

private fun NavController.navigateFrom(source: NavBackStackEntry, route: String) {
    if (currentBackStackEntry === source) navigate(route)
}

private fun NavController.showMockTestResult(source: NavBackStackEntry, sessionId: String) {
    if (currentBackStackEntry !== source) return
    navigate(ScreenName.mockTestResult(sessionId)) {
        popUpTo(source.destination.id) { inclusive = true }
    }
}

private val screensLeftForLink = setOf(
    ScreenName.FORECAST_TOPIC_SCREEN, ScreenName.ATTEMPT_SCREEN, ScreenName.LEADERBOARD, ScreenName.PROGRESS,
    ScreenName.MOCK_TEST_RESULT_SCREEN, ScreenName.NOTIFICATIONS, ScreenName.ACCOUNT_MOCK_TEST_HISTORY,
    ScreenName.ACCOUNT_BALANCE_HISTORY
)

@Composable
fun AppNavController(
    tokenStorage: TokenStorage,
    sessionSocket: SessionSocketClient,
    pendingNotification: String?,
    consumeNotification: () -> Unit,
    learningPathRequest: LearningPathRequest? = null,
    consumeLearningPathRequest: () -> Unit = {},
    pendingInvite: String? = null,
    consumeInvite: () -> Unit = {}
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(pendingNotification, currentEntry) {
        if (pendingNotification == null) return@LaunchedEffect
        when (currentEntry?.destination?.route) {
            null, ScreenName.SPLASH_SCREEN, ScreenName.NOTIFICATIONS -> return@LaunchedEffect
            else -> {
                if (tokenStorage.accountSessionGeneration() == null ||
                    runCatching { navController.getBackStackEntry(ScreenName.MAIN_SCREEN) }.isFailure
                ) {
                    consumeNotification()
                    return@LaunchedEffect
                }
                navController.navigate(ScreenName.NOTIFICATIONS) { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(pendingInvite, learningPathRequest, currentEntry) {
        val hasRequest = pendingInvite != null || learningPathRequest != null
        if (hasRequest && currentEntry?.destination?.route in screensLeftForLink) {
            navController.popBackStack(ScreenName.MAIN_SCREEN, inclusive = false)
        }
    }
    val sessionVersion by tokenStorage.sessionChanges.collectAsStateWithLifecycle()
    val isGuest = remember(sessionVersion) { tokenStorage.accountSessionGeneration() == null }
    if (!isGuest && currentEntry != null && currentEntry?.destination?.route != ScreenName.SPLASH_SCREEN) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(lifecycle, sessionVersion) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                sessionSocket.observe(sessionVersion)
            }
        }
    }
    val onGuestLogin: (() -> Unit)? = if (isGuest) {
        { navController.navigate(ScreenName.LOGIN_SCREEN) { launchSingleTop = true } }
    } else null
    val enterApp: () -> Unit = {
        if (runCatching { navController.getBackStackEntry(ScreenName.MAIN_SCREEN) }.isSuccess) {
            navController.popBackStack(ScreenName.LOGIN_SCREEN, inclusive = true)
        } else {
            navController.navigate(ScreenName.MAIN_SCREEN) {
                popUpTo(ScreenName.LOGIN_SCREEN) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    val context = LocalContext.current
    val sessionFailure by tokenStorage.sessionFailure.collectAsStateWithLifecycle()
    LaunchedEffect(sessionFailure) {
        val error = sessionFailure ?: return@LaunchedEffect
        if (!tokenStorage.consumeSessionFailure(error)) return@LaunchedEffect
        Toast.makeText(context, ErrorMessageProvider.get(error), Toast.LENGTH_SHORT).show()
        when (navController.currentDestination?.route) {
            ScreenName.SPLASH_SCREEN, ScreenName.LOGIN_SCREEN -> Unit
            else -> navController.navigate(ScreenName.LOGIN_SCREEN) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = ScreenName.SPLASH_SCREEN) {
        composable(route = ScreenName.SPLASH_SCREEN) {
            val initialSession = remember { tokenStorage.accountSessionGeneration() }
            SplashScreen(
                onNavigateToLogin = {
                    tokenStorage.clearSessionIfCurrent(initialSession)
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
        composable(route = ScreenName.LOGIN_SCREEN) { entry ->
            val loginVM: LoginVM = hiltViewModel(entry)
            LaunchedEffect(entry) {
                val handle = entry.savedStateHandle
                handle.getStateFlow<String?>(REGISTERED_EMAIL, null).filterNotNull().collect { email ->
                    handle[REGISTERED_EMAIL] = null
                    loginVM.resetForm(email)
                }
            }
            LoginScreen(
                loginVM = loginVM,
                onLoginSuccess = enterApp,
                onContinueAsGuest = enterApp,
                onNavigateToRegister = {
                    navController.navigateFrom(entry, ScreenName.REGISTER_SCREEN)
                },
                onNavigateToForgotPassword = {
                    navController.navigateFrom(entry, ScreenName.PASSWORD_RECOVERY_GRAPH)
                }
            )
        }

        composable(route = ScreenName.REGISTER_SCREEN) { entry ->
            val loginState = remember(entry) {
                navController.getBackStackEntry(ScreenName.LOGIN_SCREEN).savedStateHandle
            }
            RegisterScreen(
                registerVM = hiltViewModel<RegisterVM, RegisterVM.Factory> { it.create(loginState) },
                onGoogleLoginSuccess = enterApp,
                onRegisterSuccess = { email, resendAvailableAt ->
                    navController.navigate(ScreenName.verifyOtp(OtpType.REGISTER, email, resendAvailableAt)) {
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

        val otpArguments = listOf(
            navArgument("email") { type = NavType.StringType },
            navArgument("resendAvailableAt") {
                type = NavType.LongType
                defaultValue = 0L
            }
        )
        composable(ScreenName.VERIFY_REGISTER_SCREEN, arguments = otpArguments) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            VerifyScreen(
                type = OtpType.REGISTER,
                email = email,
                resendAvailableAt = backStackEntry.arguments?.getLong("resendAvailableAt") ?: 0L,
                onContinue = {
                    if (!navController.popBackStack(ScreenName.LOGIN_SCREEN, inclusive = false)) {
                        navController.navigate(ScreenName.LOGIN_SCREEN) {
                            popUpTo(ScreenName.VERIFY_REGISTER_SCREEN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    navController.currentBackStackEntry?.savedStateHandle?.set(REGISTERED_EMAIL, email)
                },
                onRestartRegistration = {
                    navController.navigate(ScreenName.REGISTER_SCREEN) {
                        popUpTo(ScreenName.VERIFY_REGISTER_SCREEN) { inclusive = true }
                    }
                }
            )
        }

        navigation(
            startDestination = ScreenName.FORGOT_PASSWORD_SCREEN,
            route = ScreenName.PASSWORD_RECOVERY_GRAPH
        ) {
            composable(route = ScreenName.FORGOT_PASSWORD_SCREEN) { entry ->
                val loginState = remember(entry) {
                    navController.getBackStackEntry(ScreenName.LOGIN_SCREEN).savedStateHandle
                }
                ForgotPasswordScreen(
                    forgotPasswordVM = hiltViewModel<ForgotPasswordVM, ForgotPasswordVM.Factory> { it.create(loginState) },
                    onSendSuccess = { email, resendAvailableAt ->
                        navController.navigate(ScreenName.verifyOtp(OtpType.FORGOT_PASSWORD, email, resendAvailableAt)) {
                            popUpTo(ScreenName.FORGOT_PASSWORD_SCREEN) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = ScreenName.VERIFY_FORGOT_PASSWORD_SCREEN,
                arguments = otpArguments
            ) { backStackEntry ->
                val recoveryEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(ScreenName.PASSWORD_RECOVERY_GRAPH)
                }
                VerifyScreen(
                    type = OtpType.FORGOT_PASSWORD,
                    resendAvailableAt = backStackEntry.arguments?.getLong("resendAvailableAt") ?: 0L,
                    email = backStackEntry.arguments?.getString("email").orEmpty(),
                    verifyVM = hiltViewModel(recoveryEntry),
                    onContinue = {
                        navController.navigate(ScreenName.RESET_PASSWORD_SCREEN) { launchSingleTop = true }
                    }
                )
            }

            composable(route = ScreenName.RESET_PASSWORD_SCREEN) { backStackEntry ->
                val loginEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(ScreenName.LOGIN_SCREEN)
                }
                val loginVM: LoginVM = hiltViewModel(loginEntry)
                val recoveryEntry = remember(backStackEntry) {
                    navController.getBackStackEntry(ScreenName.PASSWORD_RECOVERY_GRAPH)
                }
                val recoveryVM: VerifyVM = hiltViewModel(recoveryEntry)
                val exitRecovery: () -> Unit = {
                    recoveryVM.clearResetToken()
                    navController.popBackStack(ScreenName.PASSWORD_RECOVERY_GRAPH, inclusive = true)
                }
                BackHandler(onBack = exitRecovery)
                ResetPasswordScreen(
                    recoveryVM = recoveryVM,
                    resetPasswordVM = hiltViewModel<ResetPasswordVM, ResetPasswordVM.Factory> {
                        it.create(loginEntry.savedStateHandle)
                    },
                    onRestartRecovery = {
                        recoveryVM.clearResetToken()
                        navController.navigate(ScreenName.PASSWORD_RECOVERY_GRAPH) {
                            popUpTo(ScreenName.PASSWORD_RECOVERY_GRAPH) { inclusive = true }
                        }
                    },
                    onResetPasswordSuccess = {
                        loginVM.resetForm(recoveryVM.uiState.value.email)
                        Toast.makeText(context, R.string.reset_password_success, Toast.LENGTH_SHORT).show()
                        exitRecovery()
                    }
                )
            }
        }

        composable(
            route = ScreenName.FORECAST_TOPIC_SCREEN,
            arguments = listOf(
                navArgument("forecastId") { type = NavType.StringType },
                navArgument("name") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val forecastId = backStackEntry.arguments?.getString("forecastId") ?: ""
            ForecastTopicsScreen(
                forecastId = forecastId,
                forecastName = backStackEntry.arguments?.getString("name"),
                onBackClick = { navController.popBackStack() },
                onPart1TopicClick = { topic ->
                    navController.navigateFrom(
                        backStackEntry,
                        ScreenName.practice(forecastId, topicId = topic.id, topicName = topic.topic.name)
                    )
                },
                onPart2CategoryClick = { category ->
                    navController.navigateFrom(
                        backStackEntry,
                        ScreenName.practice(forecastId, part = 2, category = category)
                    )
                }
            )
        }

        composable(
            route = ScreenName.PRACTICE_SCREEN,
            arguments = listOf(
                navArgument("forecastId") { type = NavType.StringType },
                navArgument("forecastTopicId") { type = NavType.StringType },
                navArgument("category") { type = NavType.StringType },
                navArgument("question") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("topicName") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("words") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("fromPath") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("part") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val forecastId = backStackEntry.arguments?.getString("forecastId").orEmpty()
            val part1TopicId = backStackEntry.arguments?.getString("forecastTopicId")
            val part2Category = backStackEntry.arguments?.getString("category")
            val part = backStackEntry.arguments?.getString("part")

            PracticeScreen(
                onGuestLogin = onGuestLogin,
                onBackClick = { navController.popBackStack() },
                onPaymentClick = { navController.navigateFrom(backStackEntry, ScreenName.PAYMENT) },
                forecastId = forecastId,
                part1TopicId = part1TopicId,
                part2Category = part2Category,
                part = part,
                targetId = backStackEntry.arguments?.getString("question"),
                topicName = backStackEntry.arguments?.getString("topicName"),
                showWords = backStackEntry.arguments?.getBoolean("words") == true,
                remembersQuestion = backStackEntry.arguments?.getBoolean("fromPath") != true,
                onLeaderboardClick = { questionId ->
                    navController.navigateFrom(backStackEntry, ScreenName.leaderboard(questionId))
                },
                onHistoryClick = { questionId ->
                    navController.navigateFrom(backStackEntry, ScreenName.practiceHistory(questionId))
                }
            )
        }
        composable(
            route = ScreenName.ATTEMPT_SCREEN,
            arguments = listOf(
                navArgument("questionId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val questionId = backStackEntry.arguments?.getString("questionId") ?: ""

            PracticeHistoryScreen(
                questionId = questionId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = ScreenName.LEADERBOARD,
            arguments = listOf(navArgument("questionId") { type = NavType.StringType })
        ) {
            LeaderboardScreen(onBack = { navController.popBackStack() })
        }

        composable(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) { entry ->
            MockTestHistoryScreen(
                onBack = { navController.popBackStack() },
                onResume = { session ->
                    session.type?.let { part ->
                        navController.navigateFrom(entry, ScreenName.resumeMockTest(session.id, part))
                    }
                },
                onViewResult = { session ->
                    navController.navigateFrom(entry, ScreenName.mockTestResult(session.id))
                }
            )
        }
        composable(ScreenName.ACCOUNT_BALANCE_HISTORY) {
            BalanceHistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(ScreenName.PAYMENT) {
            PaymentScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = ScreenName.VOICE_ROOM_SCREEN,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
        ) { backStackEntry ->
            VoiceRoomDetailScreen(
                roomId = backStackEntry.arguments?.getString("roomId").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }

        composable(ScreenName.MAIN_SCREEN) { entry ->
            MainScreen(
                rootNavController = navController,
                onGuestLogin = onGuestLogin,
                onNotifications = { navController.navigateFrom(entry, ScreenName.NOTIFICATIONS) },
                learningPathRequest = learningPathRequest,
                consumeLearningPathRequest = consumeLearningPathRequest,
                pendingInvite = pendingInvite,
                consumeInvite = consumeInvite
            )
        }
        composable(ScreenName.ONBOARDING) { entry ->
            OnboardingScreen(
                onClose = { if (navController.currentBackStackEntry === entry) navController.popBackStack() },
                onOpenLevelTest = { id ->
                    if (navController.currentBackStackEntry === entry) {
                        navController.navigate(ScreenName.resumeMockTest(id, SpeakingSessionType.PLACEMENT)) {
                            popUpTo(ScreenName.ONBOARDING) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(ScreenName.PROGRESS) { entry ->
            ProgressScreen(
                onBack = { navController.popBackStack() },
                onOpenTest = { navController.navigateFrom(entry, ScreenName.mockTestResult(it)) },
                onOpenAnswers = { navController.navigateFrom(entry, ScreenName.practiceHistory(it)) }
            )
        }
        composable(ScreenName.NOTIFICATIONS) { entry ->
            val main = remember(entry) { navController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
            NotificationScreen(
                viewModel = hiltViewModel(main),
                pendingNotification = pendingNotification,
                consumeNotification = consumeNotification,
                onBack = { if (navController.currentBackStackEntry === entry) navController.popBackStack() },
                onBalanceHistory = { navController.navigateFrom(entry, ScreenName.ACCOUNT_BALANCE_HISTORY) },
                onMockTestResult = { navController.navigateFrom(entry, ScreenName.mockTestResult(it)) }
            )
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
                onGuestLogin = onGuestLogin,
                mockTestVM = hiltViewModel(key = if (isGuest) "guestLobby" else "mockTest"),
                onViewResult = { navController.showMockTestResult(backStackEntry, it) },
                onBackClick = { navController.popBackStack() },
                onPaymentClick = { navController.navigateFrom(backStackEntry, ScreenName.PAYMENT) },
            )
        }

        composable(
            route = ScreenName.MOCK_TEST_RESUME_SCREEN,
            arguments = listOf(
                navArgument("sessionId") { type = NavType.StringType },
                navArgument("part") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId").orEmpty()
            val part = SpeakingSessionType.valueOf(backStackEntry.arguments?.getString("part").orEmpty())
            MockTestScreen(
                part = part,
                onViewResult = { navController.showMockTestResult(backStackEntry, it) },
                sessionId = sessionId,
                onBackClick = { navController.popBackStack() }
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
                onBack = { navController.popBackStack() }
            )
        }

    }
}
