package com.example.speprove.presentation.common.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.PathColors
import com.example.speprove.presentation.ui.theme.extendedColors

enum class Scene { OPEN, HILLS, ROAD }

private class Ridge(val left: Float, val dip: Float, val rise: Float, val right: Float)

private val Ridges = listOf(
    Ridge(0.42f, 0.28f, 0.50f, 0.30f),
    Ridge(0.66f, 0.48f, 0.78f, 0.54f),
    Ridge(0.86f, 0.72f, 0.96f, 0.78f)
)

private fun CacheDrawScope.land(ridge: Ridge, top: Float = 0f): Path {
    val height = size.height - top
    return Path().apply {
        moveTo(0f, top + height * ridge.left)
        cubicTo(
            size.width * 0.3f, top + height * ridge.dip,
            size.width * 0.62f, top + height * ridge.rise,
            size.width, top + height * ridge.right
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
}

@Composable
fun Modifier.scenery(scene: Scene = Scene.HILLS, blend: Boolean = true): Modifier {
    val palette = MaterialTheme.extendedColors.path
    val ground = MaterialTheme.colorScheme.background
    return drawWithCache {
        val hills = Ridges.map { land(it) }
        val edge = 22.dp.toPx().coerceAtMost(size.height * 0.2f)
        val page = Path().apply {
            moveTo(0f, size.height - edge * 0.5f)
            cubicTo(
                size.width * 0.3f, size.height - edge * 1.4f,
                size.width * 0.65f, size.height + edge * 0.3f,
                size.width, size.height - edge
            )
            lineTo(size.width, size.height + 1f)
            lineTo(0f, size.height + 1f)
            close()
        }
        onDrawBehind {
            clipRect {
                drawRect(palette.mint)
                drawPath(hills[0], palette.hillFar)
                drawPath(hills[1], palette.hillMiddle)
                drawPath(hills[2], palette.hillNear)
                when (scene) {
                    Scene.OPEN -> Unit
                    Scene.HILLS -> drawGrove(palette)
                    Scene.ROAD -> {
                        drawGrove(palette)
                        drawRoad(size.height * 0.78f, palette)
                    }
                }
                if (blend) drawPath(page, ground)
            }
        }
    }
}

@Composable
fun Modifier.valley(skyShare: Float = 0.45f): Modifier {
    val palette = MaterialTheme.extendedColors.path
    return drawWithCache {
        val top = size.height * skyShare
        val hills = Ridges.map { land(it, top) }
        onDrawBehind {
            drawRect(palette.mint)
            drawPath(hills[0], palette.hillFar)
            drawPath(hills[1], palette.hillMiddle)
            drawPath(hills[2], palette.hillNear)
            val ground = size.height - top
            drawTree(Offset(size.width * 0.12f, top + ground * 0.5f), 18.dp.toPx(), palette, 1)
            drawTree(Offset(size.width * 0.88f, top + ground * 0.42f), 21.dp.toPx(), palette, 0)
            drawTree(Offset(size.width * 0.79f, top + ground * 0.48f), 13.dp.toPx(), palette, 2)
        }
    }
}

@Composable
fun Modifier.onRoad(): Modifier {
    val palette = MaterialTheme.extendedColors.path
    return drawWithCache { onDrawBehind { drawRoad(size.height / 2, palette, halfDone = true) } }
}

private fun DrawScope.drawGrove(palette: PathColors) {
    val radius = (size.height * 0.1f).coerceIn(7.dp.toPx(), 16.dp.toPx())
    drawTree(Offset(size.width - radius * 2.2f, size.height * 0.5f), radius, palette, 0)
    drawTree(Offset(size.width - radius * 4.2f, size.height * 0.58f), radius * 0.72f, palette, 2)
}

internal fun DrawScope.drawTree(at: Offset, radius: Float, palette: PathColors, index: Int) {
    val trunk = radius * 0.26f
    drawRect(palette.trunk, Offset(at.x - trunk / 2, at.y), Size(trunk, radius * 1.9f))
    drawCircle(palette.trees[index % palette.trees.size], radius, at)
}

private fun DrawScope.drawRoad(y: Float, palette: PathColors, halfDone: Boolean = false) {
    val bend = 14.dp.toPx()
    fun road(end: Float) = Path().apply {
        moveTo(-bend, y + bend)
        cubicTo(size.width * 0.15f, y - bend, size.width * 0.3f, y, size.width / 2, y)
        if (end > 0.5f) cubicTo(size.width * 0.7f, y, size.width * 0.85f, y - bend * 1.6f, size.width + bend, y + bend)
    }
    val wide = Stroke(26.dp.toPx(), cap = StrokeCap.Round)
    drawPath(road(1f), palette.road, style = wide)
    drawPath(
        road(1f),
        palette.roadDash,
        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(11.dp.toPx(), 11.dp.toPx())))
    )
    if (halfDone) drawPath(road(0.5f), palette.roadDone, style = wide)
}
