package com.example.speprove.presentation.screens.main

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.presentation.common.components.LocalTabActions
import com.example.speprove.presentation.common.components.RoundIconButton
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.ScreenName
import com.example.speprove.presentation.screens.account.AccountScreen
import com.example.speprove.presentation.screens.account.AccountVM
import com.example.speprove.presentation.screens.account.StudyGoalVM
import com.example.speprove.presentation.screens.forecast.ForecastsScreen
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.screens.forecast.components.ForecastsBody
import com.example.speprove.presentation.screens.learningPath.GuestLearningPath
import com.example.speprove.presentation.screens.learningPath.LearningPathEvent
import com.example.speprove.presentation.screens.learningPath.LearningPathScreen
import com.example.speprove.presentation.screens.mockTest.MockTestSelectionScreen
import com.example.speprove.presentation.screens.notification.NotificationSync
import com.example.speprove.presentation.screens.notification.NotificationVM
import com.example.speprove.presentation.screens.voiceRoom.VoiceRoomScreen
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.widget.LearningPathRequest

@Composable
fun MainScreen(
    rootNavController: NavController,
    onNotifications: () -> Unit,
    onGuestLogin: (() -> Unit)? = null,
    learningPathRequest: LearningPathRequest? = null,
    consumeLearningPathRequest: () -> Unit = {},
    pendingInvite: String? = null,
    consumeInvite: () -> Unit = {}
) {
    val navController = rememberNavController()
    val openTab = { destination: AppDestinations ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val startsNextTask = learningPathRequest == LearningPathRequest.NEXT_TASK && onGuestLogin == null
    LaunchedEffect(learningPathRequest) {
        if (learningPathRequest == null) return@LaunchedEffect
        openTab(AppDestinations.LEARNING_PATH)
        if (!startsNextTask) consumeLearningPathRequest()
    }
    LaunchedEffect(pendingInvite) {
        if (pendingInvite != null) openTab(AppDestinations.VOICE_ROOM)
    }
    val unreadCount = if (onGuestLogin == null) {
        val notificationVM: NotificationVM = hiltViewModel()
        NotificationSync(notificationVM, inboxVisible = false)
        notificationVM.unreadCount.collectAsStateWithLifecycle().value
    } else 0
    MainBody(
        unreadCount = unreadCount,
        onGuestLogin = onGuestLogin,
        onNotifications = onNotifications,
        currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route,
        onSelect = select@{ destination ->
            if (destination == AppDestinations.PROFILE && onGuestLogin != null) {
                onGuestLogin()
                return@select
            }
            openTab(destination)
        }
    ) {
        MainNavHost(
            navController,
            rootNavController,
            onGuestLogin,
            pendingInvite,
            consumeInvite,
            onNextTaskStarted = consumeLearningPathRequest.takeIf { startsNextTask }
        ) { openTab(AppDestinations.FORECAST) }
    }
}

@Composable
private fun MainBody(
    currentRoute: String?,
    onSelect: (AppDestinations) -> Unit,
    unreadCount: Int = 0,
    onNotifications: () -> Unit = {},
    onGuestLogin: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        CompositionLocalProvider(
            LocalTabActions provides {
                if (onGuestLogin != null) GuestLoginButton(onGuestLogin)
                else NotificationsButton(unreadCount, onNotifications)
            },
            content = content
        )
        BottomNavigationBar(currentRoute, onSelect)
    }
}

