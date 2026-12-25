package com.example.speprove.presentation.screens.practice.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.question.Question
import com.example.speprove.presentation.common.ErrorMessageProvider
import com.example.speprove.presentation.common.UiRequestState

@Composable
internal fun Part3Section(
    card: Question,
    request: UiRequestState?,
    onExpandedChange: (Boolean) -> Unit,
    onQuestionSelected: (Question) -> Unit
) {
    val count = card.childPart3?.size ?: card.part3Count ?: return
    if (count == 0) return
    val expanded = request != null
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val description = stringResource(
        if (expanded) R.string.practice_part3_expanded else R.string.practice_part3_collapsed
    )
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant)
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button) { onExpandedChange(!expanded) }
            .semantics { stateDescription = description }
            .heightIn(min = 48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.practice_part3_count, count),
            modifier = Modifier.weight(1f),
            style = typography.labelLarge,
            color = colors.primary
        )
        if (request == UiRequestState.Loading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.primary
        )
    }
    when (request) {
        is UiRequestState.Error -> Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(ErrorMessageProvider.get(request.exception)),
                modifier = Modifier.weight(1f),
                style = typography.bodySmall,
                color = colors.error
            )
            TextButton(onClick = { onExpandedChange(true) }) { Text(stringResource(R.string.retry)) }
        }
        UiRequestState.Success -> card.childPart3.orEmpty().forEachIndexed { index, question ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) { onQuestionSelected(question) }
                    .heightIn(min = 48.dp).padding(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${index + 1}.", style = typography.bodyMedium, color = colors.primary)
                Text(question.content, modifier = Modifier.weight(1f), style = typography.bodyMedium)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).align(Alignment.CenterVertically),
                    tint = colors.onSurfaceVariant
                )
            }
        }
        else -> Unit
    }
}
