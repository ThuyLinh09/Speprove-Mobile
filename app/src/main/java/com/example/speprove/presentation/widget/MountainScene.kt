package com.example.speprove.presentation.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import com.example.speprove.R

private const val WHITE = 0xFFFFFFFF.toInt()
private const val SCENE_WIDTH = 347f
private const val SCENE_HEIGHT = 229f
private const val MAX_WIDTH_SCALE = 1.15f
private const val MAX_DENSITY = 2.5f
private const val SMALL_SCENE = 0.7f
private const val SMALL_SCENE_DETAIL = 1.4f
private const val CORNER_RADIUS = 24f
private const val TEXT_CLEARANCE = 142f

private const val FAR_MOUNTAINS = "M-10 190L48 128L84 158L140 100L196 160L230 229V260H-10Z"
private const val MOUNTAIN = "M112 229L180 142L203 118L226 78L246 58L262 36L282 66L300 84L322 122L380 210V229Z"
private const val MOUNTAIN_SHADE = "M262 36L282 66L300 84L322 122L380 210V229H262L276 176L258 132L270 92Z"
private const val SNOW = "M262 36L282 66L292 76L280 73L272 84L262 72L252 82L245 71L236 69L246 58Z"
private const val TRAIL = "M150 226C166 210 178 198 196 190C214 182 262 182 284 158C306 134 246 138 222 122C198 106 246 96 256 74"
private const val FLAG = "M263 14C270 10 276 18 286 14V27C276 31 270 23 263 27Z"
private const val GROUND = "M-5 229V206C60 190 130 204 190 212C250 220 310 206 352 214V229Z"
private const val MOON = "M318 46a14 14 0 1 0 12 21 11 11 0 0 1-12-21Z"

private const val SMALL_HEIGHT = 109f
private const val SMALL_MOUNTAIN_SCALE = 0.4f
private const val SMALL_HIKER_INSET = 34f
private const val SMALL_MOUNTAIN = "M112 229L180 142L203 118L226 78L246 58L262 36L282 66L300 84L322 122L380 210V260H90Z"
private const val SMALL_MOUNTAIN_SHADE = "M262 36L282 66L300 84L322 122L380 210V260H262L276 176L258 132L270 92Z"
private const val SMALL_FLAG = "M264 8C274 2 282 14 296 8V26C282 32 274 20 264 26Z"

private const val BASE_POSITION = 0.04f
private const val FIRST_STOP = 0.19f
private const val LAST_STOP = 0.8f

private val stars = listOf(182f to 18f, 206f to 44f, 300f to 22f, 168f to 66f, 334f to 74f, 196f to 84f, 312f to 60f)

private val smallStars = listOf(92f to 10f, 110f to 28f, 60f to 58f, 20f to 62f, 84f to 52f, 104f to 48f)

internal enum class HikerPose { WALK, SIT, CHEER, TENT }

internal enum class HikerPlace { BASE, TRAIL, SUMMIT }

internal data class ClimbState(
    val pose: HikerPose,
    val place: HikerPlace,
    val stops: Int = 0,
    val stopsDone: Int = 0
)

internal class Sun(val x: Float, val y: Float, val radius: Float, val color: Int)

