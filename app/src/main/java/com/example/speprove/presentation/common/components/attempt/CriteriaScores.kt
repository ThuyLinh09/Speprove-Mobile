package com.example.speprove.presentation.common.components.attempt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.speprove.R
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.ui.theme.extendedColors

private const val MAX_BAND = 9f

@Composable
internal fun CriteriaScores(
    fluency: Double?,
    pronunciation: Double?,
    lexical: Double?,
    grammar: Double?,
    selected: Int? = null,
    onSelect: ((Int) -> Unit)? = null
) {
    val palette = MaterialTheme.extendedColors.path
    val colors = MaterialTheme.colorScheme
    val criteria = listOf(
        R.string.fluency to fluency,
        R.string.pronunciation to pronunciation,
        R.string.vocabulary to lexical,
        R.string.grammar to grammar
    )
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(palette.mint).padding(4.dp)
            .then(if (onSelect != null) Modifier.selectableGroup() else Modifier),
        verticalAlignment = Alignment.Bottom
    ) {
        criteria.forEachIndexed { index, (title, score) ->
            val isSelected = index == selected
            Column(
                Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                    .background(if (isSelected) colors.surfaceBright else Color.Transparent)
                    .then(
                        if (onSelect != null) Modifier.selectable(isSelected, role = Role.Tab) { onSelect(index) }
                        else Modifier.semantics(mergeDescendants = true) {}
                    )
                    .padding(horizontal = 2.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.primary else palette.leaf,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 8.sp,
                        maxFontSize = MaterialTheme.typography.labelSmall.fontSize,
                        stepSize = 0.5.sp
                    )
                )
                Text(score?.toBand() ?: "—", style = MaterialTheme.typography.titleMedium)
                Box(
                    Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp).fillMaxWidth().height(4.dp).clip(CircleShape)
                        .background(colors.surfaceContainerHighest)
                ) {
                    if (score != null) {
                        Box(
                            Modifier.fillMaxWidth((score / MAX_BAND).toFloat().coerceIn(0f, 1f)).fillMaxHeight()
                                .background(bandColors(score).second, CircleShape)
                        )
                    }
                }
            }
        }
    }
}
