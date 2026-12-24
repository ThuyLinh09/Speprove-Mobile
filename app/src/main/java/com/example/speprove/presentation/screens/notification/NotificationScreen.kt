package com.example.speprove.presentation.screens.notification

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import com.example.speprove.data.remote.notificationsAllowed
import com.example.speprove.presentation.MainActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.R
import com.example.speprove.domain.models.notification.AppNotification
import com.example.speprove.domain.models.notification.NotificationRefType
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.components.ToolBarComponent
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.HistoryItemSpacing
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.screenListPadding

@Composable
internal fun NotificationSync(viewModel: NotificationVM, inboxVisible: Boolean) {
    LifecycleResumeEffect(viewModel, inboxVisible) {
        val job = viewModel.observe(inboxVisible)
        onPauseOrDispose { job.cancel() }
    }
}

@Composable
fun NotificationScreen(
    viewModel: NotificationVM,
    pendingNotification: String?,
    consumeNotification: () -> Unit,
    onBack: () -> Unit,
    onBalanceHistory: () -> Unit,
    onMockTestResult: (String) -> Unit
) {
    NotificationSync(viewModel, inboxVisible = true)
    val list by viewModel.list.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val readState by viewModel.readState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = stringResource(R.string.notifications_mark_failed)
    val openFailure = stringResource(R.string.notifications_open_failed)
    fun open(item: AppNotification) {
        if (item.opensBalance) onBalanceHistory()
        else item.resultId?.let(onMockTestResult)
    }
    var opening by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingNotification) {
        opening = pendingNotification ?: return@LaunchedEffect
        consumeNotification()
    }
    LaunchedEffect(opening) {
        val id = opening ?: return@LaunchedEffect
        val item = viewModel.openPush(id)
        if (item == null) snackbar.showSnackbar(openFailure) else open(item)
        opening = null
    }
    LaunchedEffect(readState.failed) {
        if (readState.failed) {
            snackbar.showSnackbar(failure)
            viewModel.clearError()
        }
    }
    NotificationBody(
        state = list,
        unreadCount = unreadCount,
        readState = readState,
        snackbar = snackbar,
        onBack = onBack,
        onFilter = viewModel::filter,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onMarkAll = viewModel::markAllRead,
        permission = { EnableNotifications() },
        onOpen = { item ->
            viewModel.markRead(item)
            open(item)
        }
    )
}

