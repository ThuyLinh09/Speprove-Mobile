package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.StopState
import com.example.speprove.presentation.common.components.drawTree
import com.example.speprove.presentation.ui.theme.extendedColors

internal data class RoadMark(
    val state: StopState,
    val label: String,
    val title: String,
    val caption: String? = null,
    val reward: Int = 0,
    val usesIcon: Boolean = true,
    val isGoal: Boolean = false,
    val isSelected: Boolean = false,
    val onSelect: (() -> Unit)? = null
)

internal data class RoadEnd(val icon: ImageVector, val label: String, val reward: Int = 0)

private const val ROAD_WIDTH = 390f
private const val LEFT_STOP = 150f
private const val RIGHT_STOP = 250f
private const val ROAD_TOP = 52f
private const val ROAD_BOTTOM = 84f
private const val HILLS_HEIGHT = 636f

private const val CURRENT_STOP_POSITION = 0.62f

private class RoadShape(count: Int, gap: Float, hasEnd: Boolean, minHeight: Float) {
    private val length = gap * (if (hasEnd) count else count - 1)
    private val margin = ((minHeight - ROAD_TOP - length - ROAD_BOTTOM) / 2).coerceAtLeast(0f)
    private val endY = ROAD_TOP + margin
    private val firstY = endY + length
    val height = firstY + ROAD_BOTTOM + margin
    val start = Offset(200f, height + 20f)
    val stops = List(count) { Offset(if (it % 2 == 0) LEFT_STOP else RIGHT_STOP, firstY - gap * it) }
    val end = if (hasEnd) Offset(200f, endY) else null

    fun line(points: List<Offset>) = Path().apply {
        moveTo(start.x, start.y)
        points.fold(start) { from, to ->
            val middle = (from.y + to.y) / 2
            cubicTo(from.x, middle, to.x, middle, to.x, to.y)
            to
        }
    }
}

@Composable
internal fun PathRoad(
    marks: List<RoadMark>,
    end: RoadEnd? = null,
    isJourney: Boolean = false
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val palette = MaterialTheme.extendedColors.path
    val viewport = maxHeight
    val shape = remember(marks.size, end != null, isJourney, viewport) {
        RoadShape(marks.size, if (isJourney) 104f else 74f, end != null, viewport.value)
    }
    val next = marks.indexOfFirst { it.state == StopState.NEXT }
    val lastDone = marks.indexOfLast { it.state == StopState.DONE }
    val position = if (!isJourney && next >= 0) next else lastDone
    val hills = remember {
        listOf(
            "M0 60 C 90 20 200 44 270 30 S 360 10 390 20 V636 H0Z",
            "M0 210 C 110 170 250 220 390 180 V636 H0Z",
            "M0 400 C 130 360 260 420 390 380 V636 H0Z"
        ).map { PathParser().parsePathString(it).toPath() }
    }
    val whole = remember(shape) { shape.line(shape.stops + listOfNotNull(shape.end)) }
    val done = remember(shape, position) { shape.line(shape.stops.take(position + 1)) }

    val screenDensity = LocalDensity.current
    val scroll = remember(marks.size, isJourney, position) {
        val currentY = shape.stops[position.coerceAtLeast(0)].y.dp
        val top = (currentY - viewport * CURRENT_STOP_POSITION).coerceAtLeast(0.dp)
        ScrollState(with(screenDensity) { top.roundToPx() })
    }
    val shift = (maxWidth - ROAD_WIDTH.dp) / 2
    Box(Modifier.fillMaxSize().verticalScroll(scroll).height(shape.height.dp).clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / ROAD_WIDTH, size.height / HILLS_HEIGHT, pivot = Offset.Zero) {
                drawPath(hills[0], palette.hillFar)
                drawPath(hills[1], palette.hillMiddle)
                drawPath(hills[2], palette.hillNear)
            }
            translate(left = shift.toPx()) {
                scale(density, pivot = Offset.Zero) {
                    shape.stops.forEachIndexed { index, stop ->
                        if (index % 3 != 2) {
                            val side = if (stop.x < ROAD_WIDTH / 2) 338f else 52f
                            drawTree(Offset(side, stop.y - 14f), floatArrayOf(20f, 16f, 18f)[index % 3], palette, index)
                        }
                    }
                    val wide = Stroke(28f, cap = StrokeCap.Round)
                    val dashes = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
                    drawPath(whole, palette.road, style = wide)
                    drawPath(whole, palette.roadDash, style = dashes)
                    if (position >= 0) drawPath(done, palette.roadDone, style = wide)
                }
            }
        }
        marks.forEachIndexed { index, mark ->
            RoadStop(mark, shape.stops[index], shift, isHere = index == position)
        }
        if (end != null && shape.end != null) {
            RoadLabel(shape.end, 52.dp, shift, onLeft = false, end.label, caption = null, end.reward)
            Surface(
                modifier = Modifier.offset(shift + shape.end.x.dp - 26.dp, shape.end.y.dp - 26.dp).size(52.dp),
                shape = CircleShape,
                color = palette.coin,
                contentColor = palette.onCoin
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(end.icon, null, Modifier.size(26.dp)) }
            }
        }
    }
}

