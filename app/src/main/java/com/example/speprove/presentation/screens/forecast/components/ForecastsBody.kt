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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.data.local.PracticeBookmark
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.models.forecast.ForecastOrder
import com.example.speprove.domain.models.forecast.ForecastSize
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState
import com.example.speprove.presentation.common.components.NodeIcon
import com.example.speprove.presentation.common.components.TabHero
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.loadMoreFooter
import com.example.speprove.presentation.common.components.ListStateMessage
import com.example.speprove.presentation.common.components.SkeletonCard
import com.example.speprove.presentation.common.navigation.MainTabBottomPadding
import com.example.speprove.presentation.common.pagination.PagedListState
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.SpeproveTheme

private const val LIBRARY_INDEX = 1

@Composable
fun ForecastsBody(
    state: PagedListState<Forecast, ForecastFilter>,
    onForecastClick: (Forecast) -> Unit,
    bookmark: PracticeBookmark? = null,
    onResumePractice: (PracticeBookmark) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onFilterChange: (ForecastFilter) -> Unit = {},
    onRetry: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    sizes: Map<String, ForecastSize> = emptyMap(),
    onForecastShown: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var searching by rememberSaveable { mutableStateOf(state.search.isNotEmpty()) }
    var previousSearch by rememberSaveable { mutableStateOf(state.search) }
    var previousFilter by remember { mutableStateOf(state.filter) }

    fun closeSearch() {
        searching = false
        onSearch("")
    }

    BackHandler(enabled = searching, onBack = ::closeSearch)
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    LaunchedEffect(state.search, state.filter) {
        if (state.search != previousSearch || state.filter != previousFilter) {
            if (listState.firstVisibleItemIndex >= LIBRARY_INDEX) listState.scrollToItem(LIBRARY_INDEX, -statusBar)
            previousSearch = state.search
            previousFilter = state.filter
        }
    }
    Box(
        Modifier.fillMaxSize().background(colors.background)
            .pointerInput(searching, focusManager, keyboardController) {
                if (searching) {
                    detectTapGestures(onTap = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    })
                }
            }
    ) {
        val sides = Modifier.padding(horizontal = ScreenHorizontalPadding)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = MainTabBottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                TabHero(stringResource(R.string.forecast_collection), stringResource(R.string.forecast_subtitle)) {
                    if (bookmark != null) ResumePracticeCard(bookmark, onClick = { onResumePractice(bookmark) })
                }
            }
            item(key = "library") {
                Column(sides) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(if (searching) R.string.forecast_library_short else R.string.forecast_library),
                            modifier = (if (searching) Modifier else Modifier.weight(0.6f)).semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(Modifier.weight(0.4f), contentAlignment = Alignment.CenterEnd) {
                            ForecastSearchPill(
                                expanded = searching,
                                query = state.search,
                                onQueryChange = onSearch,
                                onExpand = { searching = true },
                                onClose = ::closeSearch
                            )
                        }
                    }
                    ForecastFilters(state.filter, onFilterChange)
                }
            }
            if (state.items.isEmpty() &&
                (state.isLoading || state.requestState == UiRequestState.Idle)
            ) {
                items(4, key = { "skeleton-$it" }) {
                    SkeletonCard(sides, height = 168.dp, showLeading = false)
                }
            }
            val error = state.error
            if (error != null) {
                item(key = "error") {
                    ListStateMessage(
                        message = stringResource(ErrorMessageProvider.get(error)),
                        actionLabel = stringResource(R.string.retry),
                        onAction = onRetry,
                        isError = true
                    )
                }
            }
            if (state.requestState == UiRequestState.Success && state.items.isEmpty()) {
                item(key = "empty") {
                    ListStateMessage(
                        message = stringResource(
                            if (state.search.isBlank() && state.filter.year == null) R.string.forecast_empty
                            else R.string.forecast_search_empty
                        ),
                        actionLabel = if (state.search.isNotEmpty()) stringResource(R.string.clear_search) else null,
                        onAction = { onSearch("") }
                    )
                }
            }
            items(state.items, key = { "forecast-${it.id}" }) { forecast ->
                LaunchedEffect(forecast.id) { onForecastShown(forecast.id) }
                ForecastItem(forecast, sizes[forecast.id], onClick = { onForecastClick(forecast) }, sides)
            }
            if (state.requestState == UiRequestState.Success) {
                loadMoreFooter(
                    hasNext = state.hasNext,
                    isLoading = state.isLoadingMore,
                    error = state.loadMoreError,
                    onLoadMore = onLoadMore,
                    key = "pagination",
                    autoLoad = true
                )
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
        Box(
            Modifier.matchParentSize().padding(vertical = 2.dp)
                .background(colors.surfaceBright, shape).border(cardBorder(), shape)
        )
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
private fun ResumePracticeCard(bookmark: PracticeBookmark, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        contentColor = colors.onSurface,
        border = cardBorder()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NodeIcon(Icons.Default.Mic, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.forecast_resume_part, bookmark.part),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
                Text(
                    bookmark.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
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
    var filter by remember { mutableStateOf(ForecastFilter()) }
    val forecasts = listOf(
        Forecast("1", "Forecast quý 3 năm 2026", null, 3, 2026, validFrom = "2026-09-01", validTo = "2026-12-31"),
        Forecast("2", "Forecast quý 2 năm 2026", null, 2, 2026, validFrom = "2026-05-01", validTo = "2026-08-31")
    )
    SpeproveTheme {
        Surface {
            Column {
                ForecastsBody(
                    bookmark = bookmark,
                    sizes = mapOf("1" to ForecastSize(35, 61)),
                    state = PagedListState(
                        filter = filter,
                        hasLoaded = true,
                        search = query,
                        items = forecasts.filter {
                            it.name.contains(query, ignoreCase = true) && (filter.year == null || filter.year == 2026)
                        }.let { if (filter.order == ForecastOrder.OLDEST) it.reversed() else it }
                    ),
                    onSearch = { query = it },
                    onFilterChange = { filter = it },
                    onForecastClick = {}
                )
            }
        }
    }
}
