package com.example.speprove.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun Test() {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()

    val shape = RoundedCornerShape(16.dp)

    // Glow: dark rõ hơn, light nhẹ hơn
    val glowAlpha = if (isDark) 0.35f else 0.18f

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .wrapContentSize()
        ) {

            // 1. OUTER GLOW
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(
                        radius = if (isDark) 28.dp else 40.dp
                    )
                    .clip(shape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colorScheme.primary.copy(alpha = glowAlpha),
                                colorScheme.tertiary.copy(alpha = glowAlpha)
                            )
                        )
                    )
            )

            // 2. BUTTON
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colorScheme.primary,
                                colorScheme.tertiary
                            )
                        )
                    )
                    .padding(
                        horizontal = 24.dp,
                        vertical = 14.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Đăng nhập",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onPrimary
                )
            }
        }
    }
}

@Preview(
    name = "Light",
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun TestLightPreview() {
    SpeproveTheme(darkTheme = false) {
        Test()
    }
}

@Preview(
    name = "Dark",
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun TestDarkPreview() {
    SpeproveTheme(darkTheme = true) {
        Test()
    }
}