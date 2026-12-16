package com.example.speprove.presentation.screens.voiceRoomDetail.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.speprove.presentation.ui.theme.BottomSheetShape

internal const val RoomPreviewFraction = 0.35f

private enum class PanelPosition { Full, Partial, Hidden }

@Composable
internal fun VoiceRoomSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val preview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val height = constraints.maxHeight.toFloat()
        if (height <= 0) return@BoxWithConstraints
        val partialTop = height * RoomPreviewFraction
        val anchors = remember(height) {
            DraggableAnchors {
                PanelPosition.Full at 0f
                PanelPosition.Partial at partialTop
                PanelPosition.Hidden at height
            }
        }
        val drag = remember {
            AnchoredDraggableState(if (preview) PanelPosition.Partial else PanelPosition.Hidden, anchors)
        }
        SideEffect { drag.updateAnchors(anchors, drag.targetValue) }
        LaunchedEffect(drag) {
            if (!preview) drag.animateTo(PanelPosition.Partial, tween(230))
        }
        LaunchedEffect(drag) {
            snapshotFlow { drag.settledValue }.first { it != PanelPosition.Hidden }
            snapshotFlow { drag.settledValue }.first { it == PanelPosition.Hidden }
            dismiss()
        }
        LaunchedEffect(keyboardVisible) {
            if (keyboardVisible) drag.animateTo(PanelPosition.Full)
        }
        val close: () -> Unit = {
            if (drag.settledValue == PanelPosition.Hidden) dismiss()
            else scope.launch { drag.animateTo(PanelPosition.Hidden, tween(180)) }
        }
        BackHandler(onBack = close)
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.20f))
            .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.close),
                onClick = close))
        Surface(
            modifier = Modifier.fillMaxWidth().layout { measurable, bounds ->
                // Keep the composer above the call controls, even at the intermediate height.
                val top = drag.requireOffset().roundToInt().coerceIn(0, bounds.maxHeight)
                val panelHeight = bounds.maxHeight - minOf(top, partialTop.roundToInt())
                val panel = measurable.measure(bounds.copy(minHeight = panelHeight, maxHeight = panelHeight))
                layout(panel.width, bounds.maxHeight) { panel.placeRelative(0, top) }
            },
            color = MaterialTheme.colorScheme.background,
            shape = BottomSheetShape,
            shadowElevation = 6.dp
        ) {
            Column {
                val full = drag.settledValue == PanelPosition.Full
                Column(Modifier.fillMaxWidth().anchoredDraggable(drag, Orientation.Vertical,
                    enabled = drag.settledValue != PanelPosition.Hidden),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.padding(top = 8.dp).size(36.dp, 4.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            scope.launch { drag.animateTo(if (full) PanelPosition.Partial else PanelPosition.Full) }
                        }) {
                            Icon(if (full) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                stringResource(if (full) R.string.voice_room_sheet_collapse else R.string.voice_room_sheet_expand))
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(title, style = MaterialTheme.typography.titleLarge)
                        }
                        IconButton(onClick = close) { Icon(Icons.Default.Close, stringResource(R.string.close)) }
                    }
                }
                content()
            }
        }
    }
}
