package com.example.speprove.presentation.screens.learningPath.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.speprove.R
import com.example.speprove.domain.models.learningPath.PathNews
import com.example.speprove.presentation.common.utils.toBand
import com.example.speprove.presentation.ui.theme.extendedColors

/** Fills the screen once when a milestone test is passed. */
@Composable
internal fun MilestonePassedDialog(
    news: PathNews,
    name: String?,
    nextBand: Double?,
    onClose: () -> Unit,
    onNewGoal: () -> Unit,
    onProgress: () -> Unit
) {
    val passed = news.passed ?: return
    val palette = MaterialTheme.extendedColors.path
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = palette.mint) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, Modifier.size(120.dp), tint = palette.coin)
                Text(
                    if (name == null) stringResource(R.string.path_milestone_title_no_name, passed.to.toBand())
                    else stringResource(R.string.path_milestone_title, passed.to.toBand(), name),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(
                        R.string.path_milestone_way,
                        passed.from.toBand(), passed.to.toBand(), passed.weeks, passed.sessions
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.leaf,
                    textAlign = TextAlign.Center
                )
                passed.criterion?.let {
                    Text(
                        stringResource(R.string.path_milestone_best, stringResource(it.inSentenceRes())),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.leaf,
                        textAlign = TextAlign.Center
                    )
                }
                if (news.points > 0) {
                    Surface(shape = MaterialTheme.shapes.medium, color = palette.coin, contentColor = palette.onCoin) {
                        Text(
                            "+" + stringResource(R.string.path_credits, news.points),
                            Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (nextBand == null) PathButton(stringResource(R.string.path_milestone_higher), onClick = onNewGoal)
                else PathButton(stringResource(R.string.path_milestone_continue, nextBand.toBand()), onClick = onClose)
                PathOutlinedButton(stringResource(R.string.path_progress_open), onClick = onProgress)
            }
        }
    }
}
