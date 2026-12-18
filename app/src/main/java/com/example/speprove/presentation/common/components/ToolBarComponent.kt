package com.example.speprove.presentation.common.components

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolBarComponent(
    title: String,
    onBackPress: (() -> Unit)? = null
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBackPress != null) {
                IconButton(onClick = onBackPress) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }
        }
    )
}

@Preview(name = "Toolbar · Light", widthDp = 360)
@Preview(name = "Toolbar · Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ToolBarComponentPreview() {
    SpeproveTheme {
        ToolBarComponent(title = stringResource(R.string.practice_history_title), onBackPress = {})
    }
}
