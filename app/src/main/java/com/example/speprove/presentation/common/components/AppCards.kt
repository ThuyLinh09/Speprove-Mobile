package com.example.speprove.presentation.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.ScreenHorizontalPadding
import com.example.speprove.presentation.ui.theme.extendedColors

internal val LocalTabActions = compositionLocalOf<@Composable () -> Unit> { {} }

@Composable
internal fun cardBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest)

@Composable
internal fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceBright,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    spacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, color, contentColor, border = cardBorder()) {
        Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

@Composable
internal fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        enabled = enabled,
        shape = CircleShape,
        color = colors.surfaceBright,
        contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
        border = cardBorder()
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun NodeIcon(
    icon: ImageVector,
    size: Dp = 44.dp,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Surface(Modifier.size(size), CircleShape, container, content) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(size * 0.5f)) }
    }
}

private val TabTitleHeight = 52.dp
private val TabHeroHeight = 132.dp

@Composable
internal fun TabHero(
    title: String,
    subtitle: String,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Box(Modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().scenery(Scene.OPEN).statusBarsPadding().height(TabHeroHeight))
        Column(
            Modifier.fillMaxWidth().statusBarsPadding()
                .padding(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TabTitle(title, subtitle, actions)
            content()
        }
    }
}

@Composable
internal fun TabTitle(title: String, subtitle: String, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = TabTitleHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.extendedColors.path.leaf,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        actions()
        LocalTabActions.current()
    }
}

@Composable
internal fun PillTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (Int) -> Boolean = { true }
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), CircleShape, colors.surfaceBright, colors.onSurface, border = cardBorder()) {
        Row(Modifier.padding(4.dp).selectableGroup()) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selected
                val enabled = isEnabled(index)
                Surface(
                    Modifier.weight(1f).clip(CircleShape)
                        .selectable(isSelected, enabled = enabled, role = Role.Tab) { onSelect(index) },
                    shape = CircleShape,
                    color = if (isSelected) colors.primary else Color.Transparent,
                    contentColor = when {
                        isSelected -> colors.onPrimary
                        enabled -> colors.onSurface
                        else -> colors.onSurface.copy(alpha = 0.38f)
                    }
                ) {
                    Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
