package com.example.speprove.presentation.common.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun AppButton(
    title: String,
    onClick: () -> Unit,
    enabled: Boolean = false,
    compactShadow: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    val baseModifier = Modifier.fillMaxWidth()
    val colors = MaterialTheme.colorScheme

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = if (enabled) {
            baseModifier.dropShadow(
                shape = shape,
                shadow = Shadow(
                    radius = if (compactShadow) 6.dp else 14.dp,
                    spread = if (compactShadow) 0.dp else 2.dp,
                    color = colors.primary.copy(alpha = 0.25f),
                    offset = DpOffset(x = 0.dp, y = if (compactShadow) 3.dp else 6.dp)
                )
            )
        } else baseModifier,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            disabledContainerColor = colors.surfaceContainerHighest,
            contentColor = colors.onPrimary,
            disabledContentColor = colors.onSurfaceVariant
        )
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(3.dp)
        )
    }
}

@Preview(name = "App button · Light", widthDp = 360)
@Preview(name = "App button · Dark", widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppButtonPreview() {
    SpeproveTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                AppButton(title = stringResource(R.string.login), onClick = {}, enabled = true)
                AppButton(
                    title = stringResource(R.string.payment_top_up),
                    onClick = {},
                    enabled = true,
                    compactShadow = true
                )
                AppButton(title = stringResource(R.string.confirm), onClick = {}, enabled = false)
            }
        }
    }
}
