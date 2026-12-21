package com.example.speprove.presentation.common.components.vocabulary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.vocabulary.VocabularySuggestion
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionKind
import com.example.speprove.domain.models.vocabulary.VocabularySuggestionLevel
import com.example.speprove.presentation.ui.theme.extendedColors

@Composable
internal fun VocabularySuggestionLevel.accentColor(): Color {
    val palette = MaterialTheme.extendedColors
    return when (this) {
        VocabularySuggestionLevel.BASIC -> palette.accentBlue
        VocabularySuggestionLevel.INTERMEDIATE -> palette.accentIndigo
        VocabularySuggestionLevel.ADVANCED -> palette.accentViolet
    }
}

@Composable
internal fun SuggestionLabels(
    suggestion: VocabularySuggestion,
    voiceLocale: String?
) {
    val colors = MaterialTheme.colorScheme
    val accent = suggestion.level.accentColor()
    val levelColor = if (colors.surfaceContainer.luminance() > 0.5f) {
        colors.onSurface.copy(alpha = 0.14f).compositeOver(accent)
    } else accent
    val level = CefrLevel.entries.firstOrNull { it.name == suggestion.cefr }
    var showGuide by rememberSaveable(suggestion.id) { mutableStateOf(false) }
    val ipa = when {
        suggestion.ipaUs != null && (suggestion.ipaUk == null || voiceLocale == null || voiceLocale == "en-US") ->
            stringResource(R.string.vocabulary_ipa_us, suggestion.ipaUs)
        suggestion.ipaUk != null -> stringResource(R.string.vocabulary_ipa_uk, suggestion.ipaUk)
        else -> null
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (ipa != null) {
            Text(ipa, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SuggestionBadge(stringResource(suggestion.type.labelRes()), colors.onSurfaceVariant)
            if (level != null) {
                Box {
                    SuggestionBadge(level.name, levelColor, onClick = { showGuide = true })
                    if (showGuide) {
                        CefrGuidePopup(level, onDismiss = { showGuide = false })
                    }
                }
            } else {
                SuggestionBadge(stringResource(suggestion.level.labelRes()), levelColor)
            }
        }
    }
}

@Composable
internal fun SuggestionBadge(text: String, color: Color, onClick: (() -> Unit)? = null) {
    val action = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = stringResource(R.string.cefr_open_guide),
            onClick = onClick
        )
    } else Modifier
    Surface(shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.12f)) {
        Text(
            text = text,
            modifier = action.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

private fun VocabularySuggestionLevel.labelRes() = when (this) {
    VocabularySuggestionLevel.BASIC -> R.string.vocabulary_level_basic
    VocabularySuggestionLevel.INTERMEDIATE -> R.string.vocabulary_level_intermediate
    VocabularySuggestionLevel.ADVANCED -> R.string.vocabulary_level_advanced
}

private fun VocabularySuggestionKind.labelRes() = when (this) {
    VocabularySuggestionKind.WORD -> R.string.vocabulary_type_word
    VocabularySuggestionKind.NOUN -> R.string.vocabulary_type_noun
    VocabularySuggestionKind.VERB -> R.string.vocabulary_type_verb
    VocabularySuggestionKind.ADJECTIVE -> R.string.vocabulary_type_adjective
    VocabularySuggestionKind.ADVERB -> R.string.vocabulary_type_adverb
    VocabularySuggestionKind.PREPOSITION -> R.string.vocabulary_type_preposition
    VocabularySuggestionKind.CONJUNCTION -> R.string.vocabulary_type_conjunction
    VocabularySuggestionKind.PHRASAL_VERB -> R.string.vocabulary_type_phrasal_verb
    VocabularySuggestionKind.PHRASE -> R.string.vocabulary_type_phrase
    VocabularySuggestionKind.IDIOM -> R.string.vocabulary_type_idiom
}
