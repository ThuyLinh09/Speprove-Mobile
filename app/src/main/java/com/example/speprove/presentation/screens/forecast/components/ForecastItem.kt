package com.example.speprove.presentation.screens.forecast.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.Forecast
import com.example.speprove.domain.models.forecast.ForecastSize
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.components.drawTree
import com.example.speprove.presentation.ui.theme.PathColors
import com.example.speprove.presentation.ui.theme.extendedColors

private const val COVER_RATIO = 2f / 3f

@Composable
internal fun ForecastItem(forecast: Forecast, size: ForecastSize?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val quarter = forecast.quarter
    val year = forecast.year
    val from = forecast.validFrom?.toMonthYear()
    val to = forecast.validTo?.toMonthYear()
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        contentColor = colors.onSurface,
        border = cardBorder()
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            ForecastCover(quarter, forecast.thumbnail)
            Column(
                Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
                    Text(stringResource(R.string.forecast_kind), style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text(
                        if (quarter != null && year != null) stringResource(R.string.forecast_quarter, quarter, year)
                        else forecast.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (!forecast.description.isNullOrBlank()) {
                    Text(
                        forecast.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (from != null && to != null) {
                    ForecastFact(Icons.Rounded.Event, stringResource(R.string.forecast_period, from, to))
                }
                if (size != null) {
                    ForecastFact(Icons.Rounded.Forum, stringResource(R.string.forecast_topic_count, size.topics))
                    ForecastFact(Icons.Rounded.Mic, stringResource(R.string.forecast_cue_card_count, size.cueCards))
                }
            }
        }
    }
}

@Composable
private fun ForecastFact(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun String.toMonthYear(): String? =
    takeIf { it.length >= 7 }?.let { "${it.substring(5, 7)}/${it.substring(0, 4)}" }

@Composable
private fun ForecastCover(quarter: Int?, thumbnail: String?) {
    val palette = MaterialTheme.extendedColors.path
    Box(
        Modifier.width(120.dp).heightIn(min = 160.dp).fillMaxHeight().clipToBounds().drawBehind { drawQuarter(quarter ?: 1, palette) },
        contentAlignment = Alignment.Center
    ) {
        if (!thumbnail.isNullOrBlank()) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.height(140.dp).aspectRatio(COVER_RATIO).clip(MaterialTheme.shapes.small)
            )
        } else if (quarter != null) {
            Text(
                stringResource(R.string.forecast_quarter_mark, quarter),
                Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 8.dp).clearAndSetSemantics {},
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun DrawScope.drawQuarter(quarter: Int, palette: PathColors) {
    val index = (quarter - 1).coerceIn(0, 3)
    fun hill(left: Float, middle: Float, right: Float) = Path().apply {
        moveTo(0f, size.height * left)
        quadraticTo(size.width * 0.5f, size.height * middle, size.width, size.height * right)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawRect(if (index % 2 == 0) palette.hillFar else palette.hillMiddle)
    val sun = Offset(size.width * floatArrayOf(0.8f, 0.72f, 0.84f, 0.66f)[index], size.height * floatArrayOf(0.34f, 0.24f, 0.28f, 0.4f)[index])
    drawCircle(palette.coin, 12.dp.toPx(), sun)
    drawPath(
        if (index < 2) hill(0.66f, 0.42f + 0.3f * index, 0.6f) else hill(0.52f + 0.12f * (index - 2), 0.8f, 0.56f),
        if (index % 2 == 0) palette.hillMiddle else palette.hillNear
    )
    val tree = Offset(size.width * floatArrayOf(0.2f, 0.82f, 0.36f, 0.24f)[index], size.height * 0.62f)
    drawTree(tree, 11.dp.toPx(), palette, index)
    drawTree(tree + Offset(20.dp.toPx(), 5.dp.toPx()), 8.dp.toPx(), palette, index + 1)
    drawPath(hill(0.9f, 0.74f, 0.84f), palette.roadDone)
}