internal enum class SkyTime(
    val skyTop: Int,
    val skyBottom: Int,
    val sun: Sun?,
    val farMountains: Int,
    val mountain: Int,
    val shade: Int,
    val snow: Int,
    val trail: Int,
    val stop: Int,
    val ground: Int,
    val tree: Int,
    val text: Int,
    val note: Int,
    val onButton: Int,
    @param:DrawableRes val button: Int
) {
    DAWN(
        0xFFF7B7A3.toInt(), 0xFFFFF0CF.toInt(), Sun(92f, 134f, 22f, 0xFFFFB84A.toInt()),
        farMountains = 0xFFE9C1B4.toInt(), mountain = 0xFF7A8FA6.toInt(), shade = 0xFF63788F.toInt(),
        snow = 0xFFFFF6EE.toInt(), trail = 0xFFFFF3E8.toInt(), stop = 0xFFB3B9C4.toInt(),
        ground = 0xFF7CC096.toInt(), tree = 0xFF2F7D5B.toInt(), text = 0xFF3F2118.toInt(), note = 0xFF5A3327.toInt(),
        onButton = WHITE, button = R.drawable.widget_button_green
    ),
    DAY(
        0xFF7CCAF2.toInt(), 0xFFE6F7FB.toInt(), Sun(324f, 64f, 17f, 0xFFFFD84D.toInt()),
        farMountains = 0xFFB9DBE6.toInt(), mountain = 0xFF5F8FA3.toInt(), shade = 0xFF4C7789.toInt(),
        snow = WHITE, trail = 0xFFE9F6FA.toInt(), stop = 0xFF9DBCCB.toInt(),
        ground = 0xFF5DBB8A.toInt(), tree = 0xFF1F7A55.toInt(), text = 0xFF0B3140.toInt(), note = 0xFF14404F.toInt(),
        onButton = WHITE, button = R.drawable.widget_button_green
    ),
    DUSK(
        0xFF5B3A78.toInt(), 0xFFFF9B6A.toInt(), Sun(176f, 128f, 30f, 0xFFFFD08A.toInt()),
        farMountains = 0xFFA85F7C.toInt(), mountain = 0xFF6A4468.toInt(), shade = 0xFF523353.toInt(),
        snow = 0xFFFFD9C7.toInt(), trail = 0xFFF3C9BD.toInt(), stop = 0xFF8D6586.toInt(),
        ground = 0xFF3D2B48.toInt(), tree = 0xFF241A33.toInt(), text = WHITE, note = 0xFFFFE9DC.toInt(),
        onButton = 0xFF5B2A4A.toInt(), button = R.drawable.widget_button_white
    ),
    NIGHT(
        0xFF0F1B3D.toInt(), 0xFF2F4A78.toInt(), null,
        farMountains = 0xFF24396A.toInt(), mountain = 0xFF33507F.toInt(), shade = 0xFF283F69.toInt(),
        snow = 0xFFD9E6FF.toInt(), trail = 0xFF8FA9D8.toInt(), stop = 0xFF5C78AB.toInt(),
        ground = 0xFF16283F.toInt(), tree = 0xFF0D1A2C.toInt(), text = WHITE, note = 0xFFCDD8FF.toInt(),
        onButton = 0xFF1C2554.toInt(), button = R.drawable.widget_button_night
    );

    companion object {
        fun at(hour: Int): SkyTime = when (hour) {
            in 5..10 -> DAWN
            in 11..15 -> DAY
            in 16..18 -> DUSK
            else -> NIGHT
        }
    }
}

internal class SceneSize(val width: Int, val height: Int) {
    val scale = minOf(height / SCENE_HEIGHT, width / SCENE_WIDTH * MAX_WIDTH_SCALE)
    val detailScale: Float get() = if (scale < SMALL_SCENE) SMALL_SCENE_DETAIL else 1f
    val textClearance: Float get() = TEXT_CLEARANCE * scale
    val spaceAbove: Float get() = height - SCENE_HEIGHT * scale
}

internal fun drawMountain(
    size: SceneSize,
    density: Float,
    sky: SkyTime,
    climb: ClimbState,
    isSmall: Boolean
): Bitmap {
    val pixels = minOf(density, MAX_DENSITY)
    val bitmap = createBitmap((size.width * pixels).toInt(), (size.height * pixels).toInt())
    val canvas = Canvas(bitmap)
    canvas.scale(pixels, pixels)
    val painter = MountainPainter(canvas, size, sky)
    if (isSmall) painter.drawSmall(climb) else painter.draw(climb)
    return bitmap
}

