package com.example.speprove.presentation.screens.mockTest

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.credit.Pricing
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.presentation.common.PricingUiState
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.config.mockTestModeConfigs
import com.example.speprove.presentation.common.models.MockTestModeInfo
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.common.components.CreditCost
import com.example.speprove.presentation.common.components.PricingStatus
import com.example.speprove.presentation.screens.main.MainTopBar
import com.example.speprove.presentation.ui.theme.screenListPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
fun MockTestSelectionScreen(
    onPartClick: (SpeakingSessionType) -> Unit,
    onHistory: () -> Unit,
    onResume: (String, SpeakingSessionType) -> Unit,
    onResult: (String) -> Unit,
    viewModel: MockTestSelectionVM = hiltViewModel(),
    isGuest: Boolean = false
) {
    LifecycleResumeEffect(viewModel, isGuest) {
        viewModel.pricing.load()
        val cleanup = if (isGuest) null else viewModel.cleanUpSubmittedRecordings()
        onPauseOrDispose { cleanup?.cancel() }
    }
    val recent = if (isGuest) null else {
        viewModel.recentSession.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED).value
    }
    val pricing = viewModel.pricing.state.collectAsStateWithLifecycle().value
    MockTestSelectionBody(recent, pricing, viewModel.pricing::load, onPartClick, onHistory) { session ->
        when (session.action) {
            SessionAction.Resume -> onResume(session.id, session.mode)
            SessionAction.Result -> onResult(session.id)
            SessionAction.Processing -> Unit
        }
    }
}

@Composable
private fun MockTestSelectionBody(
    recent: RecentMockTest?,
    pricing: PricingUiState,
    onRetryPricing: () -> Unit,
    onPartClick: (SpeakingSessionType) -> Unit,
    onHistory: () -> Unit,
    onRecentClick: (RecentMockTest) -> Unit
) {
    val typography = MaterialTheme.typography
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = screenListPadding(bottom = MainTabBottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.mock_selection_title),
                    style = typography.headlineSmall,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                TextButton(onClick = onHistory) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.mock_selection_history), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        if (recent != null) {
            item { RecentSessionRow(recent, onRecentClick) }
            item {
                Text(
                    stringResource(R.string.mock_selection_choose),
                    style = typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() }
                )
            }
        }
        val costs = pricing.prices?.mock.orEmpty()
        if (mockTestModeConfigs.any { it.type !in costs }) {
            item { PricingStatus(pricing.loading, onRetryPricing) }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mockTestModeConfigs.forEach { info ->
                    MockTestCard(info, costs[info.type]) { onPartClick(info.type) }
                }
            }
        }
    }
}

@Composable
private fun RecentSessionRow(session: RecentMockTest, onClick: (RecentMockTest) -> Unit) {
    val info = getMockTestModeInfo(session.mode)
    val mode = info.partLabel
    val status = when (session.action) {
        SessionAction.Resume -> stringResource(R.string.mock_selection_unfinished)
        SessionAction.Processing -> stringResource(R.string.mock_test_history_processing)
        SessionAction.Result -> session.band?.let { stringResource(R.string.mock_selection_band, it.toString()) }
            ?: stringResource(R.string.mock_test_history_completed)
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = lerp(colors.surfaceBright, colors.primary, 0.12f),
        contentColor = colors.onSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (session.action == SessionAction.Resume) {
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(status, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text(
                        stringResource(R.string.mock_selection_part_name, info.partLabel, info.title),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            } else {
                Text(
                    stringResource(R.string.mock_selection_session_status, mode, status),
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (session.action != SessionAction.Processing) {
                Button(
                    onClick = { onClick(session) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(stringResource(if (session.action == SessionAction.Resume) R.string.mock_selection_continue
                        else R.string.mock_selection_result))
                }
            }
        }
    }
}

@Composable
private fun MockTestCard(
    info: MockTestModeInfo,
    cost: Int?,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.extendedColors
    val typography = MaterialTheme.typography
    val accent = when (info.type) {
        SpeakingSessionType.FULL_TEST -> palette.mockFullTestAccent
        SpeakingSessionType.MOCK_PART_1 -> palette.accentBlue
        SpeakingSessionType.MOCK_PART_2 -> palette.accentIndigo
        SpeakingSessionType.MOCK_PART_3 -> palette.accentViolet
    }
    val strip = if (info.type == SpeakingSessionType.FULL_TEST) Brush.verticalGradient(
        listOf(palette.mockFullTestStripStart, accent, palette.mockFullTestStripEnd)
    ) else SolidColor(accent)
    Surface(
        onClick = onClick,
        enabled = cost != null,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceBright,
        contentColor = colors.onSurface
    ) {
        Row(
            modifier = Modifier.drawBehind {
                val stripWidth = 5.dp.toPx()
                val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - stripWidth
                drawRect(strip, topLeft = Offset(left, 0f), size = Size(stripWidth, size.height))
            }.padding(start = 17.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    info.partLabel.uppercase(),
                    style = typography.labelSmall,
                    color = lerp(accent, colors.onSurface, 0.45f),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(info.title, style = typography.titleSmall)
                Text(stringResource(info.descriptionRes), style = typography.bodySmall, color = colors.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MockTestDetail(Icons.Default.Schedule, stringResource(R.string.mock_selection_duration, info.durationMinutes))
                        MockTestDetail(Icons.Default.Description, stringResource(R.string.mock_selection_questions, info.questionCount))
                    }
                    Box(modifier = Modifier.widthIn(min = 56.dp)) {
                        if (cost != null) CreditCost(cost) else Text("—")
                    }
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = lerp(accent, colors.onSurface, 0.25f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MockTestDetail(icon: ImageVector, text: String) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Preview(name = "Full screen · Light", group = "Mock tests", widthDp = 393, heightDp = 1080, showSystemUi = true)
@Composable
private fun MockTestSelectionScreenPreview() {
    MockTestPreviewLayout(RecentMockTest("preview", SpeakingSessionType.MOCK_PART_2, SessionAction.Resume))
}

@Preview(name = "Full screen · Dark", group = "Mock tests", widthDp = 393, heightDp = 780, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MockTestSelectionDarkPreview() {
    MockTestPreviewLayout(null)
}

@Preview(name = "Full screen · Narrow", group = "Mock tests", widthDp = 320, heightDp = 1000, showSystemUi = true, fontScale = 1.2f)
@Composable
private fun MockTestSelectionNarrowPreview() {
    MockTestPreviewLayout(RecentMockTest("preview", SpeakingSessionType.FULL_TEST, SessionAction.Result, 6.5))
}

@Composable
private fun MockTestPreviewLayout(recent: RecentMockTest?) {
    SpeproveTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            topBar = { MainTopBar() }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                MockTestSelectionBody(
                    recent = recent,
                    pricing = PricingUiState(Pricing(emptyMap(), SpeakingSessionType.entries.associateWith { 42 })),
                    onRetryPricing = {},
                    onPartClick = {}, onHistory = {}, onRecentClick = {}
                )
                BottomNavigationBar(currentRoute = AppDestinations.MOCK_TEST.route, onSelect = {})
            }
        }
    }
}
