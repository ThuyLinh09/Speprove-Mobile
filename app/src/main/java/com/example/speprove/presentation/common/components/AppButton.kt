package com.example.speprove.presentation.common.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.speprove.presentation.ui.theme.SpeproveTheme

@Composable
fun AppButton(
    title: String,
    onClick: () -> Unit,
    onEnabled: Boolean = false,
    compactShadow: Boolean = false
){
    Button(
        onClick = onClick,
        modifier = if(onEnabled){
             Modifier.fillMaxWidth()
                .dropShadow(
                    shape = RoundedCornerShape(20.dp),
                    shadow = Shadow(
                        radius = if (compactShadow) 6.dp else 14.dp,
                        spread = if (compactShadow) 0.dp else 2.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        offset = DpOffset(
                            x = 0.dp,
                            y = if (compactShadow) 3.dp else 6.dp
                        )
                    )
                )
        }else{
            Modifier.fillMaxWidth()
        },
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        enabled = onEnabled
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(3.dp)
        )
    }

}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AppButtonPreview(){
    SpeproveTheme(
    ) {
        AppButton(
            title = "Đăng nhập",
            onClick = {},
            onEnabled = false
        )
    }
}
