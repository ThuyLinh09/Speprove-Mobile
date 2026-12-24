package com.example.speprove.presentation.screens.main

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
import com.example.speprove.presentation.common.components.AppBrand
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.ScreenName
import com.example.speprove.presentation.screens.account.AccountScreen
import com.example.speprove.presentation.screens.account.AccountVM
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

@Composable
fun MainScreen(
    rootNavController: NavController,
    onNotifications: () -> Unit,
    onGuestLogin: (() -> Unit)? = null,
    openLearningPath: Boolean = false,
    consumeOpenLearningPath: () -> Unit = {}
) {
    val navController = rememberNavController()
    val openTab = { destination: AppDestinations ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    LaunchedEffect(openLearningPath) {
        if (!openLearningPath) return@LaunchedEffect
        openTab(AppDestinations.LEARNING_PATH)
        consumeOpenLearningPath()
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
        MainNavHost(navController, rootNavController, onGuestLogin) { openTab(AppDestinations.FORECAST) }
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
    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        topBar = { MainTopBar(unreadCount = unreadCount, onNotificationClick = onNotifications, onGuestLogin = onGuestLogin) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            content()
            BottomNavigationBar(currentRoute, onSelect)
        }
    }
}

@Composable
private fun MainNavHost(
    navController: NavHostController,
    rootNavController: NavController,
    onGuestLogin: (() -> Unit)?,
    onForecast: () -> Unit
) {
    // A guest has no path, so the first tab stays the one where they can practice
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
                            ScreenName.practice(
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
                onOpenTestResult = { openDetail(ScreenName.mockTestResult(it)) }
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
            AccountScreen(
                accountVM = accountVM,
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
fun MainTopBar(
    brandWeight: FontWeight = FontWeight.Medium,
    unreadCount: Int = 0,
    onNotificationClick: () -> Unit = {},
    onGuestLogin: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceBright) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppBrand(modifier = Modifier.weight(1f), compact = true, logoSize = 32.dp, compactNameWeight = brandWeight)
            if (onGuestLogin != null) {
                TextButton(onClick = onGuestLogin) {
                    Text(stringResource(R.string.guest_login), style = MaterialTheme.typography.labelLarge)
                }
            } else IconButton(onClick = onNotificationClick, modifier = Modifier.size(48.dp)) {
                BadgedBox(badge = {
                    if (unreadCount > 0) {
                        Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = if (unreadCount > 0) {
                            stringResource(R.string.notifications_unread, unreadCount)
                        } else stringResource(R.string.notifications),
                        modifier = Modifier.size(24.dp),
                        tint = colors.onSurface
                    )
                }
            }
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