@Composable
private fun RoadStop(mark: RoadMark, at: Offset, shift: Dp, isHere: Boolean) {
    val colors = MaterialTheme.colorScheme
    val palette = MaterialTheme.extendedColors.path
    val isDone = mark.state == StopState.DONE
    val isNext = mark.state == StopState.NEXT
    val size = if (isNext && mark.usesIcon) 62.dp else 54.dp
    val left = shift + at.x.dp - size / 2
    val top = at.y.dp - size / 2

    RoadLabel(at, size, shift, onLeft = at.x < ROAD_WIDTH / 2, mark.title, mark.caption, mark.reward)
    if (mark.isSelected) {
        Surface(
            Modifier.offset(left - 5.dp, top - 5.dp).size(size + 10.dp),
            shape = CircleShape,
            color = colors.primary.copy(alpha = 0.3f)
        ) {}
    }
    val container = when {
        isDone -> colors.primary
        mark.isGoal -> palette.coin
        else -> colors.surfaceBright
    }
    val content = when {
        isDone -> colors.onPrimary
        mark.isGoal -> palette.onCoin
        isNext -> colors.primary
        else -> colors.onSurfaceVariant
    }
    val border = BorderStroke(4.dp, when {
        isNext && !mark.isGoal -> colors.primary
        mark.state == StopState.LATER && !mark.isGoal -> palette.roadDash
        else -> colors.surfaceBright
    })
    val description = listOfNotNull(mark.title, mark.caption).joinToString()
    val modifier = Modifier.offset(left, top).size(size)
        .semantics { contentDescription = description }
    val circle: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            when {
                mark.usesIcon && isDone -> Icon(Icons.Rounded.Check, null, Modifier.size(26.dp))
                mark.usesIcon && isNext -> Icon(Icons.Rounded.Mic, null, Modifier.size(28.dp))
                else -> Text(
                    mark.label,
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
    if (mark.onSelect != null) {
        Surface(mark.isSelected, mark.onSelect, modifier, true, CircleShape, container, content, border = border) { circle() }
    } else {
        Surface(modifier, CircleShape, container, content, border = border) { circle() }
    }
    if (isHere) {
        Icon(
            Icons.Rounded.LocationOn,
            contentDescription = stringResource(R.string.path_you_are_here),
            modifier = Modifier.offset(shift + at.x.dp - 20.dp, top - 38.dp).size(40.dp),
            tint = palette.pin
        )
    }
}

@Composable
private fun RoadLabel(at: Offset, size: Dp, shift: Dp, onLeft: Boolean, title: String, caption: String?, reward: Int) {
    val width = 124.dp
    val height = 66.dp
    val x = shift + at.x.dp + if (onLeft) -(size / 2 + 10.dp + width) else size / 2 + 10.dp
    Box(
        Modifier.offset(x, at.y.dp - height / 2).width(width).height(height),
        contentAlignment = if (onLeft) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(horizontalAlignment = if (onLeft) Alignment.End else Alignment.Start) {
            val align = if (onLeft) TextAlign.End else TextAlign.Start
            if (title.isNotEmpty()) {
                Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = align)
            }
            if (caption != null) {
                Text(
                    caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.extendedColors.path.leaf,
                    textAlign = align,
                    maxLines = 1
                )
            }
            if (reward > 0) CreditAmount(reward, signed = true, style = MaterialTheme.typography.labelSmall)
        }
    }
}
