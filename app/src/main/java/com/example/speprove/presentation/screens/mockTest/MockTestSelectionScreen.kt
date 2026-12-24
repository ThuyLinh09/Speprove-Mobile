package com.example.speprove.presentation.screens.mockTest

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.example.speprove.presentation.common.components.AppButton
import com.example.speprove.presentation.common.components.AppCard
import com.example.speprove.presentation.common.components.RoundIconButton
import com.example.speprove.presentation.common.components.TabHero
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.config.getMockTestModeInfo
import com.example.speprove.presentation.common.config.mockTestModeConfigs
import com.example.speprove.presentation.common.models.MockTestModeInfo
import com.example.speprove.presentation.common.navigation.AppDestinations
import com.example.speprove.presentation.common.navigation.BottomNavigationBar
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.common.components.CreditCost
import com.example.speprove.presentation.common.components.PricingStatus
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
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
    val costs = pricing.prices?.mock.orEmpty()
    val (full, parts) = mockTestModeConfigs.partition { it.type == SpeakingSessionType.FULL_TEST }
    val sides = Modifier.padding(horizontal = ScreenHorizontalPadding)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = MainTabBottomPadding)
    ) {
        item {
            TabHero(
                stringResource(R.string.mock_selection_title),
                stringResource(R.string.mock_selection_subtitle),
                actions = {
                    RoundIconButton(Icons.Default.History, stringResource(R.string.mock_selection_history), onHistory)
                }
            ) {
                full.forEach { info -> FullTestCard(info, costs[info.type]) { onPartClick(info.type) } }
            }
        }
        if (!pricing.loading && mockTestModeConfigs.any { it.type !in costs }) {
            item { Box(sides.padding(bottom = 12.dp)) { PricingStatus(pricing.loading, onRetryPricing) } }
        }
        if (recent != null) {
            item { Box(sides.padding(bottom = 16.dp)) { RecentSessionRow(recent, onRecentClick) } }
        }
        item {
            Text(
                stringResource(R.string.mock_selection_stages),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = sides.padding(bottom = 12.dp).semantics { heading() }
            )
        }
        itemsIndexed(parts, key = { _, info -> info.type }) { index, info ->
            StageRow(info, index + 1, isLast = index == parts.lastIndex, costs[info.type], sides) { onPartClick(info.type) }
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
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer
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
                    Text(status, style = MaterialTheme.typography.labelSmall)
                    Text(
                        info.partLabel,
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
private fun FullTestCard(info: MockTestModeInfo, cost: Int?, onClick: () -> Unit) {
    AppCard(spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(info.partLabel, style = MaterialTheme.typography.titleMedium)
                MockTestDetails(info)
            }
            StageCost(cost)
        }
        AppButton(stringResource(R.string.mock_selection_start), onClick, enabled = true)
    }
}

@Composable
private fun StageRow(
    info: MockTestModeInfo,
    number: Int,
    isLast: Boolean,
    cost: Int?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val road = MaterialTheme.extendedColors.path.hillNear
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.width(48.dp).fillMaxHeight().drawBehind {
                val middle = size.width / 2
                val from = if (number == 1) size.height / 2 else 0f
                val to = if (isLast) size.height / 2 else size.height
                drawLine(road, Offset(middle, from), Offset(middle, to), 10.dp.toPx())
            },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                Modifier.size(48.dp),
                shape = CircleShape,
                color = colors.surfaceBright,
                contentColor = colors.primary,
                border = BorderStroke(3.dp, colors.primary)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(number.toString(), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else 12.dp),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceBright,
            contentColor = colors.onSurface,
            border = cardBorder()
        ) {
            Row(
                Modifier.padding(horizontal = CardPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(info.partLabel, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text(info.title, style = MaterialTheme.typography.titleSmall)
                    MockTestDetails(info)
                }
                StageCost(cost)
            }
        }
    }
}

@Composable
private fun StageCost(cost: Int?) {
    Box(Modifier.widthIn(min = 56.dp), contentAlignment = Alignment.CenterEnd) {
        if (cost != null) CreditCost(cost) else Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MockTestDetails(info: MockTestModeInfo) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MockTestDetail(Icons.Default.Schedule, stringResource(R.string.mock_selection_duration, info.durationMinutes))
        MockTestDetail(Icons.Default.Description, stringResource(R.string.mock_selection_questions, info.questionCount))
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
        MockTestSelectionBody(
            recent = recent,
            pricing = PricingUiState(Pricing(emptyMap(), SpeakingSessionType.entries.associateWith { 42 })),
            onRetryPricing = {},
            onPartClick = {}, onHistory = {}, onRecentClick = {}
        )
        BottomNavigationBar(currentRoute = AppDestinations.MOCK_TEST.route, onSelect = {})
    }
}