@Composable
private fun EnableNotifications() {
    val context = LocalContext.current
    val activity = LocalActivity.current ?: return
    var allowed by remember { mutableStateOf(context.notificationsAllowed()) }
    LifecycleResumeEffect(activity) {
        allowed = context.notificationsAllowed()
        onPauseOrDispose {}
    }
    if (allowed) return
    val permission = Manifest.permission.POST_NOTIFICATIONS
    val preferences = remember { context.getSharedPreferences("notification_permission", 0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = context.notificationsAllowed()
        (activity as? MainActivity)?.notificationDevice?.sync()
    }
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                (!preferences.getBoolean("asked", false) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission))
            ) {
                preferences.edit().putBoolean("asked", true).apply()
                launcher.launch(permission)
            } else {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                }
                context.startActivity(intent)
            }
        }
    ) {
        Icon(Icons.Default.NotificationsNone, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.notifications_enable))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationBody(
    state: PagedListState<AppNotification, Boolean>,
    unreadCount: Int,
    readState: NotificationReadState = NotificationReadState(),
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit = {},
    onFilter: (Boolean) -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onMarkAll: () -> Unit = {},
    permission: @Composable () -> Unit = {},
    onOpen: (AppNotification) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val unreadOnly = state.filter
    val visibleItems = remember(state.items, unreadOnly) {
        if (unreadOnly) state.items.filter { it.unread } else state.items
    }
    fun selectFilter(value: Boolean) {
        if (value == unreadOnly) return
        listState.requestScrollToItem(0)
        onFilter(value)
    }
    Scaffold(
        topBar = { ToolBarComponent(stringResource(R.string.notifications), onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            permission()
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenHorizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { selectFilter(false) },
                        label = { Text(stringResource(R.string.all), style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { selectFilter(true) },
                        label = {
                            Text(
                                if (unreadCount > 0) stringResource(R.string.notifications_unread_count, unreadCount)
                                else stringResource(R.string.notifications_unread_filter),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
                TextButton(
                    onClick = onMarkAll,
                    enabled = !readState.markingAll && readState.pendingIds.isEmpty() &&
                        (unreadCount > 0 || state.items.any { it.unread })
                ) {
                    if (readState.markingAll) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.notifications_mark_all), style = MaterialTheme.typography.labelMedium)
                }
            }
            PullToRefreshBox(
                isRefreshing = state.hasLoaded && state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = screenListPadding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(HistoryItemSpacing)
                ) {
                    val error = state.error
                    when {
                        error != null -> item("error") {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(ErrorMessageProvider.get(error)), color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = onRefresh) { Text(stringResource(R.string.retry)) }
                            }
                        }
                        !state.hasLoaded -> items(4) { SkeletonCard(height = 100.dp) }
                        visibleItems.isEmpty() && !state.isLoading -> item("empty") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.NotificationsNone, null, Modifier.size(36.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    stringResource(if (unreadOnly) R.string.notifications_empty_unread else R.string.notifications_empty),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                    items(visibleItems, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            busy = readState.markingAll || item.id in readState.pendingIds,
                            onClick = { onOpen(item) }
                        )
                    }
                    loadMoreFooter(
                        hasNext = state.hasNext && !state.isLoading && error == null,
                        isLoading = state.isLoadingMore,
                        error = state.loadMoreError,
                        onLoadMore = onLoadMore,
                        autoLoad = true
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(item: AppNotification, busy: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isPayment = item.opensBalance
    val isResult = item.resultId != null
    val date = remember(item.createdAt) { item.createdAt.toDisplayDateTime() }
    val unreadLabel = stringResource(R.string.notifications_unread_filter)
    Surface(
        onClick = onClick,
        enabled = !busy && (item.unread || isPayment || isResult),
        modifier = Modifier.fillMaxWidth().semantics { if (item.unread) stateDescription = unreadLabel },
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        border = cardBorder()
    ) {
        Row(Modifier.padding(CardPadding), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(40.dp).background(
                    if (item.unread) colors.primaryContainer else colors.surfaceContainer,
                    CircleShape
                ),
                contentAlignment = Alignment.Center
            ) {
                if (isPayment) {
                    Image(painterResource(R.drawable.credit), null, Modifier.size(24.dp))
                } else {
                    Icon(
                        if (isResult) Icons.Default.Description else Icons.Default.NotificationsNone,
                        null, Modifier.size(22.dp),
                        tint = if (item.unread) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        item.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (item.unread) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (item.unread) Box(Modifier.size(8.dp).background(colors.primary, CircleShape))
                }
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(date, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    if (isPayment || isResult) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Preview(name = "Notifications · Light", widthDp = 393, heightDp = 800, showSystemUi = true)
@Preview(name = "Notifications · Dark", widthDp = 393, heightDp = 800, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotificationBodyPreview() {
    val items = listOf(
        AppNotification("1", "Thanh toán thành công", "Bạn đã được cộng 120 điểm vào tài khoản.",
            "2026-12-16T08:23:00Z", true, NotificationRefType.PAYMENT, "payment"),
        AppNotification("2", "Đã có kết quả thi thử", "Xem điểm và nhận xét cho bài thi của bạn.",
            "2026-12-15T09:00:00Z", true, NotificationRefType.MOCK_TEST, "session"),
        AppNotification("3", "Thanh toán thành công", "Bạn đã được cộng 50 điểm vào tài khoản.",
            "2026-12-12T05:20:00Z", false, NotificationRefType.PAYMENT, "payment-2")
    )
    SpeproveTheme {
        NotificationBody(
            state = PagedListState(items = items, filter = false, hasLoaded = true, total = items.size),
            unreadCount = 2
        )
    }
}