private class MountainPainter(private val canvas: Canvas, private val size: SceneSize, private val sky: SkyTime) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val trail = PathParser.createPathFromPathData(TRAIL)
    private val trailMeasure = PathMeasure(trail, false)
    private val stretch = size.width / SCENE_WIDTH

    fun draw(climb: ClimbState) {
        drawSky()
        drawWide { fillPath(FAR_MOUNTAINS, sky.farMountains) }
        drawScene {
            drawMountain()
            drawStops(climb)
        }
        drawWide { fillPath(GROUND, sky.ground) }
        drawScene {
            drawPine(300f, 222f, 22f)
            drawPine(322f, 220f, 34f)
            drawPine(338f, 224f, 26f)
            drawClimber(climb)
        }
        roundCorners()
    }

    fun drawSmall(climb: ClimbState) {
        fillSky()
        val zoom = size.height / SMALL_HEIGHT
        val width = size.width / zoom
        canvas.withSave {
            scale(zoom, zoom)
            drawSmallScenery(width)
            drawSmallStops(climb, width)
            withTranslation(width - SMALL_HIKER_INSET, SMALL_HEIGHT - 10f) {
                if (climb.pose == HikerPose.TENT) {
                    scale(1.5f, 1.5f)
                    drawTent()
                } else {
                    scale(1.25f, 1.25f)
                    if (climb.pose == HikerPose.SIT && sky == SkyTime.NIGHT) drawLantern()
                    drawHiker(climb.pose)
                }
            }
        }
        roundCorners()
    }

    private fun drawSmallScenery(width: Float) {
        sky.sun?.let { circle(width * 0.3f, SMALL_HEIGHT * 0.66f, 11f, it.color) }
        if (sky == SkyTime.NIGHT) {
            smallStars.forEachIndexed { index, (x, y) -> circle(x * width / 168f, y, 0.7f + index % 2 * 0.5f, WHITE) }
        }
        canvas.withTranslation(0f, SMALL_HEIGHT - SCENE_HEIGHT * 0.42f) {
            scale(width / SCENE_WIDTH, 0.42f)
            fillPath(FAR_MOUNTAINS, sky.farMountains)
        }
        val summitX = width - SMALL_HIKER_INSET - 262f * SMALL_MOUNTAIN_SCALE
        canvas.withTranslation(summitX, 17f - 36f * SMALL_MOUNTAIN_SCALE) {
            scale(SMALL_MOUNTAIN_SCALE, SMALL_MOUNTAIN_SCALE)
            fillPath(SMALL_MOUNTAIN, sky.mountain)
            fillPath(SMALL_MOUNTAIN_SHADE, sky.shade)
            fillPath(SNOW, sky.snow)
            strokePath("M262 38V8", WHITE, 3.5f)
            fillPath(SMALL_FLAG, 0xFFDC2626.toInt())
        }
        fillPath("M0 109V89C40 79 90 89 $width 85V109Z", sky.ground)
    }

    private fun drawSmallStops(climb: ClimbState, width: Float) {
        val gap = minOf(18f, (width - 90f) / (climb.stops - 1).coerceAtLeast(1))
        repeat(climb.stops) { index ->
            canvas.withTranslation(20f + index * gap, SMALL_HEIGHT - 13f) { drawStop(index < climb.stopsDone) }
        }
    }

    private fun drawStop(isDone: Boolean) {
        circle(0f, 0f, 7.4f, WHITE)
        circle(0f, 0f, 5.6f, if (isDone) 0xFF0EA371.toInt() else sky.stop)
        if (isDone) strokePath("M-2.8 0l2 2 3.6-4", WHITE, 1.7f)
    }

    private fun drawScene(content: () -> Unit) = canvas.withSave {
        translate(size.width - SCENE_WIDTH * size.scale, size.spaceAbove)
        scale(size.scale, size.scale)
        content()
    }

    private fun drawWide(content: () -> Unit) = canvas.withSave {
        translate(0f, size.spaceAbove)
        scale(stretch, size.scale)
        content()
    }

    private fun fillSky() {
        fill.shader = LinearGradient(
            0f, 0f, 0f, size.height.toFloat(), sky.skyTop, sky.skyBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.width.toFloat(), size.height.toFloat(), fill)
        fill.shader = null
    }

    private fun drawSky() {
        fillSky()
        sky.sun?.let { sun ->
            circle(sun.x * stretch, size.spaceAbove + sun.y * size.scale, sun.radius * size.scale, sun.color)
        }
        if (sky != SkyTime.NIGHT) return
        stars.forEachIndexed { index, (x, y) ->
            circle(x * stretch, y * size.height / SCENE_HEIGHT, 1f + index % 2 * 0.8f, WHITE)
        }
        drawScene { fillPath(MOON, 0xFFFFE9A8.toInt()) }
    }

    private fun drawMountain() {
        fillPath(MOUNTAIN, sky.mountain)
        fillPath(MOUNTAIN_SHADE, sky.shade)
        fillPath(SNOW, sky.snow)
        line.pathEffect = DashPathEffect(floatArrayOf(1f, 8f), 0f)
        strokePath(trail, sky.trail, 3.5f)
        line.pathEffect = null
        if (sky == SkyTime.DAY) {
            box(286f, 96f, 70f, 13f, 7f, WHITE)
            circle(308f, 96f, 10f, WHITE)
            circle(324f, 93f, 13f, WHITE)
        }
        strokePath("M262 38V14", WHITE, 2.2f)
        fillPath(FLAG, 0xFFDC2626.toInt())
    }

    private fun drawStops(climb: ClimbState) {
        repeat(climb.stops) { index ->
            val isHere = climb.place == HikerPlace.TRAIL && index == climb.stopsDone
            if (isHere) return@repeat
            val (x, y) = pointAt(stopPosition(index, climb.stops))
            canvas.withTranslation(x, y) {
                scale(size.detailScale, size.detailScale)
                drawStop(index < climb.stopsDone)
            }
        }
    }

    private fun drawClimber(climb: ClimbState) {
        val (x, y, direction) = when (climb.place) {
            HikerPlace.SUMMIT -> floatArrayOf(246f, 63f, 1f)
            HikerPlace.BASE -> pointAt(BASE_POSITION)
            HikerPlace.TRAIL -> pointAt(stopPosition(climb.stopsDone, climb.stops))
        }
        val scale = size.detailScale * if (climb.place == HikerPlace.SUMMIT) 0.9f else 1.15f
        canvas.withTranslation(x, y) {
            if (climb.pose == HikerPose.TENT) {
                scale(size.detailScale, size.detailScale)
                drawTent()
                return@withTranslation
            }
            scale(if (direction < -0.3f) -scale else scale, scale)
            if (climb.pose == HikerPose.SIT && sky == SkyTime.NIGHT) drawLantern()
            drawHiker(climb.pose)
        }
    }

    private fun stopPosition(index: Int, count: Int): Float =
        if (count < 2) (FIRST_STOP + LAST_STOP) / 2
        else FIRST_STOP + (LAST_STOP - FIRST_STOP) * index.coerceIn(0, count - 1) / (count - 1)

    private fun pointAt(position: Float): FloatArray {
        val point = FloatArray(2)
        val tangent = FloatArray(2)
        trailMeasure.getPosTan(trailMeasure.length * position, point, tangent)
        return floatArrayOf(point[0], point[1], tangent[0])
    }

    private fun drawTent() {
        circle(-2f, -10f, 26f, 0x38FFD27A)
        fillPath("M-24 2L-3-26L18 2Z", 0xFFF59E0B.toInt())
        fillPath("M-9 2L-3-17L4 2Z", 0xFFFFF0C2.toInt())
    }

    private fun drawLantern() {
        circle(16f, -7f, 18f, 0x47FFD27A)
        box(12f, -11f, 8f, 11f, 2.5f, 0xFF6B4A35.toInt())
        box(13.5f, -9.5f, 5f, 8f, 1.5f, 0xFFFFE08A.toInt())
    }

    private fun drawHiker(pose: HikerPose) {
        val coat = 0xFFE5484D.toInt()
        val sleeve = 0xFFB9343A.toInt()
        val pack = 0xFFFFB224.toInt()
        val trousers = 0xFF22324A.toInt()
        val boots = 0xFF5B3A26.toInt()
        when (pose) {
            HikerPose.SIT -> {
                strokePath("M-1-8L9-9L11-1", trousers, 4.8f)
                strokePath("M10-1h5", boots, 3.6f)
                box(-20f, -14f, 11f, 14f, 4f, pack)
                box(-7f, -25f, 12f, 18f, 5.5f, coat)
                strokePath("M1-20L7-14L10-15", sleeve, 3.8f)
            }
            HikerPose.CHEER -> {
                strokePath("M-2-15L-6-1M2-15L6-1", trousers, 4.8f)
                strokePath("M-8-1h4M5-1h4", boots, 3.6f)
                box(-10f, -31f, 20f, 14f, 5f, pack)
                box(-6.5f, -32f, 13f, 18f, 5.5f, coat)
                strokePath("M-5-28L-12-39M5-28L12-39", coat, 4f)
            }
            else -> {
                strokePath("M-1-15L-6-7L-10-1M1-15L6-9L6-1", trousers, 4.6f)
                strokePath("M-12-1h5M5-1h5", boots, 3.6f)
                box(-13f, -31f, 10f, 15f, 4f, pack)
                box(-6f, -32f, 12f, 18f, 5.5f, coat)
                strokePath("M2-27L9-21L14-23", sleeve, 3.8f)
                strokePath("M14-26L16 0", 0xFF8A6A4C.toInt(), 1.8f)
            }
        }
        canvas.withTranslation(1f, if (pose == HikerPose.SIT) -31f else -38f) {
            circle(0f, 0f, 5.6f, 0xFFE8A87C.toInt())
            fillPath("M-6-1a6 6 0 0 1 12 0Z", 0xFF1F6F78.toInt())
            circle(0f, -7.5f, 2f, WHITE)
        }
    }

    private fun drawPine(x: Float, y: Float, height: Float) = canvas.withTranslation(x, y) {
        scale(height, height)
        box(-0.05f, -0.18f, 0.1f, 0.2f, 0f, 0xFF5B4636.toInt())
        fillPath("M0-1L0.28-0.58H0.16L0.36-0.18H-0.36L-0.16-0.58H-0.28Z", sky.tree)
    }

    private fun fillPath(data: String, color: Int) {
        fill.color = color
        canvas.drawPath(PathParser.createPathFromPathData(data), fill)
    }

    private fun strokePath(data: String, color: Int, width: Float) =
        strokePath(PathParser.createPathFromPathData(data), color, width)

    private fun strokePath(path: Path, color: Int, width: Float) {
        line.color = color
        line.strokeWidth = width
        canvas.drawPath(path, line)
    }

    private fun circle(x: Float, y: Float, radius: Float, color: Int) {
        fill.color = color
        canvas.drawCircle(x, y, radius, fill)
    }

    private fun box(x: Float, y: Float, width: Float, height: Float, radius: Float, color: Int) {
        fill.color = color
        canvas.drawRoundRect(x, y, x + width, y + height, radius, radius, fill)
    }

    private fun roundCorners() {
        val outside = Path().apply {
            addRoundRect(
                0f, 0f, size.width.toFloat(), size.height.toFloat(), CORNER_RADIUS, CORNER_RADIUS, Path.Direction.CW
            )
            fillType = Path.FillType.INVERSE_WINDING
        }
        val eraser = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        canvas.drawPath(outside, eraser)
    }
}
