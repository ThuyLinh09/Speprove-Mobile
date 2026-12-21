package com.example.speprove.presentation.common.components.vocabulary

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.speprove.R
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.presentation.ui.theme.SpeproveTheme

internal enum class CefrLevel(@param:StringRes val title: Int) {
    A1(R.string.cefr_a1),
    A2(R.string.cefr_a2),
    B1(R.string.cefr_b1),
    B2(R.string.cefr_b2),
    C1(R.string.cefr_c1),
    C2(R.string.cefr_c2)
}

@Composable
internal fun CefrGuidePopup(level: CefrLevel, onDismiss: () -> Unit) {
    val gap = with(LocalDensity.current) { 8.dp.roundToPx() }
    Popup(
        popupPositionProvider = remember(gap) { CefrPopupPosition(gap) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        CefrGuideContent(level)
    }
}

private class CefrPopupPosition(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = windowSize.width - popupContentSize.width
        val maxY = windowSize.height - popupContentSize.height
        val right = anchorBounds.right + gap
        val left = anchorBounds.left - gap - popupContentSize.width
        val beside = when {
            right <= maxX - gap -> right
            left >= gap -> left
            else -> null
        }
        val x = beside ?: (anchorBounds.center.x - popupContentSize.width / 2)
        val y = when {
            beside != null -> anchorBounds.center.y - popupContentSize.height / 2
            anchorBounds.bottom + gap <= maxY - gap -> anchorBounds.bottom + gap
            else -> anchorBounds.top - gap - popupContentSize.height
        }
        return IntOffset(x.coerceIn(0, maxX.coerceAtLeast(0)), y.coerceIn(0, maxY.coerceAtLeast(0)))
    }
}

@Composable
private fun CefrGuideContent(level: CefrLevel) {
    val colors = MaterialTheme.colorScheme
    val title = stringResource(R.string.cefr_guide_title)
    Surface(
        modifier = Modifier.semantics { paneTitle = title },
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 6.dp,
        color = colors.surfaceBright,
        contentColor = colors.onSurface
    ) {
        Column(Modifier.width(IntrinsicSize.Max).verticalScroll(rememberScrollState()).padding(4.dp)) {
            CefrLevel.entries.forEach { item ->
                CefrLevelRow(item, isCurrent = level == item)
            }
        }
    }
}

@Composable
private fun CefrLevelRow(level: CefrLevel, isCurrent: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { selected = isCurrent },
        shape = MaterialTheme.shapes.small,
        color = if (isCurrent) colors.primaryContainer else Color.Transparent,
        contentColor = if (isCurrent) colors.onPrimaryContainer else colors.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = level.name,
                modifier = Modifier.widthIn(min = 22.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) colors.onPrimaryContainer else colors.primary
            )
            Text(stringResource(level.title), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(name = "CEFR - Light", uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "CEFR - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CefrGuidePreview() {
    SpeproveTheme {
        Row(
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SuggestionBadge(CefrLevel.B2.name, MaterialTheme.colorScheme.primary)
            CefrGuideContent(CefrLevel.B2)
        }
    }
}

@Preview(name = "CEFR - Tap B2", widthDp = 360, heightDp = 260)
@Composable
private fun CefrInteractionPreview() {
    SpeproveTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Box(Modifier.padding(16.dp), contentAlignment = Alignment.CenterStart) {
                SuggestionLabels(
                    VocabularySuggestion("word", "q", "close-knit", VocabularySuggestionKind.ADJECTIVE,
                        "Gắn bó", "", VocabularySuggestionLevel.INTERMEDIATE, cefr = "B2"),
                    voiceLocale = "en-GB"
                )
            }
        }
    }
}