@Composable
private fun MainNavHost(
    navController: NavHostController,
    rootNavController: NavController,
    onGuestLogin: (() -> Unit)?,
    pendingInvite: String?,
    consumeInvite: () -> Unit,
    onNextTaskStarted: (() -> Unit)?,
    onForecast: () -> Unit
) {
    val startTab = rememberSaveable {
        if (onGuestLogin == null) AppDestinations.LEARNING_PATH.route else AppDestinations.FORECAST.route
    }

    fun openDetail(route: String) {
        if (rootNavController.currentDestination?.route != ScreenName.MAIN_SCREEN) return
        rootNavController.navigate(route)
    }

    NavHost(
        navController = navController,
        startDestination = startTab,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable(AppDestinations.LEARNING_PATH.route) {
            if (onGuestLogin != null) {
                GuestLearningPath(onGuestLogin)
                return@composable
            }
            LearningPathScreen(
                onEvent = { event ->
                    when (event) {
                        LearningPathEvent.OpenSurvey -> openDetail(ScreenName.ONBOARDING)
                        is LearningPathEvent.OpenQuestion -> openDetail(
                            ScreenName.pathPractice(
                                event.forecastId,
                                part = event.part,
                                questionId = event.questionId,
                                showWords = event.showWords
                            )
                        )
                        is LearningPathEvent.OpenMockTest -> openDetail(ScreenName.mockTest(event.type))
                        is LearningPathEvent.OpenLevelTest ->
                            openDetail(ScreenName.resumeMockTest(event.id, event.kind))
                        is LearningPathEvent.ShowMessage -> Unit
                    }
                },
                onForecast = onForecast,
                onProgress = { openDetail(ScreenName.PROGRESS) },
                onOpenTestResult = { openDetail(ScreenName.mockTestResult(it)) },
                onNextTaskStarted = onNextTaskStarted
            )
        }
        composable(AppDestinations.FORECAST.route) {
            val resources = LocalResources.current
            ForecastsScreen(
                onResumePractice = { bookmark ->
                    openDetail(
                        ScreenName.practice(
                            bookmark.forecastId,
                            part = bookmark.part,
                            questionId = bookmark.forecastQuestionId
                        )
                    )
                },
                onForecastClick = { forecast ->
                    val title = if (forecast.quarter != null && forecast.year != null) {
                        resources.getString(R.string.forecast_short_name, forecast.quarter, forecast.year)
                    } else {
                        forecast.name
                    }
                    openDetail(ScreenName.forecastTopics(forecast.id, title))
                }
            )
        }
        composable(AppDestinations.MOCK_TEST.route) {
            MockTestSelectionScreen(
                isGuest = onGuestLogin != null,
                onHistory = onGuestLogin ?: { openDetail(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) },
                onResume = { sessionId, mode ->
                    openDetail(ScreenName.resumeMockTest(sessionId, mode))
                },
                onResult = { openDetail(ScreenName.mockTestResult(it)) },
                onPartClick = { part ->
                    openDetail(ScreenName.mockTest(part))
                }
            )
        }
        composable(AppDestinations.VOICE_ROOM.route) {
            VoiceRoomScreen(
                onGuestLogin = onGuestLogin,
                pendingInvite = pendingInvite,
                consumeInvite = consumeInvite,
                onNavigateToRoom = { roomId ->
                    rootNavController.navigate(ScreenName.voiceRoom(roomId)) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(AppDestinations.PROFILE.route) { entry ->
            val accountOwner = remember(entry) { rootNavController.getBackStackEntry(ScreenName.MAIN_SCREEN) }
            val accountVM: AccountVM = hiltViewModel(accountOwner)
            val goalVM: StudyGoalVM = hiltViewModel()
            if (onGuestLogin == null) {
                LifecycleStartEffect(goalVM) {
                    goalVM.load()
                    onStopOrDispose {}
                }
            }
            AccountScreen(
                accountVM = accountVM,
                targetBand = goalVM.targetBand.collectAsStateWithLifecycle().value,
                isGuest = onGuestLogin != null,
                onMockTestHistory = { openDetail(ScreenName.ACCOUNT_MOCK_TEST_HISTORY) },
                onBalanceHistory = { openDetail(ScreenName.ACCOUNT_BALANCE_HISTORY) },
                onPayment = { openDetail(ScreenName.PAYMENT) },
                onLogout = {
                    if (rootNavController.currentBackStackEntry === accountOwner) {
                        rootNavController.navigate(ScreenName.LOGIN_SCREEN) {
                            popUpTo(ScreenName.MAIN_SCREEN) { inclusive = true }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun GuestLoginButton(onClick: () -> Unit) {
    Button(onClick) { Text(stringResource(R.string.guest_login), style = MaterialTheme.typography.labelMedium) }
}

@Composable
private fun NotificationsButton(unreadCount: Int, onClick: () -> Unit) {
    Box {
        RoundIconButton(
            Icons.Default.NotificationsNone,
            if (unreadCount > 0) stringResource(R.string.notifications_unread, unreadCount)
            else stringResource(R.string.notifications),
            onClick
        )
        if (unreadCount > 0) {
            Badge(Modifier.align(Alignment.TopEnd)) { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
        }
    }
}

@Preview(name = "Main · Light", showSystemUi = true)
@Preview(name = "Main · Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScreenPreview() {
    MainPreviewContent()
}

@Preview(name = "Main · Guest", showSystemUi = true)
@Composable
private fun GuestMainScreenPreview() {
    MainPreviewContent(onGuestLogin = {})
}

@Composable
private fun MainPreviewContent(onGuestLogin: (() -> Unit)? = null) {
    SpeproveTheme {
        MainBody(
            currentRoute = AppDestinations.FORECAST.route,
            onSelect = {},
            unreadCount = 3,
            onGuestLogin = onGuestLogin
        ) {
            ForecastsBody(
                state = PagedListState(
                    filter = ForecastFilter(),
                    items = listOf(Forecast("1", stringResource(R.string.forecast_short_name, 3, 2026), null)),
                    hasLoaded = true
                ),
                onForecastClick = {}
            )
        }
    }
}
