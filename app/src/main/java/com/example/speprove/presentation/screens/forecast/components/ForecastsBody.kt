package com.example.speprove.presentation.screens.forecast.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.local.PracticeBookmark
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.AutoLoadMoreFooter
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.screens.forecast.ForecastsUiState
import com.example.speprove.presentation.screens.main.MainTopBar
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun ForecastsBody(
    state: ForecastsUiState,
    onForecastClick: (Forecast) -> Unit,
    bookmark: PracticeBookmark? = null,
    onResumePractice: (PracticeBookmark) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var searching by rememberSaveable { mutableStateOf(state.search.isNotEmpty()) }
    var previousSearch by rememberSaveable { mutableStateOf(state.search) }

    fun closeSearch() {
        searching = false
        onSearch("")
    }

    BackHandler(enabled = searching, onBack = ::closeSearch)
    LaunchedEffect(state.search) {
        if (state.search != previousSearch) {
            val headerIndex = if (bookmark != null) 1 else 0
            if (listState.firstVisibleItemIndex > headerIndex) listState.scrollToItem(headerIndex)
            previousSearch = state.search
        }
    }
    Column(
        Modifier.fillMaxSize().background(colors.surface)
            .pointerInput(searching, focusManager, keyboardController) {
                if (searching) {
                    detectTapGestures(onTap = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    })
                }
            }
            .padding(horizontal = ScreenHorizontalPadding)
    ) {
        Text(
            text = stringResource(R.string.forecast_collection),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = MainTabBottomPadding)
        ) {
            if (bookmark != null) {
                item(key = "resume") {
                    ResumePracticeRow(bookmark, onClick = { onResumePractice(bookmark) })
                }
            }
            stickyHeader(key = "library") {
                Row(
                    modifier = Modifier.fillMaxWidth().background(colors.surface)
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(if (searching) R.string.forecast_library_short else R.string.forecast_library),
                        modifier = (if (searching) Modifier else Modifier.weight(0.45f)).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier.weight(0.55f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        ForecastSearchPill(
                            expanded = searching,
                            query = state.search,
                            onQueryChange = onSearch,
                            onExpand = { searching = true },
                            onClose = ::closeSearch
                        )
                    }
                }
            }
            if (state.forecasts.isEmpty() &&
                (state.forecastState == UiRequestState.Loading || state.forecastState == UiRequestState.Idle)
            ) {
                items(4, key = { "skeleton-$it" }) {
                    SkeletonCard(modifier = Modifier.padding(vertical = 4.dp), height = 100.dp)
                }
            }
            val error = state.forecastState as? UiRequestState.Error
            if (error != null) {
                item(key = "error") {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error.exception)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRetry,
                        isError = true
                    )
                }
            }
            if (state.forecastState == UiRequestState.Success && state.forecasts.isEmpty()) {
                item(key = "empty") {
                    ListStateMessage(
                        message = stringResource(if (state.search.isBlank()) R.string.forecast_empty else R.string.forecast_search_empty),
                        actionLabel = if (state.search.isNotEmpty()) stringResource(R.string.clear_search) else null,
                        onAction = { onSearch("") }
                    )
                }
            }
            itemsIndexed(state.forecasts, key = { _, forecast -> "forecast-${forecast.id}" }) { index, forecast ->
                val topRadius = if (index == 0) 16.dp else 0.dp
                val bottomRadius = if (index == state.forecasts.lastIndex) 16.dp else 0.dp
                Box(
                    Modifier.padding(top = if (index == 0) 0.dp else 2.dp)
                        .clip(RoundedCornerShape(topRadius, topRadius, bottomRadius, bottomRadius))
                        .background(colors.surfaceBright)
                ) {
                    ForecastItem(forecast, onClick = { onForecastClick(forecast) })
                }
            }
            if (state.forecastState == UiRequestState.Success &&
                (state.hasNext || state.loadingMore || state.loadMoreError != null)
            ) {
                item(key = "pagination") {
                    AutoLoadMoreFooter(
                        hasNext = state.hasNext,
                        isLoading = state.loadingMore,
                        errorMessage = state.loadMoreError?.let { stringResource(ErrorMessageProvider.get(it)) },
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastSearchPill(
    expanded: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val label = stringResource(R.string.search)
    val textStyle = MaterialTheme.typography.bodySmall
    Box(
        modifier = Modifier.clip(shape)
            .then(if (expanded) Modifier else Modifier.clickable(role = Role.Button, onClick = onExpand))
            .animateContentSize(animationSpec = tween(180), alignment = Alignment.CenterEnd)
    ) {
        Box(Modifier.matchParentSize().padding(vertical = 4.dp).border(1.dp, colors.primary, shape))
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(start = 12.dp, end = if (expanded) 0.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            if (expanded) {
                val focus = remember { FocusRequester() }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = label },
                    singleLine = true,
                    textStyle = textStyle.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    decorationBox = { input ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text(label, style = textStyle, color = colors.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            input()
                        }
                    }
                )
                IconButton(onClick = { if (query.isEmpty()) onClose() else onQueryChange("") }) {
                    Icon(Icons.Default.Close,
                        contentDescription = stringResource(if (query.isEmpty()) R.string.close else R.string.clear_search),
                        modifier = Modifier.size(18.dp))
                }
                LaunchedEffect(focus) { focus.requestFocus() }
            } else {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = colors.primary)
            }
        }
    }
}

@Composable
private fun ResumePracticeRow(bookmark: PracticeBookmark, onClick: () -> Unit) {
    val label = stringResource(R.string.practice_resume)
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            .clip(MaterialTheme.shapes.large)
            .background(colors.primary.copy(alpha = 0.12f).compositeOver(colors.surface))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = CardPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.forecast_resume_part, bookmark.part),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                bookmark.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Preview(name = "Forecast · Light", widthDp = 393, heightDp = 780)
@Preview(name = "Forecast · Dark", widthDp = 393, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Forecast · Narrow", widthDp = 320, heightDp = 700, fontScale = 1.2f)
@Composable
private fun ForecastsBodyPreview() {
    ForecastLibraryPreview(PracticeBookmark("1", "q7", 1, "What do you enjoy most about your hometown?"))
}

@Preview(name = "Forecast · First visit", widthDp = 393, heightDp = 780)
@Composable
private fun FirstVisitPreview() {
    ForecastLibraryPreview(null)
}

@Composable
@Preview(name = "Forecast · Search", widthDp = 320, heightDp = 700)
private fun ForecastSearchPreview() {
    ForecastLibraryPreview(null, initialQuery = "quý 3")
}

@Composable
private fun ForecastLibraryPreview(bookmark: PracticeBookmark?, initialQuery: String = "") {
    var query by remember { mutableStateOf(initialQuery) }
    val forecasts = listOf(
        Forecast("1", "Forecast quý 3 năm 2026", null),
        Forecast("2", "Forecast quý 2 năm 2026", null)
    )
    SpeproveTheme {
        Surface {
            Column {
                MainTopBar()
                ForecastsBody(
                    bookmark = bookmark,
                    state = ForecastsUiState(
                        forecastState = UiRequestState.Success,
                        search = query,
                        forecasts = forecasts.filter { it.name.contains(query, ignoreCase = true) }
                    ),
                    onSearch = { query = it },
                    onForecastClick = {}
                )
            }
        }
    }
}
